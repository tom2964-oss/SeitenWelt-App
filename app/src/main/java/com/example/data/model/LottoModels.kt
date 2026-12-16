package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

enum class LottoGameType(
    val mainCount: Int,
    val mainMin: Int,
    val mainMax: Int,
    val euroCount: Int,
    val euroMin: Int,
    val euroMax: Int
) {
    LOTTO_6AUS49(
        mainCount = 6,
        mainMin = 1,
        mainMax = 49,
        euroCount = 0,
        euroMin = 0,
        euroMax = 0
    ),
    EUROJACKPOT(
        mainCount = 5,
        mainMin = 1,
        mainMax = 50,
        euroCount = 2,
        euroMin = 1,
        euroMax = 12
    );

    companion object {
        fun fromRaw(raw: String?): LottoGameType =
            entries.firstOrNull { it.name == raw } ?: LOTTO_6AUS49
    }
}

enum class LottoWinCategory(
    val displayName: String,
    val isSachsenAnhalt: Boolean
) {
    LOTTO_6AUS49("LOTTO 6aus49", true),
    SPIEL_77("Spiel 77", true),
    SUPER_6("SUPER 6", true),
    EUROJACKPOT("Eurojackpot", false);

    companion object {
        fun fromRaw(raw: String?): LottoWinCategory =
            entries.firstOrNull { it.name == raw } ?: LOTTO_6AUS49
    }
}

enum class LottoDrawSchedule(val label: String, val gameType: LottoGameType) {
    MI_ONLY("Mittwoch", LottoGameType.LOTTO_6AUS49),
    SA_ONLY("Samstag", LottoGameType.LOTTO_6AUS49),
    MI_SA("Mittwoch & Samstag", LottoGameType.LOTTO_6AUS49),
    DI_ONLY("Dienstag", LottoGameType.EUROJACKPOT),
    FR_ONLY("Freitag", LottoGameType.EUROJACKPOT),
    DI_FR("Dienstag & Freitag", LottoGameType.EUROJACKPOT);

    companion object {
        fun optionsFor(gameType: LottoGameType): List<LottoDrawSchedule> =
            entries.filter { it.gameType == gameType }

        fun defaultFor(gameType: LottoGameType): LottoDrawSchedule = when (gameType) {
            LottoGameType.LOTTO_6AUS49 -> MI_SA
            LottoGameType.EUROJACKPOT -> DI_FR
        }

        fun fromRaw(raw: String?, fallbackGame: LottoGameType): LottoDrawSchedule =
            entries.firstOrNull { it.name == raw } ?: defaultFor(fallbackGame)
    }
}

data class LottoPrizeInfo(
    val klasse: Int,
    val label: String,
    val estimatedEuros: Double
)

data class SavedLottoRow(
    val numbers: List<Int> = emptyList(),
    val eurozahlen: List<Int> = emptyList()
)

