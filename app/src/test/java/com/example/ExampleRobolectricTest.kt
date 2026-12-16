package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SeitenWeltDatabase
import com.example.data.model.Bookmark
import com.example.data.model.LottoDrawResult
import com.example.data.model.LottoGameType
import com.example.data.model.LottoWinCategory
import com.example.data.model.LottoWinEntry
import com.example.data.model.SavedLottoRow
import com.example.data.model.SavedLottoTicket
import com.example.data.repository.BookmarkRepository
import com.example.data.repository.LottoTicketRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: SeitenWeltDatabase
    private lateinit var bookmarkRepo: BookmarkRepository
    private lateinit var ticketRepo: LottoTicketRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SeitenWeltDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        bookmarkRepo = BookmarkRepository(db.bookmarkDao())
        ticketRepo = LottoTicketRepository(db.lottoTicketDao(), db.lottoWinEntryDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Thomas Ob.", appName)
    }

    @Test
    fun `recordEvaluationWinsForTicket deduplicates draws and respects manual overrides`() = runTest {
        val ticket = SavedLottoTicket(
            id = "ticket-sa-1",
            title = "Samstag 6aus49",
            gameType = LottoGameType.LOTTO_6AUS49.name,
            rows = listOf(SavedLottoRow(numbers = listOf(3, 12, 19, 28, 37, 45))),
            losnummer = "4829107",
            superzahl = 7,
            spiel77Enabled = true,
            super6Enabled = true
        )
        val draw = LottoDrawResult(
            winningNumbers = listOf(3, 12, 5, 6, 7, 8),
            superzahl = 7,
            spiel77Number = "9998107",
            super6Number = "999907",
            drawDateIso = "2026-06-13"
        )

        ticketRepo.recordEvaluationWinsForTicket(ticket, draw)
        ticketRepo.recordEvaluationWinsForTicket(ticket, draw)

        val entriesAfterDoubleEval = ticketRepo.getAllWinEntriesOnce()
        assertEquals(3, entriesAfterDoubleEval.size)
        assertEquals(89.0, entriesAfterDoubleEval.sumOf { it.amountEuros }, 0.01)

        // Manual override replaces auto entries for that draw and protects against auto overwrite
        ticketRepo.saveManualWinEntry(
            ticketId = ticket.id,
            ticketTitle = ticket.title,
            category = LottoWinCategory.LOTTO_6AUS49,
            drawDateIso = "2026-06-13",
            amountEuros = 150.0,
            gewinnklasse = 5,
            note = "Offizielle Quote"
        )
        ticketRepo.recordEvaluationWinsForTicket(ticket, draw)

        val entriesAfterManual = ticketRepo.getAllWinEntriesOnce()
        assertEquals(1, entriesAfterManual.size)
        assertEquals(150.0, entriesAfterManual.first().amountEuros, 0.01)
    }

    @Test
    fun `importWithoutDuplicates avoids duplicate bookmarks tickets and win entries`() = runTest {
        bookmarkRepo.addBookmark(
            title = "Wikipedia",
            url = "https://de.wikipedia.org",
            category = com.example.data.model.BookmarkCategory.WISSEN,
            note = "",
            favorite = true
        )
        val importedBookmarks = bookmarkRepo.importWithoutDuplicates(
            listOf(
                Bookmark(id = "dup-url", title = "Wiki Kopie", url = "https://de.wikipedia.org"),
                Bookmark(id = "new-b", title = "Tagesschau", url = "https://www.tagesschau.de")
            )
        )
        assertEquals(1, importedBookmarks)
        assertEquals(2, bookmarkRepo.getAllBookmarksOnce().size)

        val incomingTicket = SavedLottoTicket(
            id = "t-backup-1",
            title = "Urlaubsschein",
            gameType = LottoGameType.LOTTO_6AUS49.name,
            rows = listOf(SavedLottoRow(numbers = listOf(1, 2, 3, 4, 5, 6))),
            losnummer = "1234567"
        )
        val incomingEntry = LottoWinEntry(
            id = "w-backup-1",
            ticketId = "t-backup-1",
            ticketTitle = "Urlaubsschein",
            year = 2026,
            drawDateIso = "2026-07-04",
            category = LottoWinCategory.LOTTO_6AUS49,
            amountEuros = 22.50,
            gewinnklasse = 7
        )

        val firstImport = ticketRepo.importWithoutDuplicates(listOf(incomingTicket), listOf(incomingEntry))
        val secondImport = ticketRepo.importWithoutDuplicates(listOf(incomingTicket), listOf(incomingEntry))

        assertEquals(1 to 1, firstImport)
        assertEquals(0 to 0, secondImport)
    }

    @Test
    fun `corrupted datastore recovers cleanly without crashing`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsDir = java.io.File(context.filesDir, "datastore").apply { mkdirs() }
        val prefsFile = java.io.File(prefsDir, "seitenwelt_local_prefs.preferences_pb")
        prefsFile.writeBytes(byteArrayOf(0x00, 0x7F, -1, 0x1A, 0x55, 0x22))

        val prefs = com.example.data.local.LocalAppPreferences(context)
        val session = prefs.loadBrowserSessionOnce()
        val settings = prefs.settingsFlow.first()

        assertEquals(true, session.tabs.isEmpty())
        assertEquals(true, settings.autoCheckLottoWins)
        assertEquals(com.example.data.model.LottoDateUtils.currentYear(), settings.selectedLottoYear)
    }

    @Test
    fun `failing draw api and malformed ticket json do not crash repository or viewmodel`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val failingService = object : com.example.data.repository.LottoDrawApiService {
            override suspend fun getLotto6aus49Draw() = throw AssertionError("Simulated fatal JSON error")
            override suspend fun getEurojackpotDraw() = throw IllegalStateException("Simulated socket error")
            override suspend fun getSpiel77Draw() = throw RuntimeException("Simulated addon error")
            override suspend fun getSuper6Draw() = throw RuntimeException("Simulated addon error")
        }
        val failingDrawRepo = com.example.data.repository.LottoDrawRepository(failingService)

        val result649 = failingDrawRepo.fetchLatestDraw(LottoGameType.LOTTO_6AUS49)
        val resultEj = failingDrawRepo.fetchLatestDraw(LottoGameType.EUROJACKPOT)
        assertEquals(true, result649.isFailure)
        assertEquals(true, resultEj.isFailure)

        // Malformed entity JSON must safely fall back to empty rows/numbers
        val malformedEntity = com.example.data.local.SavedLottoTicketEntity(
            id = "bad-json-1",
            title = "Defektes JSON",
            gameType = "UNKNOWN",
            rowsJson = "{corrupted_json",
            losnummer = "1234567",
            superzahl = null,
            spiel77Enabled = false,
            super6Enabled = false,
            stakeEuros = 1.2,
            drawSchedule = "INVALID",
            weekLabel = "",
            durationWeeks = 1,
            lastDrawNumbersJson = "{not_an_array",
            lastDrawSuperzahl = null,
            lastDrawEurozahlenJson = "null",
            lastDrawSpiel77 = "",
            lastDrawSuper6 = "",
            lastDrawDate = "",
            lastBestKlasse = null,
            createdAtMillis = 0L,
            updatedAtMillis = 0L
        )
        val domain = malformedEntity.toDomain()
        assertEquals(LottoGameType.LOTTO_6AUS49, domain.resolvedGameType())
        assertEquals(0, domain.rows.size)

        val prefs = com.example.data.local.LocalAppPreferences(context)
        val backup = com.example.data.local.LocalBackupManager(context, bookmarkRepo, ticketRepo)
        val vm = com.example.ui.state.SeitenWeltViewModel(
            repository = bookmarkRepo,
            lottoTicketRepository = ticketRepo,
            localPreferences = prefs,
            backupManager = backup,
            lottoDrawRepository = failingDrawRepo
        )
        vm.navigateTo(com.example.ui.state.AppDestination.LOTTO)
        vm.checkSavedTicketsInBackground(forceRefresh = true)
        vm.fetchLatestLottoDraw("Geladen: %s", "Fehler")
        assertEquals(com.example.ui.state.AppDestination.LOTTO, vm.currentDestination.value)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun `google account state persists locally and connects calendar and gmail tokens`() = runTest {
        val testDispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)
        kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
        try {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val prefs = com.example.data.local.LocalAppPreferences(context)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                prefs.clearGoogleAccount()
                assertEquals(false, prefs.googleAccountFlow.first().isSignedIn)

                prefs.saveGoogleAccount("tom2964@gmail.com", "Thomas Ob.")
                val stored = prefs.googleAccountFlow.first()
                assertEquals(true, stored.isSignedIn)
                assertEquals("tom2964@gmail.com", stored.email)
                assertEquals("Thomas Ob.", stored.label)
            }

            val stubCalendarService = object : com.example.data.remote.CalendarApiService {
                override suspend fun listPrimaryEvents(
                    bearerToken: String,
                    timeMin: String,
                    timeMax: String?,
                    singleEvents: Boolean,
                    orderBy: String,
                    maxResults: Int
                ) = com.example.data.model.CalendarEventsResponse()

                override suspend fun createPrimaryEvent(
                    bearerToken: String,
                    body: com.example.data.model.CreateCalendarEventRequest
                ) = throw UnsupportedOperationException()

                override suspend fun patchPrimaryEvent(
                    bearerToken: String,
                    eventId: String,
                    body: com.example.data.model.UpdateCalendarEventRequest
                ) = throw UnsupportedOperationException()

                override suspend fun deletePrimaryEvent(
                    bearerToken: String,
                    eventId: String
                ) = throw UnsupportedOperationException()
            }
            val stubGmailService = object : com.example.data.remote.GmailApiService {
                override suspend fun listMessages(
                    bearerToken: String,
                    query: String?,
                    labelId: String?,
                    maxResults: Int
                ) = com.example.data.model.GmailMessageListResponse()

                override suspend fun getMessage(
                    bearerToken: String,
                    messageId: String,
                    format: String
                ) = throw UnsupportedOperationException()

                override suspend fun sendMessage(
                    bearerToken: String,
                    request: com.example.data.model.SendGmailMessageRequest
                ) = throw UnsupportedOperationException()

                override suspend fun modifyMessage(
                    bearerToken: String,
                    messageId: String,
                    request: com.example.data.model.ModifyGmailMessageRequest
                ) = throw UnsupportedOperationException()

                override suspend fun trashMessage(
                    bearerToken: String,
                    messageId: String
                ) = throw UnsupportedOperationException()
            }
            val stubDrawService = object : com.example.data.repository.LottoDrawApiService {
                override suspend fun getLotto6aus49Draw() = throw IllegalStateException("offline")
                override suspend fun getEurojackpotDraw() = throw IllegalStateException("offline")
                override suspend fun getSpiel77Draw() = throw IllegalStateException("offline")
                override suspend fun getSuper6Draw() = throw IllegalStateException("offline")
            }

            val backup = com.example.data.local.LocalBackupManager(context, bookmarkRepo, ticketRepo)
            val store = androidx.lifecycle.ViewModelStore()
            try {
                val factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                        return com.example.ui.state.SeitenWeltViewModel(
                            repository = bookmarkRepo,
                            lottoTicketRepository = ticketRepo,
                            localPreferences = prefs,
                            backupManager = backup,
                            calendarRepository = com.example.data.repository.CalendarRepository(stubCalendarService),
                            gmailRepository = com.example.data.repository.GmailRepository(stubGmailService),
                            lottoDrawRepository = com.example.data.repository.LottoDrawRepository(stubDrawService)
                        ) as T
                    }
                }
                val vm = androidx.lifecycle.ViewModelProvider(store, factory)[com.example.ui.state.SeitenWeltViewModel::class.java]
                vm.onGoogleWorkspaceTokenAcquired("test-oauth-token", "Verbunden")
                assertEquals(true, vm.hasCalendarToken())
                assertEquals(true, vm.hasGmailToken())
                assertEquals(true, vm.isCalendarConnected.value)
                assertEquals(true, vm.isGmailConnected.value)
            } finally {
                store.clear()
            }

            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                prefs.clearGoogleAccount()
                assertEquals(false, prefs.googleAccountFlow.first().isSignedIn)
            }
        } finally {
            kotlinx.coroutines.Dispatchers.resetMain()
        }
    }
}
