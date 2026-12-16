package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BookmarkEntity::class,
        SavedLottoTicketEntity::class,
        LottoWinEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SeitenWeltDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun lottoTicketDao(): LottoTicketDao
    abstract fun lottoWinEntryDao(): LottoWinEntryDao

    companion object {
        @Volatile
        private var INSTANCE: SeitenWeltDatabase? = null

        fun getInstance(context: Context): SeitenWeltDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SeitenWeltDatabase::class.java,
                    "seitenwelt_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