data class SavedLottoTicket(
    val id: String = "",
    val title: String = "",
    val gameType: String = LottoGameType.LOTTO_6AUS49.name,
    val rows: List<SavedLottoRow> = emptyList(),
    val losnummer: String = "",
    val superzahl: Int? = null,
    val spiel77Enabled: Boolean = false,
    val super6Enabled: Boolean = false,
    val stakeEuros: Double = 0.0,
    val drawSchedule: String = LottoDrawSchedule.MI_SA.name,
    val weekLabel: String = "",
    val durationWeeks: Int = 1,
    val lastDrawNumbers: List<Int> = emptyList(),
    val lastDrawSuperzahl: Int? = null,
    val lastDrawEurozahlen: List<Int> = emptyList(),
    val lastDrawSpiel77: String = "",
    val lastDrawSuper6: String = "",
    val lastDrawDate: String = "",
    val lastBestKlasse: Int? = null,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    fun resolvedGameType(): LottoGameType = LottoGameType.fromRaw(gameType)

    fun resolvedSchedule(): LottoDrawSchedule =
        LottoDrawSchedule.fromRaw(drawSchedule, resolvedGameType())

    fun effectiveSuperzahl(): Int? {
        if (resolvedGameType() != LottoGameType.LOTTO_6AUS49) return null
        return superzahl?.takeIf { it in 0..9 }
            ?: LottoEvaluator.extractSuperzahlFromLosnummer(losnummer)
    }

    fun resolvedStakeEuros(): Double {
        if (stakeEuros > 0.0) return stakeEuros
        val type = resolvedGameType()
        val base = when (type) {
            LottoGameType.LOTTO_6AUS49 -> rows.size * 1.20
            LottoGameType.EUROJACKPOT -> rows.size * 2.00
        }
        val addons = (if (spiel77Enabled) 2.50 else 0.0) + (if (super6Enabled) 1.25 else 0.0)
        return base + addons
    }

    fun toTicketRows(): List<LottoTicketRow> {
        val type = resolvedGameType()
        return rows.mapIndexed { idx, row ->
            LottoTicketRow(
                id = "${id}_$idx",
                numbers = LottoEvaluator.normalizeRow(row.numbers, type),
                eurozahlen = if (type == LottoGameType.EUROJACKPOT) {
                    LottoEvaluator.normalizeEurozahlen(row.eurozahlen)
                } else {
                    emptyList()
                }
            )
        }
    }

    fun toLastDrawResult(): LottoDrawResult {
        return LottoDrawResult(
            winningNumbers = lastDrawNumbers,
            superzahl = lastDrawSuperzahl,
            winningEurozahlen = lastDrawEurozahlen,
            spiel77Number = lastDrawSpiel77,
            super6Number = lastDrawSuper6,
            drawDateIso = lastDrawDate,
            drawDateDisplay = LottoDateUtils.isoToGermanDisplay(lastDrawDate)
        )
    }
}

data class LottoTicketRow(
    val id: String = UUID.randomUUID().toString(),
    val numbers: List<Int>,
    val eurozahlen: List<Int> = emptyList()
)

data class LottoDrawResult(
    val winningNumbers: List<Int> = emptyList(),
    val superzahl: Int? = null,
    val winningEurozahlen: List<Int> = emptyList(),
    val spiel77Number: String = "",
    val super6Number: String = "",
    val drawDateIso: String = "",
    val drawDateDisplay: String = ""
) {
    fun isCompleteFor(gameType: LottoGameType): Boolean {
        return when (gameType) {
            LottoGameType.LOTTO_6AUS49 ->
                winningNumbers.size == LottoGameType.LOTTO_6AUS49.mainCount
            LottoGameType.EUROJACKPOT ->
                winningNumbers.size == LottoGameType.EUROJACKPOT.mainCount &&
                    winningEurozahlen.size == LottoGameType.EUROJACKPOT.euroCount
        }
    }
}

data class LottoRowEvaluation(
    val row: LottoTicketRow,
    val rowIndex: Int,
    val matchedNumbers: Set<Int>,
    val matchCount: Int,
    val ticketSuperzahl: Int?,
    val superzahlMatched: Boolean,
    val matchedEurozahlen: Set<Int> = emptySet(),
    val eurozahlMatchCount: Int = 0,
    val gewinnklasse: Int?,
    val prizeInfo: LottoPrizeInfo? = null
)

data class AddonLotteryEvaluation(
    val category: LottoWinCategory,
    val ticketNumber: String,
    val drawnNumber: String,
    val matchedRightDigits: Int,
    val gewinnklasse: Int?,
    val prizeInfo: LottoPrizeInfo? = null
)

data class LottoEvaluationSummary(
    val gameType: LottoGameType = LottoGameType.LOTTO_6AUS49,
    val evaluations: List<LottoRowEvaluation>,
    val isDrawComplete: Boolean,
    val winningRowsCount: Int,
    val bestRowEvaluation: LottoRowEvaluation?,
    val ticketSuperzahl: Int?,
    val superzahlMatched: Boolean,
    val spiel77Evaluation: AddonLotteryEvaluation? = null,
    val super6Evaluation: AddonLotteryEvaluation? = null,
    val mainWinEuros: Double = 0.0,
    val totalEstimatedWinEuros: Double = 0.0
) {
    val hasAnyWin: Boolean
        get() = winningRowsCount > 0 ||
            spiel77Evaluation?.gewinnklasse != null ||
            super6Evaluation?.gewinnklasse != null
}

