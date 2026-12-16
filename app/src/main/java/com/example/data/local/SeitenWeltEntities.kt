package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.Bookmark
import com.example.data.model.LottoWinCategory
import com.example.data.model.LottoWinEntry
import com.example.data.model.SavedLottoRow
import com.example.data.model.SavedLottoTicket
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

internal object LocalJson {
    val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    private val rowListAdapter by lazy {
        try {
            val rowListType = Types.newParameterizedType(List::class.java, SavedLottoRow::class.java)
            moshi.adapter<List<SavedLottoRow>>(rowListType)
        } catch (_: Throwable) {
            null
        }
    }

    private val intListAdapter by lazy {
        try {
            val intListType = Types.newParameterizedType(List::class.java, Int::class.javaObjectType)
            moshi.adapter<List<Int>>(intListType)
        } catch (_: Throwable) {
            null
        }
    }

    fun encodeRows(rows: List<SavedLottoRow>): String =
        try {
            rowListAdapter?.toJson(rows) ?: "[]"
        } catch (_: Throwable) {
            "[]"
        }

    fun decodeRows(raw: String): List<SavedLottoRow> =
        try {
            if (raw.isBlank()) emptyList() else rowListAdapter?.fromJson(raw).orEmpty()
        } catch (_: Throwable) {
            emptyList()
        }

    fun encodeInts(values: List<Int>): String =
        try {
            intListAdapter?.toJson(values) ?: "[]"
        } catch (_: Throwable) {
            "[]"
        }

    fun decodeInts(raw: String): List<Int> =
        try {
            if (raw.isBlank()) emptyList() else intListAdapter?.fromJson(raw).orEmpty()
        } catch (_: Throwable) {
            emptyList()
        }
}

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val category: String,
    val note: String,
    val favorite: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): Bookmark = Bookmark(
        id = id,
        title = title,
        url = url,
        category = category,
        note = note,
        favorite = favorite,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(bookmark: Bookmark): BookmarkEntity = BookmarkEntity(
            id = bookmark.id,
            title = bookmark.title,
            url = bookmark.url,
            category = bookmark.category,
            note = bookmark.note,
            favorite = bookmark.favorite,
            createdAtMillis = bookmark.createdAtMillis,
            updatedAtMillis = bookmark.updatedAtMillis
        )
    }
}

@Entity(tableName = "lotto_tickets")
data class SavedLottoTicketEntity(
    @PrimaryKey val id: String,
    val title: String,
    val gameType: String,
    val rowsJson: String,
    val losnummer: String,
    val superzahl: Int?,
    val spiel77Enabled: Boolean,
    val super6Enabled: Boolean,
    val stakeEuros: Double,
    val drawSchedule: String,
    val weekLabel: String,
    val durationWeeks: Int,
    val lastDrawNumbersJson: String,
    val lastDrawSuperzahl: Int?,
    val lastDrawEurozahlenJson: String,
    val lastDrawSpiel77: String,
    val lastDrawSuper6: String,
    val lastDrawDate: String,
    val lastBestKlasse: Int?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): SavedLottoTicket = SavedLottoTicket(
        id = id,
        title = title,
        gameType = gameType,
        rows = LocalJson.decodeRows(rowsJson),
        losnummer = losnummer,
        superzahl = superzahl,
        spiel77Enabled = spiel77Enabled,
        super6Enabled = super6Enabled,
        stakeEuros = stakeEuros,
        drawSchedule = drawSchedule,
        weekLabel = weekLabel,
        durationWeeks = durationWeeks,
        lastDrawNumbers = LocalJson.decodeInts(lastDrawNumbersJson),
        lastDrawSuperzahl = lastDrawSuperzahl,
        lastDrawEurozahlen = LocalJson.decodeInts(lastDrawEurozahlenJson),
        lastDrawSpiel77 = lastDrawSpiel77,
        lastDrawSuper6 = lastDrawSuper6,
        lastDrawDate = lastDrawDate,
        lastBestKlasse = lastBestKlasse,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(ticket: SavedLottoTicket): SavedLottoTicketEntity = SavedLottoTicketEntity(
            id = ticket.id,
            title = ticket.title,
            gameType = ticket.gameType,
            rowsJson = LocalJson.encodeRows(ticket.rows),
            losnummer = ticket.losnummer,
            superzahl = ticket.superzahl,
            spiel77Enabled = ticket.spiel77Enabled,
            super6Enabled = ticket.super6Enabled,
            stakeEuros = ticket.stakeEuros,
            drawSchedule = ticket.drawSchedule,
            weekLabel = ticket.weekLabel,
            durationWeeks = ticket.durationWeeks,
            lastDrawNumbersJson = LocalJson.encodeInts(ticket.lastDrawNumbers),
            lastDrawSuperzahl = ticket.lastDrawSuperzahl,
            lastDrawEurozahlenJson = LocalJson.encodeInts(ticket.lastDrawEurozahlen),
            lastDrawSpiel77 = ticket.lastDrawSpiel77,
            lastDrawSuper6 = ticket.lastDrawSuper6,
            lastDrawDate = ticket.lastDrawDate,
            lastBestKlasse = ticket.lastBestKlasse,
            createdAtMillis = ticket.createdAtMillis,
            updatedAtMillis = ticket.updatedAtMillis
        )
    }
}

@Entity(tableName = "lotto_win_entries")
data class LottoWinEntryEntity(
    @PrimaryKey val id: String,
    val ticketId: String,
    val ticketTitle: String,
    val year: Int,
    val drawDateIso: String,
    val category: String,
    val amountEuros: Double,
    val gewinnklasse: Int?,
    val isManual: Boolean,
    val note: String,
    val updatedAtMillis: Long
) {
    fun toDomain(): LottoWinEntry = LottoWinEntry(
        id = id,
        ticketId = ticketId,
        ticketTitle = ticketTitle,
        year = year,
        drawDateIso = drawDateIso,
        category = LottoWinCategory.fromRaw(category),
        amountEuros = amountEuros,
        gewinnklasse = gewinnklasse,
        isManual = isManual,
        note = note,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(entry: LottoWinEntry): LottoWinEntryEntity = LottoWinEntryEntity(
            id = entry.id,
            ticketId = entry.ticketId,
            ticketTitle = entry.ticketTitle,
            year = entry.year,
            drawDateIso = entry.drawDateIso,
            category = entry.category.name,
            amountEuros = entry.amountEuros,
            gewinnklasse = entry.gewinnklasse,
            isManual = entry.isManual,
            note = entry.note,
            updatedAtMillis = entry.updatedAtMillis
        )
    }
}
