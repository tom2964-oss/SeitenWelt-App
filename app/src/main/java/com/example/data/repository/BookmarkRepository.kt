package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.BookmarkDao
import com.example.data.local.BookmarkEntity
import com.example.data.local.SeitenWeltDatabase
import com.example.data.model.Bookmark
import com.example.data.model.BookmarkCategory
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class BookmarkRepository(
    private val bookmarkDao: BookmarkDao
) {
    constructor(context: Context) : this(
        SeitenWeltDatabase.getInstance(context).bookmarkDao()
    )

    fun observeBookmarks(): Flow<List<Bookmark>> {
        return bookmarkDao.observeBookmarks()
            .map { entities -> entities.map { it.toDomain() } }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Lesezeichen-Stream fehlgeschlagen", error)
                emit(emptyList())
            }
    }

    suspend fun getAllBookmarksOnce(): List<Bookmark> {
        return try {
            bookmarkDao.getAllOnce().map { it.toDomain() }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Lesezeichen konnten nicht einmalig gelesen werden", t)
            emptyList()
        }
    }

    suspend fun addBookmark(
        title: String,
        url: String,
        category: BookmarkCategory,
        note: String,
        favorite: Boolean
    ): Result<Unit> {
        return try {
            val cleanTitle = title.trim().take(120)
            val cleanUrl = sanitizeHttpUrl(url)
            val cleanNote = note.trim().take(300)
            require(cleanTitle.isNotEmpty()) { "Titel darf nicht leer sein." }
            require(
                cleanUrl.length in 4..500 &&
                    (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://"))
            ) {
                "Ungültige Webadresse."
            }
            val now = System.currentTimeMillis()
            val entity = BookmarkEntity(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                url = cleanUrl,
                category = category.label,
                note = cleanNote,
                favorite = favorite,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            bookmarkDao.upsert(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(if (t is Exception) t else Exception(t))
        }
    }

    suspend fun updateBookmark(
        bookmarkId: String,
        title: String,
        url: String,
        category: BookmarkCategory,
        note: String,
        favorite: Boolean
    ): Result<Unit> {
        return try {
            require(bookmarkId.isNotBlank()) { "Lesezeichen-ID darf nicht leer sein." }
            val cleanTitle = title.trim().take(120)
            val cleanUrl = sanitizeHttpUrl(url)
            val cleanNote = note.trim().take(300)
            require(cleanTitle.isNotEmpty()) { "Titel darf nicht leer sein." }
            require(
                cleanUrl.length in 4..500 &&
                    (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://"))
            ) {
                "Ungültige Webadresse."
            }
            val existing = bookmarkDao.getAllOnce().firstOrNull { it.id == bookmarkId }
            val now = System.currentTimeMillis()
            val entity = BookmarkEntity(
                id = bookmarkId,
                title = cleanTitle,
                url = cleanUrl,
                category = category.label,
                note = cleanNote,
                favorite = favorite,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
            bookmarkDao.upsert(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(if (t is Exception) t else Exception(t))
        }
    }

    suspend fun toggleFavorite(bookmarkId: String, favorite: Boolean): Result<Unit> {
        return try {
            require(bookmarkId.isNotBlank()) { "Lesezeichen-ID darf nicht leer sein." }
            bookmarkDao.updateFavorite(bookmarkId, favorite, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(if (t is Exception) t else Exception(t))
        }
    }

    suspend fun deleteBookmark(bookmarkId: String): Result<Unit> {
        return try {
            require(bookmarkId.isNotBlank()) { "Lesezeichen-ID darf nicht leer sein." }
            bookmarkDao.deleteById(bookmarkId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(if (t is Exception) t else Exception(t))
        }
    }

    suspend fun importWithoutDuplicates(incoming: List<Bookmark>): Int {
        if (incoming.isEmpty()) return 0
        return try {
            val existing = bookmarkDao.getAllOnce()
            val existingIds = existing.map { it.id }.toMutableSet()
            val existingUrls = existing.map { it.url.trim().lowercase() }.toMutableSet()
            val toInsert = mutableListOf<BookmarkEntity>()

            for (raw in incoming) {
                val cleanUrl = sanitizeHttpUrl(raw.url)
                val cleanTitle = raw.title.trim().take(120)
                if (cleanTitle.isEmpty() || cleanUrl.isEmpty()) continue
                val normalizedUrl = cleanUrl.lowercase()
                val candidateId = raw.id.trim().ifEmpty { UUID.randomUUID().toString() }
                if (candidateId in existingIds || normalizedUrl in existingUrls) continue

                existingIds += candidateId
                existingUrls += normalizedUrl
                val now = System.currentTimeMillis()
                toInsert += BookmarkEntity(
                    id = candidateId,
                    title = cleanTitle,
                    url = cleanUrl,
                    category = BookmarkCategory.fromRaw(raw.category).label,
                    note = raw.note.trim().take(300),
                    favorite = raw.favorite,
                    createdAtMillis = raw.createdAtMillis.takeIf { it > 0L } ?: now,
                    updatedAtMillis = raw.updatedAtMillis.takeIf { it > 0L } ?: now
                )
            }

            if (toInsert.isNotEmpty()) {
                bookmarkDao.upsertAll(toInsert)
            }
            toInsert.size
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Lesezeichen-Import fehlgeschlagen", t)
            0
        }
    }

    companion object {
        private const val TAG = "BookmarkRepo"

        fun sanitizeHttpUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return ""
            val withScheme = if (trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("http://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }
            return withScheme.take(500)
        }
    }
}