data class LottoWinEntry(
    val id: String,
    val ticketId: String,
    val ticketTitle: String,
    val year: Int,
    val drawDateIso: String,
    val category: LottoWinCategory,
    val amountEuros: Double,
    val gewinnklasse: Int? = null,
    val isManual: Boolean = false,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class AnnualLottoBalance(
    val year: Int,
    val totalEuros: Double,
    val sachsenAnhaltEuros: Double,
    val lotto6aus49Euros: Double,
    val spiel77Euros: Double,
    val super6Euros: Double,
    val eurojackpotEuros: Double,
    val winCount: Int,
    val entries: List<LottoWinEntry>
) {
    companion object {
        fun computeForYear(year: Int, allEntries: List<LottoWinEntry>): AnnualLottoBalance {
            val yearEntries = allEntries
                .filter { it.year == year }
                .sortedByDescending {
                    it.drawDateIso.ifBlank {
                        String.format(Locale.US, "%04d-01-01", it.year.coerceIn(2000, 2100))
                    }
                }
            val safeSum: (LottoWinCategory) -> Double = { cat ->
                yearEntries.filter { it.category == cat }
                    .sumOf { amount -> if (amount.amountEuros.isFinite()) amount.amountEuros else 0.0 }
            }
            val l649 = safeSum(LottoWinCategory.LOTTO_6AUS49)
            val s77 = safeSum(LottoWinCategory.SPIEL_77)
            val s6 = safeSum(LottoWinCategory.SUPER_6)
            val ej = safeSum(LottoWinCategory.EUROJACKPOT)
            val saTotal = l649 + s77 + s6
            return AnnualLottoBalance(
                year = year,
                totalEuros = saTotal + ej,
                sachsenAnhaltEuros = saTotal,
                lotto6aus49Euros = l649,
                spiel77Euros = s77,
                super6Euros = s6,
                eurojackpotEuros = ej,
                winCount = yearEntries.size,
                entries = yearEntries
            )
        }
    }
}

data class LottoAutoWinMatch(
    val ticket: SavedLottoTicket,
    val drawResult: LottoDrawResult,
    val drawDateLabel: String,
    val summary: LottoEvaluationSummary
)

data class LottoParsedRow(
    val numbers: List<Int>,
    val eurozahlen: List<Int> = emptyList()
)

data class LottoScanResult(
    val detectedGameType: LottoGameType?,
    val rows: List<LottoParsedRow>,
    val losnummer: String,
    val detectedSuperzahl: Int?,
    val rawText: String
)

object LottoDateUtils {
    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun parseGermanOrIsoToIso(rawDate: String?): String {
        val cleaned = rawDate?.trim().orEmpty()
        if (cleaned.isEmpty()) return ""
        val isoMatch = Regex("""^(\d{4})-(\d{2})-(\d{2})$""").matchEntire(cleaned)
        if (isoMatch != null) return cleaned
        val deMatch = Regex("""^(\d{1,2})\.(\d{1,2})\.(\d{4})$""").matchEntire(cleaned)
        if (deMatch != null) {
            val day = deMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 31) ?: 1
            val month = deMatch.groupValues[2].toIntOrNull()?.coerceIn(1, 12) ?: 1
            val year = deMatch.groupValues[3].toIntOrNull()?.coerceIn(2000, 2100) ?: currentYear()
            return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        }
        return ""
    }

    fun isoToGermanDisplay(isoDate: String?): String {
        val cleaned = isoDate?.trim().orEmpty()
        val match = Regex("""^(\d{4})-(\d{2})-(\d{2})$""").matchEntire(cleaned) ?: return cleaned
        return "${match.groupValues[3]}.${match.groupValues[2]}.${match.groupValues[1]}"
    }

    fun extractYear(rawDateOrIso: String?, fallbackYear: Int = currentYear()): Int {
        val iso = parseGermanOrIsoToIso(rawDateOrIso)
        if (iso.length >= 4) {
            iso.take(4).toIntOrNull()?.let { return it }
        }
        return fallbackYear
    }
}

