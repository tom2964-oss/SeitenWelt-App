package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.LottoTicketDao
import com.example.data.local.LottoWinEntryDao
import com.example.data.local.LottoWinEntryEntity
import com.example.data.local.SavedLottoTicketEntity
import com.example.data.local.SeitenWeltDatabase
import com.example.data.model.LottoDateUtils
import com.example.data.model.LottoDrawResult
import com.example.data.model.LottoDrawSchedule
import com.example.data.model.LottoEvaluator
import com.example.data.model.LottoGameType
import com.example.data.model.LottoTicketRow
import com.example.data.model.LottoWinCategory
import com.example.data.model.LottoWinEntry
import com.example.data.model.SavedLottoRow
import com.example.data.model.SavedLottoTicket
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class LottoTicketRepository(
    private val ticketDao: LottoTicketDao,
    private val winEntryDao: LottoWinEntryDao
) {
    constructor(context: Context) : this(
        ticketDao = SeitenWeltDatabase.getInstance(context).lottoTicketDao(),
        winEntryDao = SeitenWeltDatabase.getInstance(context).lottoWinEntryDao()
    )

    fun observeTickets(): Flow<List<SavedLottoTicket>> {
        return ticketDao.observeTickets()
            .map { list -> list.map { it.toDomain() } }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Lottoschein-Stream fehlgeschlagen", error)
                emit(emptyList())
            }
    }

    fun observeAllWinEntries(): Flow<List<LottoWinEntry>> {
        return winEntryDao.observeAllEntries()
            .map { list -> list.map { it.toDomain() } }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Gewinn-Stream fehlgeschlagen", error)
                emit(emptyList())
            }
    }

    suspend fun getAllTicketsOnce(): List<SavedLottoTicket> =
        try {
            ticketDao.getAllOnce().map { it.toDomain() }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Lottoscheine konnten nicht einmalig gelesen werden", t)
            emptyList()
        }

    suspend fun getAllWinEntriesOnce(): List<LottoWinEntry> =
        try {
            winEntryDao.getAllOnce().map { it.toDomain() }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Gewinneinträge konnten nicht einmalig gelesen werden", t)
            emptyList()
        }

    suspend fun saveTicket(
        title: String,
        gameType: LottoGameType,
        rows: List<LottoTicketRow>,
        losnummer: String,
        superzahl: Int?,
        spiel77Enabled: Boolean,
        super6Enabled: Boolean,
        stakeEuros: Double,
        drawSchedule: LottoDrawSchedule,
        weekLabel: String,
        durationWeeks: Int
    ): Result<Unit> {
        return try {
            val entity = buildEntity(
                id = UUID.randomUUID().toString(),
                existing = null,
                title = title,
                gameType = gameType,
                rows = rows,
                losnummer = losnummer,
                superzahl = superzahl,
                spiel77Enabled = spiel77Enabled,
                super6Enabled = super6Enabled,
                stakeEuros = stakeEuros,
                drawSchedule = drawSchedule,
                weekLabel = weekLabel,
                durationWeeks = durationWeeks
            )
            ticketDao.upsert(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateTicket(
        ticketId: String,
        title: String,
        gameType: LottoGameType,
        rows: List<LottoTicketRow>,
        losnummer: String,
        superzahl: Int?,
        spiel77Enabled: Boolean,
        super6Enabled: Boolean,
        stakeEuros: Double,
        drawSchedule: LottoDrawSchedule,
        weekLabel: String,
        durationWeeks: Int
    ): Result<Unit> {
        return try {
            require(ticketId.isNotBlank()) { "Schein-ID darf nicht leer sein." }
            val existing = ticketDao.getById(ticketId)
            val entity = buildEntity(
                id = ticketId,
                existing = existing,
                title = title,
                gameType = gameType,
                rows = rows,
                losnummer = losnummer,
                superzahl = superzahl,
                spiel77Enabled = spiel77Enabled,
                super6Enabled = super6Enabled,
                stakeEuros = stakeEuros,
                drawSchedule = drawSchedule,
                weekLabel = weekLabel,
                durationWeeks = durationWeeks
            )
            ticketDao.upsert(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveDrawEvaluation(
        ticketId: String,
        gameType: LottoGameType,
        draw: LottoDrawResult,
        bestKlasse: Int?
    ): Result<Unit> {
        return try {
            require(ticketId.isNotBlank()) { "Schein-ID darf nicht leer sein." }
            val existing = ticketDao.getById(ticketId)
                ?: throw IllegalStateException("Lottoschein nicht gefunden.")

            val cleanMain = LottoEvaluator.normalizeRow(draw.winningNumbers, gameType)
            val cleanEuro = if (gameType == LottoGameType.EUROJACKPOT) {
                LottoEvaluator.normalizeEurozahlen(draw.winningEurozahlen)
            } else {
                emptyList()
            }
            val cleanSz = if (gameType == LottoGameType.LOTTO_6AUS49) {
                draw.superzahl?.takeIf { it in 0..9 }
            } else {
                null
            }
            val cleanS77 = if (gameType == LottoGameType.LOTTO_6AUS49) {
                draw.spiel77Number.filter { it.isDigit() }.takeLast(LottoEvaluator.LOSNUMMER_MAX_LENGTH)
            } else {
                ""
            }
            val cleanS6 = if (gameType == LottoGameType.LOTTO_6AUS49) {
                draw.super6Number.filter { it.isDigit() }.takeLast(LottoEvaluator.SUPER6_DIGITS)
            } else {
                ""
            }
            val cleanDrawDateIso = LottoDateUtils.parseGermanOrIsoToIso(
                draw.drawDateIso.ifBlank { draw.drawDateDisplay }
            ).ifBlank { LottoDateUtils.todayIso() }
            val cleanBest = bestKlasse?.takeIf { it in 1..12 }

            val updatedDomain = existing.toDomain().copy(
                lastDrawNumbers = cleanMain,
                lastDrawSuperzahl = cleanSz,
                lastDrawEurozahlen = cleanEuro,
                lastDrawSpiel77 = cleanS77,
                lastDrawSuper6 = cleanS6,
                lastDrawDate = cleanDrawDateIso,
                lastBestKlasse = cleanBest,
                updatedAtMillis = System.currentTimeMillis()
            )
            ticketDao.upsert(SavedLottoTicketEntity.fromDomain(updatedDomain))

            recordEvaluationWinsForTicket(
                ticket = updatedDomain,
                draw = draw.copy(
                    winningNumbers = cleanMain,
                    superzahl = cleanSz,
                    winningEurozahlen = cleanEuro,
                    spiel77Number = cleanS77,
                    super6Number = cleanS6,
                    drawDateIso = cleanDrawDateIso
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Erzeugt oder aktualisiert automatische Jahres-Gewinneinträge für eine Ziehung dieses Scheins,
     * eindeutig dedupliziert nach (ticketId, category, drawDateIso), sodass keine Ziehung doppelt gezählt wird.
     */
    suspend fun recordEvaluationWinsForTicket(
        ticket: SavedLottoTicket,
        draw: LottoDrawResult
    ): Double {
        return try {
            val gameType = ticket.resolvedGameType()
            val drawDateIso = LottoDateUtils.parseGermanOrIsoToIso(
                draw.drawDateIso.ifBlank { draw.drawDateDisplay }
            ).ifBlank { LottoDateUtils.todayIso() }
            val drawYear = LottoDateUtils.extractYear(drawDateIso)

            val summary = LottoEvaluator.evaluate(
                rows = ticket.toTicketRows(),
                losnummer = ticket.losnummer,
                draw = draw,
                gameType = gameType,
                explicitTicketSuperzahl = ticket.effectiveSuperzahl(),
                spiel77Enabled = ticket.spiel77Enabled,
                super6Enabled = ticket.super6Enabled
            )

            // Falls für genau dieses Ticket + Ziehungsdatum ein manueller Eintrag existiert, diesen nicht überschreiben
            val existingEntries = winEntryDao.getAllOnce()
            val hasManualOverride = existingEntries.any {
                it.ticketId == ticket.id && it.drawDateIso == drawDateIso && it.isManual
            }
            if (hasManualOverride) {
                return summary.totalEstimatedWinEuros
            }

            winEntryDao.deleteAutoEntriesForTicketDraw(ticket.id, drawDateIso)

            val now = System.currentTimeMillis()
            val toInsert = mutableListOf<LottoWinEntryEntity>()

            if (summary.mainWinEuros > 0.0) {
                val mainCat = if (gameType == LottoGameType.EUROJACKPOT) {
                    LottoWinCategory.EUROJACKPOT
                } else {
                    LottoWinCategory.LOTTO_6AUS49
                }
                toInsert += LottoWinEntryEntity(
                    id = "auto_${ticket.id}_${mainCat.name}_$drawDateIso",
                    ticketId = ticket.id,
                    ticketTitle = ticket.title,
                    year = drawYear,
                    drawDateIso = drawDateIso,
                    category = mainCat.name,
                    amountEuros = summary.mainWinEuros,
                    gewinnklasse = summary.bestRowEvaluation?.gewinnklasse,
                    isManual = false,
                    note = "Automatischer Abgleich (${LottoDateUtils.isoToGermanDisplay(drawDateIso)})",
                    updatedAtMillis = now
                )
            }

            val s77Eval = summary.spiel77Evaluation
            val s77Win = s77Eval?.prizeInfo?.estimatedEuros ?: 0.0
            if (s77Win > 0.0) {
                toInsert += LottoWinEntryEntity(
                    id = "auto_${ticket.id}_${LottoWinCategory.SPIEL_77.name}_$drawDateIso",
                    ticketId = ticket.id,
                    ticketTitle = ticket.title,
                    year = drawYear,
                    drawDateIso = drawDateIso,
                    category = LottoWinCategory.SPIEL_77.name,
                    amountEuros = s77Win,
                    gewinnklasse = s77Eval?.gewinnklasse,
                    isManual = false,
                    note = "Spiel 77 (${s77Eval?.matchedRightDigits ?: 0} Endziffern)",
                    updatedAtMillis = now
                )
            }

            val s6Eval = summary.super6Evaluation
            val s6Win = s6Eval?.prizeInfo?.estimatedEuros ?: 0.0
            if (s6Win > 0.0) {
                toInsert += LottoWinEntryEntity(
                    id = "auto_${ticket.id}_${LottoWinCategory.SUPER_6.name}_$drawDateIso",
                    ticketId = ticket.id,
                    ticketTitle = ticket.title,
                    year = drawYear,
                    drawDateIso = drawDateIso,
                    category = LottoWinCategory.SUPER_6.name,
                    amountEuros = s6Win,
                    gewinnklasse = s6Eval?.gewinnklasse,
                    isManual = false,
                    note = "SUPER 6 (${s6Eval?.matchedRightDigits ?: 0} Endziffern)",
                    updatedAtMillis = now
                )
            }

            if (toInsert.isNotEmpty()) {
                winEntryDao.upsertAll(toInsert)
            }
            summary.totalEstimatedWinEuros
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Automatische Gewinnbuchung fehlgeschlagen", t)
            0.0
        }
    }

    suspend fun saveManualWinEntry(
        ticketId: String,
        ticketTitle: String,
        category: LottoWinCategory,
        drawDateIso: String,
        amountEuros: Double,
        gewinnklasse: Int?,
        note: String,
        replaceAutoForDraw: Boolean = true,
        existingEntryId: String? = null
    ): Result<Unit> {
        return try {
            require(ticketId.isNotBlank()) { "Schein-ID darf nicht leer sein." }
            require(amountEuros >= 0.0) { "Der Gewinnbetrag darf nicht negativ sein." }
            val cleanDateIso = LottoDateUtils.parseGermanOrIsoToIso(drawDateIso)
                .ifBlank { LottoDateUtils.todayIso() }
            val year = LottoDateUtils.extractYear(cleanDateIso)
            if (replaceAutoForDraw) {
                winEntryDao.deleteAutoEntriesForTicketDraw(ticketId, cleanDateIso)
            }
            val entryId = existingEntryId?.takeIf { it.isNotBlank() }
                ?: "manual_${ticketId}_${category.name}_$cleanDateIso"
            val entity = LottoWinEntryEntity(
                id = entryId,
                ticketId = ticketId,
                ticketTitle = ticketTitle.trim().take(80),
                year = year,
                drawDateIso = cleanDateIso,
                category = category.name,
                amountEuros = amountEuros,
                gewinnklasse = gewinnklasse?.takeIf { it in 1..12 },
                isManual = true,
                note = note.trim().take(160).ifEmpty { "Manuell eingetragen" },
                updatedAtMillis = System.currentTimeMillis()
            )
            winEntryDao.upsert(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteWinEntry(entryId: String): Result<Unit> {
        return try {
            require(entryId.isNotBlank()) { "Eintrags-ID darf nicht leer sein." }
            winEntryDao.deleteById(entryId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTicket(ticketId: String): Result<Unit> {
        return try {
            require(ticketId.isNotBlank()) { "Schein-ID darf nicht leer sein." }
            ticketDao.deleteById(ticketId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importWithoutDuplicates(
        incomingTickets: List<SavedLottoTicket>,
        incomingWinEntries: List<LottoWinEntry>
    ): Pair<Int, Int> {
        val existingTickets = ticketDao.getAllOnce()
        val existingTicketIds = existingTickets.map { it.id }.toMutableSet()
        val existingSignatures = existingTickets.map { ticketSignature(it.toDomain()) }.toMutableSet()

        val ticketsToInsert = mutableListOf<SavedLottoTicketEntity>()
        val idRemap = mutableMapOf<String, String>()

        for (raw in incomingTickets) {
            val gameType = raw.resolvedGameType()
            val cleanedRows = raw.rows.take(LottoEvaluator.MAX_ROWS).mapNotNull { row ->
                val main = LottoEvaluator.normalizeRow(row.numbers, gameType)
                val euro = if (gameType == LottoGameType.EUROJACKPOT) {
                    LottoEvaluator.normalizeEurozahlen(row.eurozahlen)
                } else {
                    emptyList()
                }
                if (main.size == gameType.mainCount && (gameType.euroCount == 0 || euro.size == gameType.euroCount)) {
                    SavedLottoRow(numbers = main, eurozahlen = euro)
                } else {
                    null
                }
            }
            if (cleanedRows.isEmpty()) continue

            val candidateId = raw.id.trim().ifEmpty { UUID.randomUUID().toString() }
            val normalizedDomain = raw.copy(
                id = candidateId,
                rows = cleanedRows
            )
            val sig = ticketSignature(normalizedDomain)
            val matchingExisting = existingTickets.firstOrNull {
                it.id == candidateId || ticketSignature(it.toDomain()) == sig
            }
            if (matchingExisting != null) {
                idRemap[candidateId] = matchingExisting.id
                continue
            }
            if (candidateId in existingTicketIds || sig in existingSignatures) continue

            existingTicketIds += candidateId
            existingSignatures += sig
            val now = System.currentTimeMillis()
            ticketsToInsert += SavedLottoTicketEntity.fromDomain(
                normalizedDomain.copy(
                    createdAtMillis = raw.createdAtMillis.takeIf { it > 0L } ?: now,
                    updatedAtMillis = raw.updatedAtMillis.takeIf { it > 0L } ?: now
                )
            )
        }
        if (ticketsToInsert.isNotEmpty()) {
            ticketDao.upsertAll(ticketsToInsert)
        }

        val existingEntries = winEntryDao.getAllOnce()
        val existingEntryIds = existingEntries.map { it.id }.toMutableSet()
        val existingEntryKeys = existingEntries.map { winEntryKey(it.toDomain()) }.toMutableSet()
        val entriesToInsert = mutableListOf<LottoWinEntryEntity>()

        for (raw in incomingWinEntries) {
            val mappedTicketId = idRemap[raw.ticketId] ?: raw.ticketId
            val cleanDateIso = LottoDateUtils.parseGermanOrIsoToIso(raw.drawDateIso)
                .ifBlank { String.format(Locale.US, "%04d-01-01", raw.year.coerceIn(2020, 2100)) }
            val cleanYear = raw.year.takeIf { it in 2020..2100 }
                ?: LottoDateUtils.extractYear(cleanDateIso)
            val candidateId = raw.id.trim().ifEmpty {
                "${if (raw.isManual) "manual" else "auto"}_${mappedTicketId}_${raw.category.name}_$cleanDateIso"
            }
            val cleaned = raw.copy(
                id = candidateId,
                ticketId = mappedTicketId,
                year = cleanYear,
                drawDateIso = cleanDateIso
            )
            val key = winEntryKey(cleaned)
            if (candidateId in existingEntryIds || key in existingEntryKeys) continue

            existingEntryIds += candidateId
            existingEntryKeys += key
            entriesToInsert += LottoWinEntryEntity.fromDomain(cleaned)
        }
        if (entriesToInsert.isNotEmpty()) {
            winEntryDao.upsertAll(entriesToInsert)
        }

        return ticketsToInsert.size to entriesToInsert.size
    }

    private companion object {
        const val TAG = "LottoTicketRepo"
    }

    private fun ticketSignature(ticket: SavedLottoTicket): String {
        val rowsSig = ticket.rows.joinToString(";") {
            "${it.numbers.joinToString(",")}|${it.eurozahlen.joinToString(",")}"
        }
        return "${ticket.gameType}|${ticket.title.trim().lowercase()}|$rowsSig|${ticket.losnummer}|${ticket.weekLabel}"
    }

    private fun winEntryKey(entry: LottoWinEntry): String {
        return "${entry.ticketId}|${entry.year}|${entry.drawDateIso}|${entry.category.name}|${entry.isManual}"
    }

    private fun buildEntity(
        id: String,
        existing: SavedLottoTicketEntity?,
        title: String,
        gameType: LottoGameType,
        rows: List<LottoTicketRow>,
        losnummer: String,
        superzahl: Int?,
        spiel77Enabled: Boolean,
        super6Enabled: Boolean,
        stakeEuros: Double,
        drawSchedule: LottoDrawSchedule,
        weekLabel: String,
        durationWeeks: Int
    ): SavedLottoTicketEntity {
        val cleanTitle = title.trim().take(80).ifEmpty {
            if (gameType == LottoGameType.EUROJACKPOT) "Eurojackpot-Schein" else "LOTTO 6aus49-Schein"
        }
        val cleanWeek = weekLabel.trim().take(60).ifEmpty { LottoEvaluator.currentWeekDefaultLabel() }
        val cleanLos = if (gameType == LottoGameType.LOTTO_6AUS49) {
            losnummer.filter { it.isDigit() }.take(LottoEvaluator.LOSNUMMER_MAX_LENGTH)
        } else {
            ""
        }
        val cleanSuperzahl = if (gameType == LottoGameType.LOTTO_6AUS49) {
            superzahl?.takeIf { it in 0..9 }
                ?: LottoEvaluator.extractSuperzahlFromLosnummer(cleanLos)
        } else {
            null
        }
        val cleanRows = buildValidatedRows(gameType, rows)
        require(cleanRows.isNotEmpty()) { "Mindestens eine vollständige Tipp-Reihe ist erforderlich." }

        val safeDuration = durationWeeks.coerceIn(1, 52)
        val safeSchedule = if (drawSchedule.gameType == gameType) {
            drawSchedule
        } else {
            LottoDrawSchedule.defaultFor(gameType)
        }
        val safeStake = stakeEuros.coerceIn(0.0, 5000.0)
        val now = System.currentTimeMillis()
        val existingDomain = existing?.toDomain()
        val domain = SavedLottoTicket(
            id = id,
            title = cleanTitle,
            gameType = gameType.name,
            rows = cleanRows,
            losnummer = cleanLos,
            superzahl = cleanSuperzahl,
            spiel77Enabled = gameType == LottoGameType.LOTTO_6AUS49 && spiel77Enabled,
            super6Enabled = gameType == LottoGameType.LOTTO_6AUS49 && super6Enabled,
            stakeEuros = safeStake,
            drawSchedule = safeSchedule.name,
            weekLabel = cleanWeek,
            durationWeeks = safeDuration,
            lastDrawNumbers = existingDomain?.lastDrawNumbers.orEmpty(),
            lastDrawSuperzahl = existingDomain?.lastDrawSuperzahl,
            lastDrawEurozahlen = existingDomain?.lastDrawEurozahlen.orEmpty(),
            lastDrawSpiel77 = existingDomain?.lastDrawSpiel77.orEmpty(),
            lastDrawSuper6 = existingDomain?.lastDrawSuper6.orEmpty(),
            lastDrawDate = existingDomain?.lastDrawDate.orEmpty(),
            lastBestKlasse = existingDomain?.lastBestKlasse,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
        return SavedLottoTicketEntity.fromDomain(domain)
    }

    private fun buildValidatedRows(
        gameType: LottoGameType,
        rows: List<LottoTicketRow>
    ): List<SavedLottoRow> {
        return rows.take(LottoEvaluator.MAX_ROWS).mapNotNull { row ->
            val main = LottoEvaluator.normalizeRow(row.numbers, gameType)
            val euro = if (gameType == LottoGameType.EUROJACKPOT) {
                LottoEvaluator.normalizeEurozahlen(row.eurozahlen)
            } else {
                emptyList()
            }
            val validMain = main.size == gameType.mainCount
            val validEuro = gameType.euroCount == 0 || euro.size == gameType.euroCount
            if (validMain && validEuro) {
                SavedLottoRow(numbers = main, eurozahlen = euro)
            } else {
                null
            }
        }
    }
}
