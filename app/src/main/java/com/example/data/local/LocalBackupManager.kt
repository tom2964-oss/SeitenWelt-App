package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.model.Bookmark
import com.example.data.model.LottoDateUtils
import com.example.data.model.LottoWinEntry
import com.example.data.model.SavedLottoTicket
import com.example.data.repository.BookmarkRepository
import com.example.data.repository.LottoTicketRepository
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SeitenWeltBackupPayload(
    val version: Int = 1,
    val exportedAtDate: String = LottoDateUtils.todayIso(),
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val bookmarks: List<Bookmark> = emptyList(),
    val lottoTickets: List<SavedLottoTicket> = emptyList(),
    val annualWinEntries: List<LottoWinEntry> = emptyList()
)

data class BackupExportSummary(
    val bookmarkCount: Int,
    val ticketCount: Int,
    val winEntryCount: Int
)

data class BackupImportSummary(
    val importedBookmarks: Int,
    val importedTickets: Int,
    val importedWinEntries: Int
)

class LocalBackupManager(
    private val context: Context,
    private val bookmarkRepository: BookmarkRepository,
    private val lottoTicketRepository: LottoTicketRepository
) {
    private val adapter by lazy {
        LocalJson.moshi.adapter(SeitenWeltBackupPayload::class.java).indent("  ")
    }

    suspend fun exportToUri(uri: Uri): Result<BackupExportSummary> = withContext(Dispatchers.IO) {
        try {
            val bookmarks = bookmarkRepository.getAllBookmarksOnce()
            val tickets = lottoTicketRepository.getAllTicketsOnce()
            val winEntries = lottoTicketRepository.getAllWinEntriesOnce()

            val payload = SeitenWeltBackupPayload(
                version = 1,
                exportedAtDate = LottoDateUtils.todayIso(),
                exportedAtMillis = System.currentTimeMillis(),
                bookmarks = bookmarks,
                lottoTickets = tickets,
                annualWinEntries = winEntries
            )
            val json = adapter.toJson(payload)

            context.contentResolver.openOutputStream(uri)?.use { stream ->
                OutputStreamWriter(stream, Charsets.UTF_8).use { writer ->
                    writer.write(json)
                    writer.flush()
                }
            } ?: return@withContext Result.failure(IllegalStateException("Ausgabedatei konnte nicht geöffnet werden."))

            Result.success(
                BackupExportSummary(
                    bookmarkCount = bookmarks.size,
                    ticketCount = tickets.size,
                    winEntryCount = winEntries.size
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(if (t is Exception) t else Exception(t))
        }
    }

    suspend fun importFromUri(uri: Uri): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        try {
            val rawJson = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            } ?: return@withContext Result.failure(IllegalStateException("Backup-Datei konnte nicht gelesen werden."))

            val payload = parseBackupJson(rawJson)
                ?: return@withContext Result.failure(IllegalArgumentException("Ungültiges Backup-Dateiformat."))

            val importedBookmarks = bookmarkRepository.importWithoutDuplicates(payload.bookmarks)
            val (importedTickets, importedEntries) = lottoTicketRepository.importWithoutDuplicates(
                incomingTickets = payload.lottoTickets,
                incomingWinEntries = payload.annualWinEntries
            )

            Result.success(
                BackupImportSummary(
                    importedBookmarks = importedBookmarks,
                    importedTickets = importedTickets,
                    importedWinEntries = importedEntries
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(if (t is Exception) t else Exception(t))
        }
    }

    companion object {
        fun defaultBackupFileName(dateIso: String = LottoDateUtils.todayIso()): String =
            "SeitenWelt_Backup_$dateIso.json"

        fun encodeBackupJson(payload: SeitenWeltBackupPayload): String =
            try {
                LocalJson.moshi.adapter(SeitenWeltBackupPayload::class.java).toJson(payload)
            } catch (_: Throwable) {
                "{}"
            }

        fun parseBackupJson(rawJson: String): SeitenWeltBackupPayload? {
            if (rawJson.isBlank()) return null
            return try {
                LocalJson.moshi.adapter(SeitenWeltBackupPayload::class.java).fromJson(rawJson)
            } catch (_: Throwable) {
                null
            }
        }
    }
}
