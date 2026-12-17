package com.example.ui.state

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalAppPreferences
import com.example.data.local.LocalBackupManager
import com.example.data.local.StoredAppSettings
import com.example.data.local.StoredGoogleAccount
import com.example.data.model.AnnualLottoBalance
import com.example.data.model.Bookmark
import com.example.data.model.BookmarkCategory
import com.example.data.model.BrowserTab
import com.example.data.model.CalendarEvent
import com.example.data.model.CalendarViewMode
import com.example.data.model.HistoryEntry
import com.example.data.model.LottoAutoWinMatch
import com.example.data.model.LottoDateUtils
import com.example.data.model.LottoDrawResult
import com.example.data.model.LottoDrawSchedule
import com.example.data.model.LottoEvaluationSummary
import com.example.data.model.LottoEvaluator
import com.example.data.model.LottoGameType
import com.example.data.model.LottoTicketRow
import com.example.data.model.LottoWinCategory
import com.example.data.model.LottoWinEntry
import com.example.data.model.MailMessage
import com.example.data.model.SavedLottoTicket
import com.example.data.repository.BookmarkRepository
import com.example.data.repository.CalendarRepository
import com.example.data.repository.CalendarUnauthorizedException
import com.example.data.repository.FetchedLottoDraw
import com.example.data.repository.GmailRepository
import com.example.data.repository.GmailUnauthorizedException
import com.example.data.repository.LottoDrawRepository
import com.example.data.repository.LottoTicketRepository
import com.example.data.repository.LottoTicketScanner
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

enum class AppDestination {
    DISCOVER,
    BROWSER,
    BOOKMARKS,
    CALENDAR,
    MAIL,
    LOTTO,
    NOTEBOOK,
    SETTINGS
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface CalendarUiState {
    data object Disconnected : CalendarUiState
    data object Loading : CalendarUiState
    data class Loaded(val events: List<CalendarEvent>) : CalendarUiState
    data class Error(val message: String, val needsReauth: Boolean = false) : CalendarUiState
}

sealed interface MailUiState {
    data object Disconnected : MailUiState
    data object Loading : MailUiState
    data class Loaded(
        val messages: List<MailMessage>,
        val activeQuery: String = ""
    ) : MailUiState
    data class Error(val message: String, val needsReauth: Boolean = false) : MailUiState
}

class SeitenWeltViewModel(
    private val repository: BookmarkRepository,
    private val lottoTicketRepository: LottoTicketRepository,
    private val localPreferences: LocalAppPreferences,
    private val backupManager: LocalBackupManager,
    private val calendarRepository: CalendarRepository = CalendarRepository(),
    private val gmailRepository: GmailRepository = GmailRepository(),
    private val lottoDrawRepository: LottoDrawRepository = LottoDrawRepository()
) : ViewModel() {

    private val _currentDestination = MutableStateFlow(AppDestination.DISCOVER)
    val currentDestination: StateFlow<AppDestination> = _currentDestination.asStateFlow()

    private val initialTab = BrowserTab(
        id = UUID.randomUUID().toString(),
        url = "",
        title = "Neuer Tab"
    )

    private val _tabs = MutableStateFlow(listOf(initialTab))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(initialTab.id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _sessionHistory = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val sessionHistory: StateFlow<List<HistoryEntry>> = _sessionHistory.asStateFlow()

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val uiMessages: SharedFlow<String> = _uiMessages.asSharedFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    val appSettings: StateFlow<StoredAppSettings> = localPreferences.settingsFlow
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Fehler beim Laden der App-Einstellungen", error)
            emit(StoredAppSettings())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = StoredAppSettings()
        )

    val selectedLottoYear: StateFlow<Int> = appSettings
        .map { it.selectedLottoYear }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Fehler beim Bestimmen des Lotto-Jahres", error)
            emit(LottoDateUtils.currentYear())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = LottoDateUtils.currentYear()
        )