object LottoEvaluator {
    const val MIN_NUMBER = 1
    const val MAX_NUMBER = 49
    const val NUMBERS_PER_ROW = 6
    const val EUROJACKPOT_MAIN_COUNT = 5
    const val EUROJACKPOT_MAX_NUMBER = 50
    const val EUROJACKPOT_EURO_COUNT = 2
    const val EUROJACKPOT_EURO_MAX = 12
    const val SUPERZAHL_MIN = 0
    const val SUPERZAHL_MAX = 9
    const val MAX_ROWS = 12
    const val LOSNUMMER_MAX_LENGTH = 7
    const val SUPER6_DIGITS = 6

    fun currentWeekDefaultLabel(): String {
        val cal = Calendar.getInstance()
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return "Aktuelle Woche (KW $week)"
    }

    fun generateRow(
        gameType: LottoGameType = LottoGameType.LOTTO_6AUS49,
        random: Random = Random.Default
    ): LottoTicketRow {
        val main = (gameType.mainMin..gameType.mainMax)
            .shuffled(random)
            .take(gameType.mainCount)
            .sorted()
        val euro = if (gameType.euroCount > 0) {
            (gameType.euroMin..gameType.euroMax)
                .shuffled(random)
                .take(gameType.euroCount)
                .sorted()
        } else {
            emptyList()
        }
        return LottoTicketRow(numbers = main, eurozahlen = euro)
    }

    fun generateRows(
        count: Int,
        gameType: LottoGameType = LottoGameType.LOTTO_6AUS49,
        random: Random = Random.Default
    ): List<LottoTicketRow> {
        val safeCount = count.coerceIn(1, MAX_ROWS)
        return List(safeCount) {
            generateRow(gameType = gameType, random = random)
        }
    }

    fun generateLosnummer(random: Random = Random.Default): String {
        return buildString(LOSNUMMER_MAX_LENGTH) {
            repeat(LOSNUMMER_MAX_LENGTH) {
                append(random.nextInt(0, 10))
            }
        }
    }

    fun extractSuperzahlFromLosnummer(losnummer: String): Int? {
        val digitsOnly = losnummer.filter { it.isDigit() }
        return digitsOnly.lastOrNull()?.digitToIntOrNull()
    }

    fun normalizeRow(
        numbers: Collection<Int>,
        gameType: LottoGameType = LottoGameType.LOTTO_6AUS49
    ): List<Int> {
        return numbers
            .asSequence()
            .filter { it in gameType.mainMin..gameType.mainMax }
            .distinct()
            .take(gameType.mainCount)
            .sorted()
            .toList()
    }

    fun normalizeEurozahlen(numbers: Collection<Int>): List<Int> {
        return numbers
            .asSequence()
            .filter { it in 1..EUROJACKPOT_EURO_MAX }
            .distinct()
            .take(EUROJACKPOT_EURO_COUNT)
            .sorted()
            .toList()
    }

    fun resolveGewinnklasse(matchCount: Int, superzahlMatched: Boolean): Int? {
        return when {
            matchCount == 6 && superzahlMatched -> 1
            matchCount == 6 -> 2
            matchCount == 5 && superzahlMatched -> 3
            matchCount == 5 -> 4
            matchCount == 4 && superzahlMatched -> 5
            matchCount == 4 -> 6
            matchCount == 3 && superzahlMatched -> 7
            matchCount == 3 -> 8
            matchCount == 2 && superzahlMatched -> 9
            else -> null
        }
    }

    fun resolveEurojackpotGewinnklasse(matchCount: Int, eurozahlMatchCount: Int): Int? {
        return when {
            matchCount == 5 && eurozahlMatchCount == 2 -> 1
            matchCount == 5 && eurozahlMatchCount == 1 -> 2
            matchCount == 5 && eurozahlMatchCount == 0 -> 3
            matchCount == 4 && eurozahlMatchCount == 2 -> 4
            matchCount == 4 && eurozahlMatchCount == 1 -> 5
            matchCount == 3 && eurozahlMatchCount == 2 -> 6
            matchCount == 4 && eurozahlMatchCount == 0 -> 7
            matchCount == 2 && eurozahlMatchCount == 2 -> 8
            matchCount == 3 && eurozahlMatchCount == 1 -> 9
            matchCount == 3 && eurozahlMatchCount == 0 -> 10
            matchCount == 1 && eurozahlMatchCount == 2 -> 11
            matchCount == 2 && eurozahlMatchCount == 1 -> 12
            else -> null
        }
    }

