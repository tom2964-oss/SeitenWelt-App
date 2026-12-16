package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY favorite DESC, createdAtMillis DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY favorite DESC, createdAtMillis DESC")
    suspend fun getAllOnce(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<BookmarkEntity>)

    @Query("UPDATE bookmarks SET favorite = :favorite, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateFavorite(id: String, favorite: Boolean, updatedAtMillis: Long)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface LottoTicketDao {
    @Query("SELECT * FROM lotto_tickets ORDER BY updatedAtMillis DESC, createdAtMillis DESC")
    fun observeTickets(): Flow<List<SavedLottoTicketEntity>>

    @Query("SELECT * FROM lotto_tickets ORDER BY updatedAtMillis DESC, createdAtMillis DESC")
    suspend fun getAllOnce(): List<SavedLottoTicketEntity>

    @Query("SELECT * FROM lotto_tickets WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedLottoTicketEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedLottoTicketEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SavedLottoTicketEntity>)

    @Query("DELETE FROM lotto_tickets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface LottoWinEntryDao {
    @Query("SELECT * FROM lotto_win_entries ORDER BY year DESC, drawDateIso DESC, updatedAtMillis DESC")
    fun observeAllEntries(): Flow<List<LottoWinEntryEntity>>

    @Query("SELECT * FROM lotto_win_entries ORDER BY year DESC, drawDateIso DESC, updatedAtMillis DESC")
    suspend fun getAllOnce(): List<LottoWinEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LottoWinEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<LottoWinEntryEntity>)

    @Query("DELETE FROM lotto_win_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM lotto_win_entries WHERE ticketId = :ticketId")
    suspend fun deleteByTicketId(ticketId: String)

    @Query("DELETE FROM lotto_win_entries WHERE ticketId = :ticketId AND drawDateIso = :drawDateIso AND isManual = 0")
    suspend fun deleteAutoEntriesForTicketDraw(ticketId: String, drawDateIso: String)
}
