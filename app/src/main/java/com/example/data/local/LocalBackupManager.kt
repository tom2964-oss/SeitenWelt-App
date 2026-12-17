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
import org.json.JSONArray
import org.json.JSONObject

data class BackupNotizEintrag(
    val id: Long = 0L,
    val titel: String = "",
    val inhalt: String = "",
    val datum: String = ""
)

data class BackupNotebookItem(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val date: String = ""
)

data class SeitenWeltBackupPayload(
    val version: Int = 1,
    val exportedAtDate: String = LottoDateUtils.todayIso(),
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val bookmarks: List<Bookmark> = emptyList(),
    val lottoTickets: List<SavedLottoTicket> = emptyList(),
    val annualWinEntries: List<LottoWinEntry> = emptyList(),
    val notes: List<BackupNotizEintrag> = emptyList(),
    val notebookNotes: List<BackupNotebookItem> = emptyList()
)

data class BackupExportSummary(
    val bookmarkCount: Int,
    val ticketCount: Int,
    val winEntryCount: Int,
    val noteCount: Int = 0
)

data class BackupImportSummary(
    val importedBookmarks: Int,
    val importedTickets: Int,
    val importedWinEntries: Int,
    val importedNotes: Int = 0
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
            val blogNotes = loadStoredBlogNotes(context)
            val notebookItems = loadStoredNotebookItems(context)

            val payload = SeitenWeltBackupPayload(
                version = 1,
                exportedAtDate = LottoDateUtils.todayIso(),
                exportedAtMillis = System.currentTimeMillis(),
                bookmarks = bookmarks,
                lottoTickets = tickets,
                annualWinEntries = winEntries,
                notes = blogNotes,
                notebookNotes = notebookItems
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
                    winEntryCount = winEntries.size,
                    noteCount = blogNotes.size + notebookItems.size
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
            val importedBlogNotes = importBlogNotesWithoutDuplicates(context, payload.notes)
            val importedNotebookItems = importNotebookItemsWithoutDuplicates(context, payload.notebookNotes)

            Result.success(
                BackupImportSummary(
                    importedBookmarks = importedBookmarks,
                    importedTickets = importedTickets,
                    importedWinEntries = importedEntries,
                    importedNotes = importedBlogNotes + importedNotebookItems
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(if (t is Exception) t else Exception(t))
        }
    }

    companion object {
        private const val PREFS_NOTIZEN_BLOG = "notizen_blog_prefs"
        private const val KEY_NOTIZEN_LISTE = "notizen_liste"
        private const val PREFS_NOTEBOOK = "seitenwelt_notebook"
        private const val KEY_NOTEBOOK_JSON = "notes_json"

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

        fun countAllStoredNotes(context: Context): Int {
            return loadStoredBlogNotes(context).size + loadStoredNotebookItems(context).size
        }

        fun loadStoredBlogNotes(context: Context): List<BackupNotizEintrag> {
            val prefs = context.getSharedPreferences(PREFS_NOTIZEN_BLOG, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_NOTIZEN_LISTE, null) ?: return emptyList()
            return try {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        add(
                            BackupNotizEintrag(
                                id = obj.optLong("id", 0L),
                                titel = obj.optString("titel", ""),
                                inhalt = obj.optString("inhalt", ""),
                                datum = obj.optString("datum", "")
                            )
                        )
                    }
                }
            } catch (_: Throwable) {
                emptyList()
            }
        }

        fun saveStoredBlogNotes(context: Context, notes: List<BackupNotizEintrag>) {
            val array = JSONArray()
            notes.forEach { note ->
                array.put(
                    JSONObject().apply {
                        put("id", note.id)
                        put("titel", note.titel)
                        put("inhalt", note.inhalt)
                        put("datum", note.datum)
                    }
                )
            }
            context.getSharedPreferences(PREFS_NOTIZEN_BLOG, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_NOTIZEN_LISTE, array.toString())
                .apply()
        }

        fun importBlogNotesWithoutDuplicates(
            context: Context,
            incoming: List<BackupNotizEintrag>
        ): Int {
            if (incoming.isEmpty()) return 0
            val existing = loadStoredBlogNotes(context).toMutableList()
            val existingIds = existing.map { it.id }.toHashSet()
            val existingSignatures = existing
                .map { "${it.titel.trim().lowercase()}|${it.inhalt.trim()}" }
                .toHashSet()
            var addedCount = 0
            val toPrepend = mutableListOf<BackupNotizEintrag>()
            for (item in incoming) {
                val cleanTitle = item.titel.trim()
                val cleanContent = item.inhalt.trim()
                if (cleanTitle.isEmpty() && cleanContent.isEmpty()) continue
                val sig = "${cleanTitle.lowercase()}|$cleanContent"
                if ((item.id != 0L && item.id in existingIds) || sig in existingSignatures) {
                    continue
                }
                val finalId = if (item.id != 0L) item.id else (System.currentTimeMillis() + addedCount)
                existingIds.add(finalId)
                existingSignatures.add(sig)
                toPrepend.add(
                    BackupNotizEintrag(
                        id = finalId,
                        titel = item.titel,
                        inhalt = item.inhalt,
                        datum = item.datum
                    )
                )
                addedCount++
            }
            if (addedCount > 0) {
                saveStoredBlogNotes(context, toPrepend + existing)
            }
            return addedCount
        }

        fun loadStoredNotebookItems(context: Context): List<BackupNotebookItem> {
            val prefs = context.getSharedPreferences(PREFS_NOTEBOOK, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_NOTEBOOK_JSON, null) ?: return emptyList()
            return try {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        add(
                            BackupNotebookItem(
                                id = obj.optString("id", ""),
                                title = obj.optString("title", ""),
                                content = obj.optString("content", ""),
                                date = obj.optString("date", "")
                            )
                        )
                    }
                }
            } catch (_: Throwable) {
                emptyList()
            }
        }

        fun saveStoredNotebookItems(context: Context, items: List<BackupNotebookItem>) {
            val array = JSONArray()
            items.forEach { item ->
                array.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("content", item.content)
                        put("date", item.date)
                    }
                )
            }
            context.getSharedPreferences(PREFS_NOTEBOOK, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_NOTEBOOK_JSON, array.toString())
                .apply()
        }

        fun importNotebookItemsWithoutDuplicates(
            context: Context,
            incoming: List<BackupNotebookItem>
        ): Int {
            if (incoming.isEmpty()) return 0
            val existing = loadStoredNotebookItems(context).toMutableList()
            val existingIds = existing.map { it.id }.toHashSet()
            val existingSignatures = existing
                .map { "${it.title.trim().lowercase()}|${it.content.trim()}" }
                .toHashSet()
            var addedCount = 0
            val toPrepend = mutableListOf<BackupNotebookItem>()
            for (item in incoming) {
                val cleanTitle = item.title.trim()
                val cleanContent = item.content.trim()
                if (cleanTitle.isEmpty() && cleanContent.isEmpty()) continue
                val sig = "${cleanTitle.lowercase()}|$cleanContent"
                if ((item.id.isNotBlank() && item.id in existingIds) || sig in existingSignatures) {
                    continue
                }
                val finalId = item.id.ifBlank { java.util.UUID.randomUUID().toString() }
                existingIds.add(finalId)
                existingSignatures.add(sig)
                toPrepend.add(
                    BackupNotebookItem(
                        id = finalId,
                        title = item.title,
                        content = item.content,
                        date = item.date
                    )
                )
                addedCount++
            }
            if (addedCount > 0) {
                saveStoredNotebookItems(context, toPrepend + existing)
            }
            return addedCount
        }
    }
}