    fun countMatchedRightDigits(ticketDigits: String, drawnDigits: String, maxDigits: Int): Int {
        val tClean = ticketDigits.filter { it.isDigit() }
        val dClean = drawnDigits.filter { it.isDigit() }
        if (tClean.length < maxDigits || dClean.length < maxDigits) return 0
        val tSuffix = tClean.takeLast(maxDigits)
        val dSuffix = dClean.takeLast(maxDigits)
        var matched = 0
        for (idx in (maxDigits - 1) downTo 0) {
            if (tSuffix[idx] == dSuffix[idx]) {
                matched++
            } else {
                break
            }
        }
        return matched
    }

    fun evaluateSpiel77(ticketLosnummer: String, drawnSpiel77: String): AddonLotteryEvaluation? {
        val tClean = ticketLosnummer.filter { it.isDigit() }.takeLast(LOSNUMMER_MAX_LENGTH)
        val dClean = drawnSpiel77.filter { it.isDigit() }.takeLast(LOSNUMMER_MAX_LENGTH)
        if (tClean.length != LOSNUMMER_MAX_LENGTH || dClean.length != LOSNUMMER_MAX_LENGTH) return null
        val matched = countMatchedRightDigits(tClean, dClean, LOSNUMMER_MAX_LENGTH)
        val klasse = if (matched in 1..7) 8 - matched else null
        val prize = klasse?.let { prizeInfoForSpiel77(it) }
        return AddonLotteryEvaluation(
            category = LottoWinCategory.SPIEL_77,
            ticketNumber = tClean,
            drawnNumber = dClean,
            matchedRightDigits = matched,
            gewinnklasse = klasse,
            prizeInfo = prize
        )
    }

    fun evaluateSuper6(ticketLosnummer: String, drawnSuper6: String): AddonLotteryEvaluation? {
        val tClean = ticketLosnummer.filter { it.isDigit() }.takeLast(SUPER6_DIGITS)
        val dClean = drawnSuper6.filter { it.isDigit() }.takeLast(SUPER6_DIGITS)
        if (tClean.length != SUPER6_DIGITS || dClean.length != SUPER6_DIGITS) return null
        val matched = countMatchedRightDigits(tClean, dClean, SUPER6_DIGITS)
        val klasse = if (matched in 1..6) 7 - matched else null
        val prize = klasse?.let { prizeInfoForSuper6(it) }
        return AddonLotteryEvaluation(
            category = LottoWinCategory.SUPER_6,
            ticketNumber = tClean,
            drawnNumber = dClean,
            matchedRightDigits = matched,
            gewinnklasse = klasse,
            prizeInfo = prize
        )
    }

    fun prizeInfoForSpiel77(klasse: Int): LottoPrizeInfo? = when (klasse) {
        1 -> LottoPrizeInfo(1, "177.777+ € (Jackpot)", 177_777.0)
        2 -> LottoPrizeInfo(2, "77.777,00 € (fest)", 77_777.0)
        3 -> LottoPrizeInfo(3, "7.777,00 € (fest)", 7_777.0)
        4 -> LottoPrizeInfo(4, "777,00 € (fest)", 777.0)
        5 -> LottoPrizeInfo(5, "77,00 € (fest)", 77.0)
        6 -> LottoPrizeInfo(6, "17,00 € (fest)", 17.0)
        7 -> LottoPrizeInfo(7, "5,00 € (fest)", 5.0)
        else -> null
    }

    fun prizeInfoForSuper6(klasse: Int): LottoPrizeInfo? = when (klasse) {
        1 -> LottoPrizeInfo(1, "100.000,00 € (fest)", 100_000.0)
        2 -> LottoPrizeInfo(2, "6.666,00 € (fest)", 6_666.0)
        3 -> LottoPrizeInfo(3, "666,00 € (fest)", 666.0)
        4 -> LottoPrizeInfo(4, "66,00 € (fest)", 66.0)
        5 -> LottoPrizeInfo(5, "6,00 € (fest)", 6.0)
        6 -> LottoPrizeInfo(6, "2,50 € (fest)", 2.50)
        else -> null
    }