    val googleAccountState: StateFlow<StoredGoogleAccount> = localPreferences.googleAccountFlow
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Fehler beim Laden des Google-Kontostatus", error)
            emit(StoredGoogleAccount())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = StoredGoogleAccount()
        )

    private val _isGoogleAuthBusy = MutableStateFlow(false)
    val isGoogleAuthBusy: StateFlow<Boolean> = _isGoogleAuthBusy.asStateFlow()

    private var calendarAccessToken: String? = null
    private var loadedRangeStartMillis: Long = 0L
    private var loadedRangeEndMillis: Long = 0L

    private val _isCalendarConnected = MutableStateFlow(false)
    val isCalendarConnected: StateFlow<Boolean> = _isCalendarConnected.asStateFlow()

    private val _calendarViewMode = MutableStateFlow(CalendarViewMode.MONTH)
    val calendarViewMode: StateFlow<CalendarViewMode> = _calendarViewMode.asStateFlow()

    private val _selectedDateUtcMillis = MutableStateFlow(todayUtcMidnightMillis())
    val selectedDateUtcMillis: StateFlow<Long> = _selectedDateUtcMillis.asStateFlow()

    private val _calendarState = MutableStateFlow<CalendarUiState>(CalendarUiState.Disconnected)
    val calendarState: StateFlow<CalendarUiState> = _calendarState.asStateFlow()

    private val _isCalendarMutating = MutableStateFlow(false)
    val isCalendarMutating: StateFlow<Boolean> = _isCalendarMutating.asStateFlow()

    private var gmailAccessToken: String? = null

    private val _isGmailConnected = MutableStateFlow(false)
    val isGmailConnected: StateFlow<Boolean> = _isGmailConnected.asStateFlow()

    private val _mailSearchQuery = MutableStateFlow("")
    val mailSearchQuery: StateFlow<String> = _mailSearchQuery.asStateFlow()

    private val _mailState = MutableStateFlow<MailUiState>(MailUiState.Disconnected)
    val mailState: StateFlow<MailUiState> = _mailState.asStateFlow()

    private val _isMailMutating = MutableStateFlow(false)
    val isMailMutating: StateFlow<Boolean> = _isMailMutating.asStateFlow()

    private val _lottoGameType = MutableStateFlow(LottoGameType.LOTTO_6AUS49)
    val lottoGameType: StateFlow<LottoGameType> = _lottoGameType.asStateFlow()

    private val _lottoTicketsByGame = MutableStateFlow<Map<LottoGameType, List<LottoTicketRow>>>(emptyMap())
    val lottoTicketRows: StateFlow<List<LottoTicketRow>> = combine(
        _lottoGameType,
        _lottoTicketsByGame
    ) { gameType, map ->
        map[gameType].orEmpty()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    private val _lottoLosnummer = MutableStateFlow("")
    val lottoLosnummer: StateFlow<String> = _lottoLosnummer.asStateFlow()

    private val _lottoSpiel77Enabled = MutableStateFlow(false)
    val lottoSpiel77Enabled: StateFlow<Boolean> = _lottoSpiel77Enabled.asStateFlow()

    private val _lottoSuper6Enabled = MutableStateFlow(false)
    val lottoSuper6Enabled: StateFlow<Boolean> = _lottoSuper6Enabled.asStateFlow()

    private val _lottoDrawsByGame = MutableStateFlow<Map<LottoGameType, LottoDrawResult>>(emptyMap())
    val lottoDrawResult: StateFlow<LottoDrawResult> = combine(
        _lottoGameType,
        _lottoDrawsByGame
    ) { gameType, map ->
        map[gameType] ?: LottoDrawResult()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = LottoDrawResult()
    )

    private val _lottoIsScanning = MutableStateFlow(false)
    val lottoIsScanning: StateFlow<Boolean> = _lottoIsScanning.asStateFlow()

    private val _lottoIsFetchingDraw = MutableStateFlow(false)
    val lottoIsFetchingDraw: StateFlow<Boolean> = _lottoIsFetchingDraw.asStateFlow()

    private val _lottoDrawMetaByGame = MutableStateFlow<Map<LottoGameType, String>>(emptyMap())
    val lottoDrawMeta: StateFlow<String?> = combine(
        _lottoGameType,
        _lottoDrawMetaByGame
    ) { gameType, map ->
        map[gameType]
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null
    )

    private val _lottoRawOcrText = MutableStateFlow("")
    val lottoRawOcrText: StateFlow<String> = _lottoRawOcrText.asStateFlow()

    private val _lottoScannedImageUri = MutableStateFlow<Uri?>(null)
    val lottoScannedImageUri: StateFlow<Uri?> = _lottoScannedImageUri.asStateFlow()

    private val _lottoGeneratorRowCount = MutableStateFlow(2)
    val lottoGeneratorRowCount: StateFlow<Int> = _lottoGeneratorRowCount.asStateFlow()

    private val _lottoGeneratedByGame = MutableStateFlow(
        mapOf(
            LottoGameType.LOTTO_6AUS49 to LottoEvaluator.generateRows(2, LottoGameType.LOTTO_6AUS49),
            LottoGameType.EUROJACKPOT to LottoEvaluator.generateRows(2, LottoGameType.EUROJACKPOT)
        )
    )
    val lottoGeneratedRows: StateFlow<List<LottoTicketRow>> = combine(
        _lottoGameType,
        _lottoGeneratedByGame
    ) { gameType, map ->
        map[gameType].orEmpty()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    private val _lottoGeneratedLosnummer = MutableStateFlow(LottoEvaluator.generateLosnummer())
    val lottoGeneratedLosnummer: StateFlow<String> = _lottoGeneratedLosnummer.asStateFlow()

    val lottoEvaluationSummary: StateFlow<LottoEvaluationSummary> = combine(
        _lottoGameType,
        _lottoTicketsByGame,
        _lottoLosnummer,
        _lottoDrawsByGame,
        combine(_lottoSpiel77Enabled, _lottoSuper6Enabled) { s77, s6 -> s77 to s6 }
    ) { gameType, ticketsMap, losnummer, drawsMap, addons ->
        LottoEvaluator.evaluate(
            rows = ticketsMap[gameType].orEmpty(),
            losnummer = losnummer,
            draw = drawsMap[gameType] ?: LottoDrawResult(),
            gameType = gameType,
            spiel77Enabled = gameType == LottoGameType.LOTTO_6AUS49 && addons.first,
            super6Enabled = gameType == LottoGameType.LOTTO_6AUS49 && addons.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = LottoEvaluator.evaluate(emptyList(), "", LottoDrawResult(), LottoGameType.LOTTO_6AUS49)
    )

    private val _isLottoMutating = MutableStateFlow(false)
    val isLottoMutating: StateFlow<Boolean> = _isLottoMutating.asStateFlow()

    val savedLottoTicketsState: StateFlow<UiState<List<SavedLottoTicket>>> =
        lottoTicketRepository.observeTickets()
            .map<List<SavedLottoTicket>, UiState<List<SavedLottoTicket>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Fehler beim Beobachten der Lottoscheine", error)
                emit(UiState.Error(error.localizedMessage ?: "Lottoscheine konnten nicht geladen werden."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = UiState.Loading
            )

    val allWinEntries: StateFlow<List<LottoWinEntry>> =
        lottoTicketRepository.observeAllWinEntries()
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Fehler beim Laden der Jahres-Gewinne", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

    val availableLottoYears: StateFlow<List<Int>> = allWinEntries
        .map { entries ->
            val current = LottoDateUtils.currentYear()
            val entryYears = entries.map { it.year }
            (listOf(current - 1, current, current + 1) + entryYears)
                .distinct()
                .sorted()
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Fehler beim Laden verfügbarer Lotto-Jahre", error)
            val current = LottoDateUtils.currentYear()
            emit(listOf(current - 1, current, current + 1))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = listOf(
                LottoDateUtils.currentYear() - 1,
                LottoDateUtils.currentYear(),
                LottoDateUtils.currentYear() + 1
            )
        )

    val annualLottoBalance: StateFlow<AnnualLottoBalance> = combine(
        selectedLottoYear,
        allWinEntries
    ) { year, entries ->
        AnnualLottoBalance.computeForYear(year, entries)
    }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Fehler beim Berechnen der Jahres-Gewinnbilanz", error)
            emit(AnnualLottoBalance.computeForYear(LottoDateUtils.currentYear(), emptyList()))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AnnualLottoBalance.computeForYear(LottoDateUtils.currentYear(), emptyList())
        )

    val bookmarksState: StateFlow<UiState<List<Bookmark>>> =
        repository.observeBookmarks()
            .map<List<Bookmark>, UiState<List<Bookmark>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Fehler beim Beobachten der Lesezeichen", error)
                emit(UiState.Error(error.localizedMessage ?: "Lesezeichen konnten nicht geladen werden."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = UiState.Loading
            )

    // Background automatic win notification state
    private val latestFetchedDraws = MutableStateFlow<Map<LottoGameType, FetchedLottoDraw>>(emptyMap())
    private var lastAutoCheckTimestampMillis = 0L

    private val _autoWinMatches = MutableStateFlow<List<LottoAutoWinMatch>>(emptyList())
    val autoWinMatches: StateFlow<List<LottoAutoWinMatch>> = _autoWinMatches.asStateFlow()

    private val _pendingWinJump = MutableStateFlow<LottoAutoWinMatch?>(null)
    val pendingWinJump: StateFlow<LottoAutoWinMatch?> = _pendingWinJump.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val session = localPreferences.loadBrowserSessionOnce()
                if (session.tabs.isNotEmpty()) {
                    _tabs.value = session.tabs
                    _activeTabId.value = session.activeTabId
                        .takeIf { id -> session.tabs.any { it.id == id } }
                        ?: session.tabs.first().id
                }
                if (session.history.isNotEmpty()) {
                    _sessionHistory.value = session.history
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Browser-Sitzung konnte beim Start nicht wiederhergestellt werden", t)
            }
        }

        // Re-evaluate saved tickets automatically whenever tickets or latest fetched draws change
        viewModelScope.launch {
            try {
                combine(
                    savedLottoTicketsState,
                    latestFetchedDraws,
                    appSettings
                ) { ticketState, draws, settings ->
                    Triple(ticketState, draws, settings)
                }
                    .catch { error ->
                        if (error is CancellationException) throw error
                        Log.w(TAG, "Automatische Gewinn-Kombination fehlgeschlagen", error)
                    }
                    .collect { (ticketState, draws, settings) ->
                        try {
                            if (settings.autoCheckLottoWins && ticketState is UiState.Success && draws.isNotEmpty()) {
                                evaluateTicketsAgainstLatestDraws(ticketState.data, draws)
                            } else if (!settings.autoCheckLottoWins) {
                                _autoWinMatches.value = emptyList()
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (t: Throwable) {
                            Log.w(TAG, "Automatische Gewinnprüfung im Stream fehlgeschlagen", t)
                            _autoWinMatches.value = emptyList()
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Automatischer Gewinn-Observer beendet", t)
            }
        }

        // Run initial automatic background check when app opens
        checkSavedTicketsInBackground(forceRefresh = true)
    }

    fun navigateTo(destination: AppDestination) {
        _currentDestination.value = destination
        if (destination == AppDestination.LOTTO) {
            checkSavedTicketsInBackground(forceRefresh = false)
        }
    }

    fun checkSavedTicketsInBackground(forceRefresh: Boolean = false) {
        val autoCheckEnabled = try {
            appSettings.value.autoCheckLottoWins
        } catch (_: Throwable) {
            true
        }
        if (!autoCheckEnabled) return
        val now = System.currentTimeMillis()
        if (!forceRefresh && latestFetchedDraws.value.isNotEmpty() && now - lastAutoCheckTimestampMillis < 120_000L) {
            val tickets = (savedLottoTicketsState.value as? UiState.Success)?.data.orEmpty()
            viewModelScope.launch {
                try {
                    evaluateTicketsAgainstLatestDraws(tickets, latestFetchedDraws.value)
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Log.w(TAG, "Zwischengespeicherte Gewinnprüfung fehlgeschlagen", t)
                }
            }
            return
        }
        viewModelScope.launch {
            try {
                lastAutoCheckTimestampMillis = System.currentTimeMillis()
                val (d649, dEj) = supervisorScope {
                    val d649Deferred = async {
                        try {
                            lottoDrawRepository.fetchLatestDraw(LottoGameType.LOTTO_6AUS49).getOrNull()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (t: Throwable) {
                            Log.w(TAG, "Hintergrund-Abruf 6aus49 fehlgeschlagen", t)
                            null
                        }
                    }
                    val dEjDeferred = async {
                        try {
                            lottoDrawRepository.fetchLatestDraw(LottoGameType.EUROJACKPOT).getOrNull()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (t: Throwable) {
                            Log.w(TAG, "Hintergrund-Abruf Eurojackpot fehlgeschlagen", t)
                            null
                        }
                    }
                    d649Deferred.await() to dEjDeferred.await()
                }

                val updatedMap = buildMap {
                    d649?.let { put(LottoGameType.LOTTO_6AUS49, it) }
                    dEj?.let { put(LottoGameType.EUROJACKPOT, it) }
                }
                if (updatedMap.isNotEmpty()) {
                    latestFetchedDraws.update { it + updatedMap }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Automatische Gewinnprüfung im Hintergrund fehlgeschlagen", t)
            }
        }
    }

    private suspend fun evaluateTicketsAgainstLatestDraws(
        tickets: List<SavedLottoTicket>,
        draws: Map<LottoGameType, FetchedLottoDraw>
    ) {
        if (tickets.isEmpty() || draws.isEmpty()) {
            _autoWinMatches.value = emptyList()
            return
        }
        val matches = mutableListOf<LottoAutoWinMatch>()
        for (ticket in tickets) {
            try {
                val gameType = ticket.resolvedGameType()
                val fetched = draws[gameType] ?: continue
                val draw = fetched.drawResult
                val summary = LottoEvaluator.evaluate(
                    rows = ticket.toTicketRows(),
                    losnummer = ticket.losnummer,
                    draw = draw,
                    gameType = gameType,
                    explicitTicketSuperzahl = ticket.effectiveSuperzahl(),
                    spiel77Enabled = ticket.spiel77Enabled,
                    super6Enabled = ticket.super6Enabled
                )
                if (summary.hasAnyWin) {
                    matches += LottoAutoWinMatch(
                        ticket = ticket,
                        drawResult = draw,
                        drawDateLabel = fetched.formattedSummaryLabel(),
                        summary = summary
                    )
                    // Record automatic wins into annual balance without duplicate counting
                    lottoTicketRepository.recordEvaluationWinsForTicket(ticket, draw)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Gewinnauswertung für Schein ${ticket.id} fehlgeschlagen", t)
            }
        }
        _autoWinMatches.value = matches
    }

    fun onWinBannerClicked() {
        val target = _autoWinMatches.value.firstOrNull() ?: return
        _pendingWinJump.value = target
        _currentDestination.value = AppDestination.LOTTO
    }

    fun consumePendingWinJump() {
        _pendingWinJump.value = null
    }

    private fun persistTabsAsync() {
        val currentTabs = _tabs.value
        val currentActive = _activeTabId.value
        viewModelScope.launch {
            try {
                localPreferences.saveBrowserTabs(currentTabs, currentActive)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Tabs konnten nicht gespeichert werden", t)
            }
        }
    }

    private fun persistHistoryAsync() {
        val currentHistory = _sessionHistory.value
        viewModelScope.launch {
            try {
                localPreferences.saveSessionHistory(currentHistory)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Verlauf konnte nicht gespeichert werden", t)
            }
        }
    }

    fun openUrlInActiveTab(rawInput: String, titleHint: String? = null) {
        val targetUrl = normalizeInputToUrl(rawInput)
        if (targetUrl.isBlank()) return
        val currentId = _activeTabId.value
        _tabs.update { currentTabs ->
            currentTabs.map { tab ->
                if (tab.id == currentId) {
                    tab.copy(
                        url = targetUrl,
                        title = titleHint ?: extractHost(targetUrl),
                        errorMessage = null,
                        loadNonce = tab.loadNonce + 1L
                    )
                } else {
                    tab
                }
            }
        }
        persistTabsAsync()
        _currentDestination.value = AppDestination.BROWSER
    }

    fun openNewTab(rawInput: String = "", titleHint: String? = null) {
        val targetUrl = if (rawInput.isBlank()) "" else normalizeInputToUrl(rawInput)
        val newTab = BrowserTab(
            id = UUID.randomUUID().toString(),
            url = targetUrl,
            title = titleHint ?: if (targetUrl.isBlank()) "Neuer Tab" else extractHost(targetUrl)
        )
        _tabs.update { it + newTab }
        _activeTabId.value = newTab.id
        persistTabsAsync()
        _currentDestination.value = AppDestination.BROWSER
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            _activeTabId.value = tabId
            persistTabsAsync()
            _currentDestination.value = AppDestination.BROWSER
        }
    }

    fun closeTab(tabId: String) {
        val currentTabs = _tabs.value
        if (currentTabs.size <= 1) {
            val replacement = BrowserTab(
                id = UUID.randomUUID().toString(),
                url = "",
                title = "Neuer Tab"
            )
            _tabs.value = listOf(replacement)
            _activeTabId.value = replacement.id
            persistTabsAsync()
            return
        }
        val filtered = currentTabs.filterNot { it.id == tabId }
        _tabs.value = filtered
        if (_activeTabId.value == tabId) {
            _activeTabId.value = filtered.last().id
        }
        persistTabsAsync()
    }

    fun updateTabState(
        tabId: String,
        url: String? = null,
        title: String? = null,
        progress: Int? = null,
        isLoading: Boolean? = null,
        canGoBack: Boolean? = null,
        canGoForward: Boolean? = null,
        errorMessage: String? = null,
        clearError: Boolean = false
    ) {
        var structuralChange = false
        _tabs.update { currentTabs ->
            currentTabs.map { tab ->
                if (tab.id == tabId) {
                    if ((url != null && url != tab.url) || (title != null && title.isNotBlank() && title != tab.title)) {
                        structuralChange = true
                    }
                    tab.copy(
                        url = url ?: tab.url,
                        title = title?.takeIf { it.isNotBlank() } ?: tab.title,
                        progress = progress ?: tab.progress,
                        isLoading = isLoading ?: tab.isLoading,
                        canGoBack = canGoBack ?: tab.canGoBack,
                        canGoForward = canGoForward ?: tab.canGoForward,
                        errorMessage = if (clearError) null else (errorMessage ?: tab.errorMessage)
                    )
                } else {
                    tab
                }
            }
        }
        if (structuralChange) {
            persistTabsAsync()
        }
    }

    fun toggleDesktopMode(tabId: String) {
        _tabs.update { currentTabs ->
            currentTabs.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(isDesktopMode = !tab.isDesktopMode, loadNonce = tab.loadNonce + 1L)
                } else {
                    tab
                }
            }
        }
        persistTabsAsync()
    }

    fun recordVisit(url: String, title: String) {
        if (url.isBlank() || url == "about:blank") return
        val domain = extractHost(url)
        val cleanTitle = title.trim().ifBlank { domain }
        val entry = HistoryEntry(
            url = url,
            title = cleanTitle,
            domain = domain,
            visitedAtMillis = System.currentTimeMillis()
        )
        _sessionHistory.update { current ->
            (listOf(entry) + current.filterNot { it.url == url }).take(15)
        }
        persistHistoryAsync()
    }

    fun saveBookmark(
        title: String,
        url: String,
        category: BookmarkCategory,
        note: String,
        favorite: Boolean,
        successMessage: String
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.addBookmark(title, url, category, note, favorite)
            _isMutating.value = false
            result.onSuccess {
                _uiMessages.tryEmit(successMessage)
            }.onFailure { err ->
                _uiMessages.tryEmit(err.localizedMessage ?: "Speichern fehlgeschlagen.")
            }
        }
    }

    fun updateBookmark(
        bookmarkId: String,
        title: String,
        url: String,
        category: BookmarkCategory,
        note: String,
        favorite: Boolean,
        successMessage: String
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateBookmark(bookmarkId, title, url, category, note, favorite)
            _isMutating.value = false
            result.onSuccess {
                _uiMessages.tryEmit(successMessage)
            }.onFailure { err ->
                _uiMessages.tryEmit(err.localizedMessage ?: "Aktualisierung fehlgeschlagen.")
            }
        }
    }

    fun toggleFavorite(bookmarkId: String, favorite: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleFavorite(bookmarkId, favorite)
            result.onFailure { err ->
                _uiMessages.tryEmit(err.localizedMessage ?: "Favorit konnte nicht geändert werden.")
            }
        }
    }

    fun deleteBookmark(bookmarkId: String, successMessage: String) {
        viewModelScope.launch {
            val result = repository.deleteBookmark(bookmarkId)
            result.onSuccess {
                _uiMessages.tryEmit(successMessage)
            }.onFailure { err ->
                _uiMessages.tryEmit(err.localizedMessage ?: "Löschen fehlgeschlagen.")
            }
        }
    }

    // Settings & Backup
    fun setAutoCheckLottoWins(enabled: Boolean) {
        viewModelScope.launch {
            try {
                localPreferences.setAutoCheckLottoWins(enabled)
                if (enabled) {
                    checkSavedTicketsInBackground(forceRefresh = true)
                } else {
                    _autoWinMatches.value = emptyList()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Auto-Check-Einstellung fehlgeschlagen", t)
            }
        }
    }

    fun selectLottoYear(year: Int) {
        viewModelScope.launch {
            try {
                localPreferences.setSelectedLottoYear(year)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Lotto-Jahr konnte nicht gespeichert werden", t)
            }
        }
    }

    fun exportLocalBackup(uri: Uri, successTemplate: String, errorFallback: String) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val result = backupManager.exportToUri(uri)
                result.onSuccess { summary ->
                    _uiMessages.tryEmit(
                        safeFormatTemplate(
                            successTemplate,
                            summary.bookmarkCount,
                            summary.noteCount,
                            summary.ticketCount,
                            summary.winEntryCount
                        )
                    )
                }.onFailure { err ->
                    Log.w(TAG, "Backup-Export fehlgeschlagen", err)
                    _uiMessages.tryEmit(errorFallback)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Backup-Export unerwarteter Fehler", t)
                _uiMessages.tryEmit(errorFallback)
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun importLocalBackup(uri: Uri, successTemplate: String, errorFallback: String) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            try {
                val result = backupManager.importFromUri(uri)
                result.onSuccess { summary ->
                    _uiMessages.tryEmit(
                        safeFormatTemplate(
                            successTemplate,
                            summary.importedBookmarks,
                            summary.importedNotes,
                            summary.importedTickets,
                            summary.importedWinEntries
                        )
                    )
                }.onFailure { err ->
                    Log.w(TAG, "Backup-Import fehlgeschlagen", err)
                    _uiMessages.tryEmit(errorFallback)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Backup-Import unerwarteter Fehler", t)
                _uiMessages.tryEmit(errorFallback)
            } finally {
                _isBackupBusy.value = false
            }
        }
    }

    fun hasCalendarToken(): Boolean = !calendarAccessToken.isNullOrBlank()

    fun setCalendarViewMode(mode: CalendarViewMode) {
        _calendarViewMode.value = mode
    }

    fun selectCalendarDate(dateUtcMillis: Long) {
        _selectedDateUtcMillis.value = dateUtcMillis
        ensureCalendarRangeForDate(dateUtcMillis)
    }

    fun jumpCalendarToToday() {
        val today = todayUtcMidnightMillis()
        _selectedDateUtcMillis.value = today
        ensureCalendarRangeForDate(today)
    }

    fun shiftCalendarPeriod(direction: Int) {
        val utc = TimeZone.getTimeZone("UTC")
        val cal = Calendar.getInstance(utc).apply {
            timeInMillis = _selectedDateUtcMillis.value
            when (_calendarViewMode.value) {
                CalendarViewMode.WEEK -> add(Calendar.DAY_OF_MONTH, direction * 7)
                CalendarViewMode.MONTH -> {
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, direction)
                }
            }
        }
        val target = cal.timeInMillis
        _selectedDateUtcMillis.value = target
        ensureCalendarRangeForDate(target)
    }

    private fun ensureCalendarRangeForDate(dateUtcMillis: Long) {
        val token = calendarAccessToken ?: return
        if (token.isBlank()) return
        val localProbe = utcDateToLocalStartMillis(dateUtcMillis)
        val buffer = 7L * 24L * 60L * 60L * 1000L
        if (loadedRangeStartMillis == 0L ||
            localProbe - buffer < loadedRangeStartMillis ||
            localProbe + buffer > loadedRangeEndMillis
        ) {
            refreshCalendarEvents()
        }
    }

    fun setGoogleAuthBusy(busy: Boolean) {
        _isGoogleAuthBusy.value = busy
    }

    fun onGoogleAccountSignedIn(email: String, displayName: String) {
        viewModelScope.launch {
            try {
                localPreferences.saveGoogleAccount(email = email, displayName = displayName)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Google-Konto konnte nicht lokal gespeichert werden", t)
            }
        }
    }

    fun onGoogleWorkspaceTokenAcquired(
        accessToken: String,
        successMessage: String? = null
    ) {
        if (accessToken.isBlank()) return
        calendarAccessToken = accessToken
        gmailAccessToken = accessToken
        _isCalendarConnected.value = true
        _isGmailConnected.value = true
        _isGoogleAuthBusy.value = false
        if (!googleAccountState.value.isSignedIn) {
            onGoogleAccountSignedIn(email = "", displayName = "")
        }
        refreshCalendarEvents()
        refreshMailMessages()
        if (!successMessage.isNullOrBlank()) {
            _uiMessages.tryEmit(successMessage)
        }
    }

    fun signOutGoogleAccount(successMessage: String) {
        viewModelScope.launch {
            try {
                localPreferences.clearGoogleAccount()
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Google-Konto konnte nicht gelöscht werden", t)
            }
            calendarAccessToken = null
            gmailAccessToken = null
            loadedRangeStartMillis = 0L
            loadedRangeEndMillis = 0L
            _isCalendarConnected.value = false
            _isGmailConnected.value = false
            _isGoogleAuthBusy.value = false
            _calendarState.value = CalendarUiState.Disconnected
            _mailState.value = MailUiState.Disconnected
            _uiMessages.tryEmit(successMessage)
        }
    }

    fun onCalendarTokenAcquired(accessToken: String) {
        if (accessToken.isBlank()) return
        calendarAccessToken = accessToken
        _isCalendarConnected.value = true
        refreshCalendarEvents()
    }

    fun refreshCalendarEvents() {
        val token = calendarAccessToken
        if (token.isNullOrBlank()) {
            _calendarState.value = CalendarUiState.Disconnected
            return
        }
        val (rangeStart, rangeEnd) = computeFetchWindowForUtcDate(_selectedDateUtcMillis.value)
        viewModelScope.launch {
            if (_calendarState.value !is CalendarUiState.Loaded) {
                _calendarState.value = CalendarUiState.Loading
            }
            val result = calendarRepository.fetchEventsInRange(token, rangeStart, rangeEnd)
            result.onSuccess { events ->
                loadedRangeStartMillis = rangeStart
                loadedRangeEndMillis = rangeEnd
                _calendarState.value = CalendarUiState.Loaded(events)
            }.onFailure { err ->
                if (err is CalendarUnauthorizedException) {
                    calendarAccessToken = null
                    _isCalendarConnected.value = false
                    loadedRangeStartMillis = 0L
                    loadedRangeEndMillis = 0L
                    _calendarState.value = CalendarUiState.Error(
                        message = err.localizedMessage ?: "Zugriff abgelaufen. Bitte erneut verbinden.",
                        needsReauth = true
                    )
                } else {
                    _calendarState.value = CalendarUiState.Error(
                        message = err.localizedMessage ?: "Termine konnten nicht geladen werden.",
                        needsReauth = false
                    )
                }
            }
        }
    }

    fun createCalendarEvent(
        title: String,
        description: String,
        location: String,
        dateMillis: Long,
        isAllDay: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        colorId: String?,
        reminderMinutes: Int?,
        successMessage: String
    ) {
        val token = calendarAccessToken
        if (token.isNullOrBlank()) {
            _calendarState.value = CalendarUiState.Disconnected
            return
        }
        viewModelScope.launch {
            _isCalendarMutating.value = true
            val result = calendarRepository.createEvent(
                accessToken = token,
                title = title,
                description = description,
                location = location,
                dateMillis = dateMillis,
                isAllDay = isAllDay,
                startHour = startHour,
                startMinute = startMinute,
                endHour = endHour,
                endMinute = endMinute,
                colorId = colorId,
                reminderMinutes = reminderMinutes
            )
            _isCalendarMutating.value = false
            result.onSuccess {
                _selectedDateUtcMillis.value = dateMillis
                _uiMessages.tryEmit(successMessage)
                refreshCalendarEvents()
            }.onFailure { err ->
                if (err is CalendarUnauthorizedException) {
                    calendarAccessToken = null
                    _isCalendarConnected.value = false
                    _calendarState.value = CalendarUiState.Error(
                        message = err.localizedMessage ?: "Zugriff abgelaufen. Bitte erneut verbinden.",
                        needsReauth = true
                    )
                }
                _uiMessages.tryEmit(err.localizedMessage ?: "Termin konnte nicht erstellt werden.")
            }
        }
    }

    fun updateCalendarEvent(
        eventId: String,
        title: String,
        description: String,
        location: String,
        dateMillis: Long,
        isAllDay: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        colorId: String?,
        reminderMinutes: Int?,
        successMessage: String
    ) {
        val token = calendarAccessToken
        if (token.isNullOrBlank()) {
            _calendarState.value = CalendarUiState.Disconnected
            return
        }
        viewModelScope.launch {
            _isCalendarMutating.value = true
            val result = calendarRepository.updateEvent(
                accessToken = token,
                eventId = eventId,
                title = title,
                description = description,
                location = location,
                dateMillis = dateMillis,
                isAllDay = isAllDay,
                startHour = startHour,
                startMinute = startMinute,
                endHour = endHour,
                endMinute = endMinute,
                colorId = colorId,
                reminderMinutes = reminderMinutes
            )
            _isCalendarMutating.value = false
            result.onSuccess {
                _selectedDateUtcMillis.value = dateMillis
                _uiMessages.tryEmit(successMessage)
                refreshCalendarEvents()
            }.onFailure { err ->
                if (err is CalendarUnauthorizedException) {
                    calendarAccessToken = null
                    _isCalendarConnected.value = false
                    _calendarState.value = CalendarUiState.Error(
                        message = err.localizedMessage ?: "Zugriff abgelaufen. Bitte erneut verbinden.",
                        needsReauth = true
                    )
                }
                _uiMessages.tryEmit(err.localizedMessage ?: "Termin konnte nicht aktualisiert werden.")
            }
        }
    }

    fun deleteCalendarEvent(eventId: String, successMessage: String) {
        val token = calendarAccessToken
        if (token.isNullOrBlank()) {
            _calendarState.value = CalendarUiState.Disconnected
            return
        }
        viewModelScope.launch {
            _isCalendarMutating.value = true
            val result = calendarRepository.deleteEvent(token, eventId)
            _isCalendarMutating.value = false
            result.onSuccess {
                _uiMessages.tryEmit(successMessage)
                refreshCalendarEvents()
            }.onFailure { err ->
                if (err is CalendarUnauthorizedException) {
                    calendarAccessToken = null
                    _isCalendarConnected.value = false
                    _calendarState.value = CalendarUiState.Error(
                        message = err.localizedMessage ?: "Zugriff abgelaufen. Bitte erneut verbinden.",
                        needsReauth = true
                    )
                }
                _uiMessages.tryEmit(err.localizedMessage ?: "Termin konnte nicht gelöscht werden.")
            }
        }
    }

    fun emitUiMessage(message: String) {
        _uiMessages.tryEmit(message)
    }

    fun openGoogleCalendarWeb() {
        openUrlInActiveTab("https://calendar.google.com", "Google Calendar")
    }

    fun hasGmailToken(): Boolean = !gmailAccessToken.isNullOrBlank()

    fun onGmailTokenAcquired(accessToken: String) {
        if (accessToken.isBlank()) return
        gmailAccessToken = accessToken
        _isGmailConnected.value = true
        refreshMailMessages()
    }

    fun updateMailSearchQuery(query: String) {
        _mailSearchQuery.value = query
    }

    fun searchMail(query: String) {
        _mailSearchQuery.value = query
        refreshMailMessages(queryOverride = query)
    }

    fun refreshMailMessages(queryOverride: String? = null) {
        val token = gmailAccessToken
        if (token.isNullOrBlank()) {
            _mailState.value = MailUiState.Disconnected
            return
        }
        val queryToUse = (queryOverride ?: _mailSearchQuery.value).trim()
        viewModelScope.launch {
            if (_mailState.value !is MailUiState.Loaded || queryOverride != null) {
                _mailState.value = MailUiState.Loading
            } else {
                _isMailMutating.value = true
            }
            val result = gmailRepository.fetchMessages(token, queryToUse)
            _isMailMutating.value = false
            result.onSuccess { messages ->
                _mailState.value = MailUiState.Loaded(messages = messages, activeQuery = queryToUse)
            }.onFailure { err ->
                if (err is GmailUnauthorizedException) {
                    gmailAccessToken = null
                    _isGmailConnected.value = false
                    _mailState.value = MailUiState.Error(
                        message = err.localizedMessage ?: "Zugriff abgelaufen. Bitte erneut verbinden.",
                        needsReauth = true
                    )
                } else {
                    _mailState.value = MailUiState.Error(
                        message = err.localizedMessage ?: "E-Mails konnten nicht geladen werden.",
                        needsReauth = false
                    )
                }
            }
        }
    }

    fun markMailAsRead(messageId: String) {
        val token = gmailAccessToken ?: return
        val currentLoaded = _mailState.value as? MailUiState.Loaded ?: return
        val target = currentLoaded.messages.firstOrNull { it.id == messageId } ?: return
        if (!target.isUnread) return

        _mailState.value = currentLoaded.copy(
            messages = currentLoaded.messages.map {
                if (it.id == messageId) it.copy(isUnread = false) else it
            }
        )
        viewModelScope.launch {
            val result = gmailRepository.markAsRead(token, messageId)
            result.onFailure { err ->
                if (err is GmailUnauthorizedException) {
                    gmailAccessToken = null
                    _isGmailConnected.value = false
                    _mailState.value = MailUiState.Error(
                        message = err.localizedMessage ?: "Zugriff abgelaufen. Bitte erneut verbinden.",
                        needsReauth = true
                    )
                }
            }
        }
    }

    fun sendMail(
        to: String,
        subject: String,
        body: String,
        replyToThreadId: String? = null,
        inReplyToMessageId: String? = null,
        successMessage: String
    ) {
        val token = gmailAccessToken
        if (token.isNullOrBlank()) {
            _mailState.value = MailUiState.Disconnected
            return
        }
        viewModelScope.launch {
            _isMailMutating.value = true
            val result = gmailRepository.sendMessage(
                accessToken = token,
                to = to,
                subject = subject,
                body = body,
                replyToThreadId = replyToThreadId,
                inReplyToMessageId = inReplyToMessageId
            )
            _isMailMutating.value = false
            result.onSuccess {
                _uiMessages.tryEmit(successMessage)
                refreshMailMessages()
            }.onFailure { err ->
                if (err is GmailUnauthorizedException) {
                    gmailAccessToken = null
                    _isGmailConnected.value = false
                    _mailState.value = MailUiState.Error(
                        message = err.localizedMessage ?: "Zugriff abgelaufen. Bitte erneut verbinden.",
                        needsReauth = true
                    )
                }
                _uiMessages.tryEmit(err.localizedMessage ?: "E-Mail konnte nicht gesendet werden.")
            }
        }
    }

    fun deleteMail(messageId: String, successMessage: String) {
        val token = gmailAccessToken
        if (token.isNullOrBlank()) {
            _mailState.value = MailUiState.Disconnected
            return
        }
        viewModelScope.launch {
            _isMailMutating.value = true
            val result = gmailRepository.trashMessage(token, messageId)
            _isMailMutating.value = false
            result.onSuccess {
                val currentLoaded = _mailState.value as? MailUiState.Loaded
                if (currentLoaded != null) {
                    _mailState.value = currentLoaded.copy(
                        messages = currentLoaded.messages.filterNot { it.id == messageId }
                    )
                }
                _uiMessages.tryEmit(successMessage)
                refreshMailMessages()
            }.onFailure { err ->
                if (err is GmailUnauthorizedException) {
                    gmailAccessToken = null
                    _isGmailConnected.value = false
                    _mailState.value = MailUiState.Error(
                        message = err.localizedMessage ?: "Zugriff abgelaufen. Bitte erneut verbinden.",
                        needsReauth = true
                    )
                }
                _uiMessages.tryEmit(err.localizedMessage ?: "E-Mail konnte nicht gelöscht werden.")
            }
        }
    }

    fun openGmailWeb() {
        openUrlInActiveTab("https://mail.google.com", "Gmail")
    }

    fun selectLottoGameType(gameType: LottoGameType) {
        _lottoGameType.value = gameType
    }

    fun scanLottoTicket(
        context: Context,
        uri: Uri,
        gameLabel6aus49: String,
        gameLabelEurojackpot: String,
        successTemplate: String,
        emptyMessage: String,
        errorMessage: String
    ) {
        val appContext = context.applicationContext
        val preferredGame = _lottoGameType.value
        _lottoScannedImageUri.value = uri
        viewModelScope.launch {
            _lottoIsScanning.value = true
            try {
                val result = LottoTicketScanner.scanTicketFromUri(appContext, uri, preferredGame)
                result.onSuccess { scan ->
                    _lottoRawOcrText.value = scan.rawText
                    val resolvedType = scan.detectedGameType ?: preferredGame
                    if (scan.detectedGameType != null) {
                        _lottoGameType.value = scan.detectedGameType
                    }
                    if (resolvedType == LottoGameType.LOTTO_6AUS49) {
                        if (scan.losnummer.isNotBlank()) {
                            _lottoLosnummer.value = scan.losnummer
                        } else if (scan.detectedSuperzahl != null && _lottoLosnummer.value.isBlank()) {
                            _lottoLosnummer.value = scan.detectedSuperzahl.toString()
                        }
                    }
                    if (scan.rows.isNotEmpty()) {
                        val mappedRows = scan.rows.map { parsed ->
                            LottoTicketRow(
                                numbers = LottoEvaluator.normalizeRow(parsed.numbers, resolvedType),
                                eurozahlen = if (resolvedType == LottoGameType.EUROJACKPOT) {
                                    LottoEvaluator.normalizeEurozahlen(parsed.eurozahlen)
                                } else {
                                    emptyList()
                                }
                            )
                        }
                        _lottoTicketsByGame.update { current ->
                            current + (resolvedType to mappedRows)
                        }
                        val label = if (resolvedType == LottoGameType.EUROJACKPOT) {
                            gameLabelEurojackpot
                        } else {
                            gameLabel6aus49
                        }
                        _uiMessages.tryEmit(safeFormatTemplate(successTemplate, label, mappedRows.size))
                    } else {
                        _uiMessages.tryEmit(emptyMessage)
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Lotto OCR Fehler", err)
                    _uiMessages.tryEmit(errorMessage)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Unerwarteter Lotto OCR Fehler", t)
                _uiMessages.tryEmit(errorMessage)
            } finally {
                _lottoIsScanning.value = false
            }
        }
    }

    fun updateLottoLosnummer(losnummer: String) {
        _lottoLosnummer.value = losnummer.filter { it.isDigit() }.take(LottoEvaluator.LOSNUMMER_MAX_LENGTH)
    }

    fun toggleLottoSpiel77(enabled: Boolean) {
        _lottoSpiel77Enabled.value = enabled
    }

    fun toggleLottoSuper6(enabled: Boolean) {
        _lottoSuper6Enabled.value = enabled
    }

    fun updateLottoAddonWinningNumbers(spiel77: String? = null, super6: String? = null) {
        _lottoDrawsByGame.update { map ->
            val current = map[LottoGameType.LOTTO_6AUS49] ?: LottoDrawResult()
            map + (LottoGameType.LOTTO_6AUS49 to current.copy(
                spiel77Number = spiel77?.filter { it.isDigit() }?.take(LottoEvaluator.LOSNUMMER_MAX_LENGTH)
                    ?: current.spiel77Number,
                super6Number = super6?.filter { it.isDigit() }?.take(LottoEvaluator.SUPER6_DIGITS)
                    ?: current.super6Number
            ))
        }
    }

    fun updateLottoDrawDate(rawDate: String) {
        val gameType = _lottoGameType.value
        val iso = LottoDateUtils.parseGermanOrIsoToIso(rawDate)
        _lottoDrawsByGame.update { map ->
            val current = map[gameType] ?: LottoDrawResult()
            map + (gameType to current.copy(drawDateDisplay = rawDate, drawDateIso = iso))
        }
    }

    fun addLottoTicketRow(numbers: List<Int>, eurozahlen: List<Int> = emptyList()) {
        val gameType = _lottoGameType.value
        val normalizedMain = LottoEvaluator.normalizeRow(numbers, gameType)
        val normalizedEuro = if (gameType == LottoGameType.EUROJACKPOT) {
            LottoEvaluator.normalizeEurozahlen(eurozahlen)
        } else {
            emptyList()
        }
        if (normalizedMain.size != gameType.mainCount) return
        if (gameType == LottoGameType.EUROJACKPOT && normalizedEuro.size != gameType.euroCount) return
        _lottoTicketsByGame.update { map ->
            val current = map[gameType].orEmpty()
            if (current.size >= LottoEvaluator.MAX_ROWS) {
                map
            } else {
                map + (gameType to (current + LottoTicketRow(numbers = normalizedMain, eurozahlen = normalizedEuro)))
            }
        }
    }

    fun updateLottoTicketRow(rowId: String, numbers: List<Int>, eurozahlen: List<Int> = emptyList()) {
        val gameType = _lottoGameType.value
        val normalizedMain = LottoEvaluator.normalizeRow(numbers, gameType)
        val normalizedEuro = if (gameType == LottoGameType.EUROJACKPOT) {
            LottoEvaluator.normalizeEurozahlen(eurozahlen)
        } else {
            emptyList()
        }
        if (normalizedMain.size != gameType.mainCount) return
        if (gameType == LottoGameType.EUROJACKPOT && normalizedEuro.size != gameType.euroCount) return
        _lottoTicketsByGame.update { map ->
            val current = map[gameType].orEmpty()
            val updated = current.map { row ->
                if (row.id == rowId) row.copy(numbers = normalizedMain, eurozahlen = normalizedEuro) else row
            }
            map + (gameType to updated)
        }
    }

    fun deleteLottoTicketRow(rowId: String) {
        val gameType = _lottoGameType.value
        _lottoTicketsByGame.update { map ->
            val current = map[gameType].orEmpty()
            map + (gameType to current.filterNot { it.id == rowId })
        }
    }

    fun clearLottoTicket() {
        val gameType = _lottoGameType.value
        _lottoTicketsByGame.update { it + (gameType to emptyList()) }
        if (gameType == LottoGameType.LOTTO_6AUS49) {
            _lottoLosnummer.value = ""
        }
        _lottoRawOcrText.value = ""
        _lottoScannedImageUri.value = null
    }

    fun updateLottoWinningResult(numbers: List<Int>, eurozahlen: List<Int>? = null) {
        val gameType = _lottoGameType.value
        val normalizedMain = LottoEvaluator.normalizeRow(numbers, gameType)
        val normalizedEuro = eurozahlen?.let { LottoEvaluator.normalizeEurozahlen(it) }
        _lottoDrawsByGame.update { map ->
            val current = map[gameType] ?: LottoDrawResult()
            map + (gameType to current.copy(
                winningNumbers = normalizedMain,
                winningEurozahlen = normalizedEuro ?: current.winningEurozahlen
            ))
        }
        _lottoDrawMetaByGame.update { it - gameType }
    }

    fun updateLottoSuperzahl(superzahl: Int?) {
        val clamped = superzahl?.takeIf { it in LottoEvaluator.SUPERZAHL_MIN..LottoEvaluator.SUPERZAHL_MAX }
        _lottoDrawsByGame.update { map ->
            val current = map[LottoGameType.LOTTO_6AUS49] ?: LottoDrawResult()
            map + (LottoGameType.LOTTO_6AUS49 to current.copy(superzahl = clamped))
        }
    }

    fun toggleLottoWinningEurozahl(eurozahl: Int) {
        if (eurozahl !in 1..LottoEvaluator.EUROJACKPOT_EURO_MAX) return
        _lottoDrawsByGame.update { map ->
            val current = map[LottoGameType.EUROJACKPOT] ?: LottoDrawResult()
            val updated = if (eurozahl in current.winningEurozahlen) {
                current.winningEurozahlen - eurozahl
            } else if (current.winningEurozahlen.size < LottoGameType.EUROJACKPOT.euroCount) {
                (current.winningEurozahlen + eurozahl).sorted()
            } else {
                current.winningEurozahlen
            }
            map + (LottoGameType.EUROJACKPOT to current.copy(winningEurozahlen = updated))
        }
    }

    fun clearLottoDraw() {
        val gameType = _lottoGameType.value
        _lottoDrawsByGame.update { it + (gameType to LottoDrawResult()) }
        _lottoDrawMetaByGame.update { it - gameType }
    }

    fun fetchLatestLottoDraw(successTemplate: String, errorFallback: String) {
        val targetGame = _lottoGameType.value
        if (_lottoIsFetchingDraw.value) return
        viewModelScope.launch {
            _lottoIsFetchingDraw.value = true
            try {
                val result = lottoDrawRepository.fetchLatestDraw(targetGame)
                result.onSuccess { fetched ->
                    _lottoDrawsByGame.update { it + (targetGame to fetched.drawResult) }
                    val metaLabel = fetched.formattedSummaryLabel()
                    _lottoDrawMetaByGame.update { it + (targetGame to metaLabel) }
                    latestFetchedDraws.update { it + (targetGame to fetched) }
                    _uiMessages.tryEmit(safeFormatTemplate(successTemplate, metaLabel))
                }.onFailure { err ->
                    Log.w(TAG, "Fehler beim Abrufen der aktuellen Lottozahlen", err)
                    _uiMessages.tryEmit(errorFallback)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Unerwarteter Fehler beim Abrufen der aktuellen Lottozahlen", t)
                _uiMessages.tryEmit(errorFallback)
            } finally {
                _lottoIsFetchingDraw.value = false
            }
        }
    }

    fun setLottoGeneratorRowCount(count: Int) {
        val safeCount = count.coerceIn(1, 6)
        val gameType = _lottoGameType.value
        _lottoGeneratorRowCount.value = safeCount
        _lottoGeneratedByGame.update { map ->
            map + (gameType to LottoEvaluator.generateRows(safeCount, gameType))
        }
    }

    fun rollLottoGenerator() {
        val count = _lottoGeneratorRowCount.value.coerceIn(1, 6)
        val gameType = _lottoGameType.value
        _lottoGeneratedByGame.update { map ->
            map + (gameType to LottoEvaluator.generateRows(count, gameType))
        }
        if (gameType == LottoGameType.LOTTO_6AUS49) {
            _lottoGeneratedLosnummer.value = LottoEvaluator.generateLosnummer()
        }
    }

    fun transferGeneratedToChecker(transferredMsg: String) {
        val gameType = _lottoGameType.value
        val generated = _lottoGeneratedByGame.value[gameType].orEmpty().map {
            LottoTicketRow(numbers = it.numbers, eurozahlen = it.eurozahlen)
        }
        _lottoTicketsByGame.update { it + (gameType to generated) }
        if (gameType == LottoGameType.LOTTO_6AUS49) {
            _lottoLosnummer.value = _lottoGeneratedLosnummer.value
        }
        _lottoRawOcrText.value = ""
        _lottoScannedImageUri.value = null
        _uiMessages.tryEmit(transferredMsg)
    }

    fun saveLottoTicket(
        title: String,
        gameType: LottoGameType,
        rows: List<LottoTicketRow>,
        losnummer: String,
        superzahl: Int?,
        spiel77Enabled: Boolean,
        super6Enabled: Boolean,
        stakeEuros: Double,
        schedule: LottoDrawSchedule,
        weekLabel: String,
        durationWeeks: Int,
        successMessage: String,
        onSuccessComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isLottoMutating.value = true
            try {
                val result = lottoTicketRepository.saveTicket(
                    title = title,
                    gameType = gameType,
                    rows = rows,
                    losnummer = losnummer,
                    superzahl = superzahl,
                    spiel77Enabled = spiel77Enabled,
                    super6Enabled = super6Enabled,
                    stakeEuros = stakeEuros,
                    drawSchedule = schedule,
                    weekLabel = weekLabel,
                    durationWeeks = durationWeeks
                )
                result.onSuccess {
                    _uiMessages.tryEmit(successMessage)
                    onSuccessComplete()
                }.onFailure { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Lottoschein konnte nicht gespeichert werden.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Lottoschein speichern fehlgeschlagen", t)
                _uiMessages.tryEmit("Lottoschein konnte nicht gespeichert werden.")
            } finally {
                _isLottoMutating.value = false
            }
        }
    }

    fun updateSavedLottoTicket(
        ticketId: String,
        title: String,
        gameType: LottoGameType,
        rows: List<LottoTicketRow>,
        losnummer: String,
        superzahl: Int?,
        spiel77Enabled: Boolean,
        super6Enabled: Boolean,
        stakeEuros: Double,
        schedule: LottoDrawSchedule,
        weekLabel: String,
        durationWeeks: Int,
        successMessage: String,
        onSuccessComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isLottoMutating.value = true
            try {
                val result = lottoTicketRepository.updateTicket(
                    ticketId = ticketId,
                    title = title,
                    gameType = gameType,
                    rows = rows,
                    losnummer = losnummer,
                    superzahl = superzahl,
                    spiel77Enabled = spiel77Enabled,
                    super6Enabled = super6Enabled,
                    stakeEuros = stakeEuros,
                    drawSchedule = schedule,
                    weekLabel = weekLabel,
                    durationWeeks = durationWeeks
                )
                result.onSuccess {
                    _uiMessages.tryEmit(successMessage)
                    onSuccessComplete()
                }.onFailure { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Lottoschein konnte nicht aktualisiert werden.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Lottoschein aktualisieren fehlgeschlagen", t)
                _uiMessages.tryEmit("Lottoschein konnte nicht aktualisiert werden.")
            } finally {
                _isLottoMutating.value = false
            }
        }
    }

    fun saveLottoTicketDrawEvaluation(
        ticketId: String,
        gameType: LottoGameType,
        draw: LottoDrawResult,
        bestKlasse: Int?,
        successMessage: String,
        onSuccessComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isLottoMutating.value = true
            try {
                val result = lottoTicketRepository.saveDrawEvaluation(
                    ticketId = ticketId,
                    gameType = gameType,
                    draw = draw,
                    bestKlasse = bestKlasse
                )
                result.onSuccess {
                    _uiMessages.tryEmit(successMessage)
                    onSuccessComplete()
                }.onFailure { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Auswertung konnte nicht gespeichert werden.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Auswertung speichern fehlgeschlagen", t)
                _uiMessages.tryEmit("Auswertung konnte nicht gespeichert werden.")
            } finally {
                _isLottoMutating.value = false
            }
        }
    }

    fun saveManualTicketWin(
        ticketId: String,
        ticketTitle: String,
        category: LottoWinCategory,
        drawDateIso: String,
        amountEuros: Double,
        gewinnklasse: Int?,
        note: String,
        replaceAutoForDraw: Boolean,
        successMessage: String,
        onSuccessComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isLottoMutating.value = true
            try {
                val result = lottoTicketRepository.saveManualWinEntry(
                    ticketId = ticketId,
                    ticketTitle = ticketTitle,
                    category = category,
                    drawDateIso = drawDateIso,
                    amountEuros = amountEuros,
                    gewinnklasse = gewinnklasse,
                    note = note,
                    replaceAutoForDraw = replaceAutoForDraw
                )
                result.onSuccess {
                    val targetYear = LottoDateUtils.extractYear(drawDateIso)
                    localPreferences.setSelectedLottoYear(targetYear)
                    _uiMessages.tryEmit(successMessage)
                    onSuccessComplete()
                }.onFailure { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Gewinn konnte nicht gespeichert werden.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Manueller Gewinn speichern fehlgeschlagen", t)
                _uiMessages.tryEmit("Gewinn konnte nicht gespeichert werden.")
            } finally {
                _isLottoMutating.value = false
            }
        }
    }

    fun deleteWinEntry(entryId: String, successMessage: String) {
        viewModelScope.launch {
            try {
                val result = lottoTicketRepository.deleteWinEntry(entryId)
                result.onSuccess {
                    _uiMessages.tryEmit(successMessage)
                }.onFailure { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Gewinneintrag konnte nicht gelöscht werden.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Gewinneintrag löschen fehlgeschlagen", t)
                _uiMessages.tryEmit("Gewinneintrag konnte nicht gelöscht werden.")
            }
        }
    }

    fun deleteSavedLottoTicket(ticketId: String, successMessage: String) {
        viewModelScope.launch {
            _isLottoMutating.value = true
            try {
                val result = lottoTicketRepository.deleteTicket(ticketId)
                result.onSuccess {
                    _uiMessages.tryEmit(successMessage)
                }.onFailure { err ->
                    _uiMessages.tryEmit(err.localizedMessage ?: "Lottoschein konnte nicht gelöscht werden.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Lottoschein löschen fehlgeschlagen", t)
                _uiMessages.tryEmit("Lottoschein konnte nicht gelöscht werden.")
            } finally {
                _isLottoMutating.value = false
            }
        }
    }

    companion object {
        private const val TAG = "SeitenWeltVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        private fun safeFormatTemplate(template: String, vararg args: Any?): String {
            return try {
                String.format(Locale.GERMANY, template, *args)
            } catch (_: Throwable) {
                template
            }
        }

        fun normalizeInputToUrl(rawInput: String): String {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) return ""
            if (trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("http://", ignoreCase = true)
            ) {
                return trimmed
            }
            val looksLikeDomain = !trimmed.contains(" ") && trimmed.contains(".")
            return if (looksLikeDomain) {
                "https://$trimmed"
            } else {
                "https://duckduckgo.com/?q=${Uri.encode(trimmed)}"
            }
        }

        fun extractHost(url: String): String {
            return try {
                Uri.parse(url).host?.removePrefix("www.") ?: url
            } catch (_: Exception) {
                url
            }
        }

        fun todayUtcMidnightMillis(): Long {
            val local = Calendar.getInstance()
            return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
            }.timeInMillis
        }

        private fun utcDateToLocalStartMillis(dateUtcMillis: Long): Long {
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = dateUtcMillis
            }
            return Calendar.getInstance().apply {
                clear()
                set(utcCal.get(Calendar.YEAR), utcCal.get(Calendar.MONTH), utcCal.get(Calendar.DAY_OF_MONTH))
            }.timeInMillis
        }

        private fun computeFetchWindowForUtcDate(dateUtcMillis: Long): Pair<Long, Long> {
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = dateUtcMillis
            }
            val start = Calendar.getInstance().apply {
                clear()
                set(utcCal.get(Calendar.YEAR), utcCal.get(Calendar.MONTH), 1)
                add(Calendar.DAY_OF_MONTH, -14)
            }.timeInMillis
            val end = Calendar.getInstance().apply {
                clear()
                set(utcCal.get(Calendar.YEAR), utcCal.get(Calendar.MONTH), 1)
                add(Calendar.MONTH, 2)
                add(Calendar.DAY_OF_MONTH, 14)
            }.timeInMillis
            return start to end
        }
    }
}