    /**
     * Offizielle Gewinnquoten / Richtwerte nach LOTTO Sachsen-Anhalt (6aus49) bzw. Eurojackpot.
     */
    fun prizeInfoForKlasse(gameType: LottoGameType, klasse: Int): LottoPrizeInfo? {
        return when (gameType) {
            LottoGameType.LOTTO_6AUS49 -> when (klasse) {
                1 -> LottoPrizeInfo(1, "Jackpot (ca. 1.000.000+ €)", 1_000_000.0)
                2 -> LottoPrizeInfo(2, "ca. 500.000,00 €", 500_000.0)
                3 -> LottoPrizeInfo(3, "ca. 12.500,00 €", 12_500.0)
                4 -> LottoPrizeInfo(4, "ca. 4.200,00 €", 4_200.0)
                5 -> LottoPrizeInfo(5, "ca. 195,00 €", 195.0)
                6 -> LottoPrizeInfo(6, "ca. 50,00 €", 50.0)
                7 -> LottoPrizeInfo(7, "ca. 22,50 €", 22.50)
                8 -> LottoPrizeInfo(8, "ca. 11,10 €", 11.10)
                9 -> LottoPrizeInfo(9, "6,00 € (fest)", 6.0)
                else -> null
            }
            LottoGameType.EUROJACKPOT -> when (klasse) {
                1 -> LottoPrizeInfo(1, "Jackpot (10–120 Mio. €)", 10_000_000.0)
                2 -> LottoPrizeInfo(2, "ca. 500.000+ €", 500_000.0)
                3 -> LottoPrizeInfo(3, "ca. 120.000,00 €", 120_000.0)
                4 -> LottoPrizeInfo(4, "ca. 4.500,00 €", 4_500.0)
                5 -> LottoPrizeInfo(5, "ca. 280,00 €", 280.0)
                6 -> LottoPrizeInfo(6, "ca. 130,00 €", 130.0)
                7 -> LottoPrizeInfo(7, "ca. 95,00 €", 95.0)
                8 -> LottoPrizeInfo(8, "ca. 22,00 €", 22.0)
                9 -> LottoPrizeInfo(9, "ca. 18,00 €", 18.0)
                10 -> LottoPrizeInfo(10, "ca. 15,00 €", 15.0)
                11 -> LottoPrizeInfo(11, "ca. 11,00 €", 11.0)
                12 -> LottoPrizeInfo(12, "ca. 9,00 €", 9.0)
                else -> null
            }
        }
    }

    fun formatEuroAmount(amount: Double): String {
        val safeAmount = if (amount.isFinite()) amount else 0.0
        return try {
            if (safeAmount >= 1_000_000.0) {
                val mio = safeAmount / 1_000_000.0
                String.format(Locale.GERMANY, "%.2f Mio. €", mio)
            } else {
                String.format(Locale.GERMANY, "%,.2f €", safeAmount)
            }
        } catch (_: Throwable) {
            "0,00 €"
        }
    }

    fun evaluate(
        rows: List<LottoTicketRow>,
        losnummer: String,
        draw: LottoDrawResult,
        gameType: LottoGameType = LottoGameType.LOTTO_6AUS49,
        explicitTicketSuperzahl: Int? = null,
        spiel77Enabled: Boolean = false,
        super6Enabled: Boolean = false
    ): LottoEvaluationSummary {
        val normalizedWinning = normalizeRow(draw.winningNumbers, gameType).toSet()
        val normalizedWinningEuro = if (gameType == LottoGameType.EUROJACKPOT) {
            normalizeEurozahlen(draw.winningEurozahlen).toSet()
        } else {
            emptySet()
        }
        val isDrawComplete = when (gameType) {
            LottoGameType.LOTTO_6AUS49 -> normalizedWinning.size == gameType.mainCount
            LottoGameType.EUROJACKPOT ->
                normalizedWinning.size == gameType.mainCount &&
                    normalizedWinningEuro.size == gameType.euroCount
        }
        val ticketSuperzahl = if (gameType == LottoGameType.LOTTO_6AUS49) {
            explicitTicketSuperzahl?.takeIf { it in SUPERZAHL_MIN..SUPERZAHL_MAX }
                ?: extractSuperzahlFromLosnummer(losnummer)
        } else {
            null
        }
        val superzahlMatched = gameType == LottoGameType.LOTTO_6AUS49 &&
            ticketSuperzahl != null &&
            draw.superzahl != null &&
            ticketSuperzahl == draw.superzahl

        val evaluations = rows.mapIndexed { index, row ->
            val normalizedRow = normalizeRow(row.numbers, gameType)
            val normalizedRowEuro = if (gameType == LottoGameType.EUROJACKPOT) {
                normalizeEurozahlen(row.eurozahlen)
            } else {
                emptyList()
            }
            val matched = normalizedRow.filter { it in normalizedWinning }.toSet()
            val matchCount = matched.size
            val matchedEuro = normalizedRowEuro.filter { it in normalizedWinningEuro }.toSet()
            val euroMatchCount = matchedEuro.size

            val klasse = if (isDrawComplete) {
                when (gameType) {
                    LottoGameType.LOTTO_6AUS49 -> resolveGewinnklasse(matchCount, superzahlMatched)
                    LottoGameType.EUROJACKPOT -> resolveEurojackpotGewinnklasse(matchCount, euroMatchCount)
                }
            } else {
                null
            }
            val prizeInfo = klasse?.let { prizeInfoForKlasse(gameType, it) }

            LottoRowEvaluation(
                row = row.copy(numbers = normalizedRow, eurozahlen = normalizedRowEuro),
                rowIndex = index + 1,
                matchedNumbers = matched,
                matchCount = matchCount,
                ticketSuperzahl = ticketSuperzahl,
                superzahlMatched = superzahlMatched,
                matchedEurozahlen = matchedEuro,
                eurozahlMatchCount = euroMatchCount,
                gewinnklasse = klasse,
                prizeInfo = prizeInfo
            )
        }

        val bestRow = when (gameType) {
            LottoGameType.LOTTO_6AUS49 -> evaluations.maxWithOrNull(
                compareBy<LottoRowEvaluation> { it.gewinnklasse?.let { k -> 100 - k } ?: -1 }
                    .thenBy { it.matchCount }
                    .thenBy { if (it.superzahlMatched) 1 else 0 }
            )
            LottoGameType.EUROJACKPOT -> evaluations.maxWithOrNull(
                compareBy<LottoRowEvaluation> { it.gewinnklasse?.let { k -> 100 - k } ?: -1 }
                    .thenBy { it.matchCount }
                    .thenBy { it.eurozahlMatchCount }
            )
        }
        val winningRowsCount = evaluations.count { it.gewinnklasse != null }
        val mainWinEuros = evaluations.sumOf { it.prizeInfo?.estimatedEuros ?: 0.0 }

        val spiel77Eval = if (spiel77Enabled) {
            evaluateSpiel77(losnummer, draw.spiel77Number)
        } else {
            null
        }
        val super6Eval = if (super6Enabled) {
            evaluateSuper6(losnummer, draw.super6Number)
        } else {
            null
        }
        val totalWinEuros = mainWinEuros +
            (spiel77Eval?.prizeInfo?.estimatedEuros ?: 0.0) +
            (super6Eval?.prizeInfo?.estimatedEuros ?: 0.0)

        return LottoEvaluationSummary(
            gameType = gameType,
            evaluations = evaluations,
            isDrawComplete = isDrawComplete,
            winningRowsCount = winningRowsCount,
            bestRowEvaluation = bestRow,
            ticketSuperzahl = ticketSuperzahl,
            superzahlMatched = superzahlMatched,
            spiel77Evaluation = spiel77Eval,
            super6Evaluation = super6Eval,
            mainWinEuros = mainWinEuros,
            totalEstimatedWinEuros = totalWinEuros
        )
    }
}
