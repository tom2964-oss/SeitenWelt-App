package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.example.data.model.LottoEvaluator
import com.example.data.model.LottoGameType
import com.example.data.model.LottoParsedRow
import com.example.data.model.LottoScanResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

object LottoTicketScanner {

    private val DATE_REGEX = Regex("""\b\d{1,2}[./-]\d{1,2}[./-]\d{2,4}\b""")
    private val TIME_REGEX = Regex("""\b\d{1,2}:\d{2}\b""")
    private val PRICE_REGEX = Regex("""(?:\d+[.,]\d{2}\s*(?:€|eur)|€\s*\d+)""", RegexOption.IGNORE_CASE)
    private val LONG_DIGITS_REGEX = Regex("""\b\d{9,}\b""")
    private val LOSNUMMER_KEYWORD_REGEX = Regex(
        """(losnummer|los-nr|los\s*nr|losnr|spielschein|schein-nr|scheinnr|auftrags?nr|super\s*6|spiel\s*77)""",
        RegexOption.IGNORE_CASE
    )
    private val EUROJACKPOT_KEYWORD_REGEX = Regex(
        """(euro\s*jackpot|eurozahlen?|5\s*aus\s*50|2\s*aus\s*12|\bez\b)""",
        RegexOption.IGNORE_CASE
    )
    private val LOTTO_6AUS49_KEYWORD_REGEX = Regex(
        """(6\s*aus\s*49|lotto\s*6|superzahl|\bsz\b)""",
        RegexOption.IGNORE_CASE
    )
    private val EURO_LINE_SPLIT_REGEX = Regex("""(?:\+|/|\||(?:\b(?:ez|eurozahlen?)\b\s*[:=\-]?))""", RegexOption.IGNORE_CASE)
    private val EURO_ONLY_KEYWORD_REGEX = Regex("""^\s*(?:ez|eurozahlen?)\s*[:=\-]?\s*(.+)$""", RegexOption.IGNORE_CASE)
    private val SEVEN_DIGIT_REGEX = Regex("""\b(\d{7})\b""")
    private val SIX_TO_EIGHT_DIGIT_REGEX = Regex("""\b(\d{6,8})\b""")
    private val SUPERZAHL_KEYWORD_REGEX = Regex(
        """(?:superzahl|sz)\s*[:=\-]?\s*(\d)\b""",
        RegexOption.IGNORE_CASE
    )
    private val LEADING_ROW_LABEL_REGEX = Regex("""^\s*(?:[A-La-l]|[0-9]{1,2}[.):\-])\s+""")
    private val NUMBER_TOKEN_REGEX = Regex("""\b\d{1,2}\b""")

    suspend fun scanTicketFromUri(
        context: Context,
        uri: Uri,
        preferredGameType: LottoGameType = LottoGameType.LOTTO_6AUS49
    ): Result<LottoScanResult> =
        withContext(Dispatchers.IO) {
            try {
                val image = InputImage.fromFilePath(context, uri)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val recognizedText = try {
                    recognizer.process(image).awaitTask()
                } finally {
                    recognizer.close()
                }
                val visualLines = buildVisualLines(recognizedText)
                val result = if (visualLines.isNotEmpty()) {
                    parseOcrLines(visualLines, recognizedText.text, preferredGameType)
                } else {
                    parseOcrText(recognizedText.text, preferredGameType)
                }
                Result.success(result)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun loadPreviewBitmap(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 1280
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val width = info.size.width
                    val height = info.size.height
                    val longest = max(width, height).coerceAtLeast(1)
                    if (longest > maxDimensionPx) {
                        val scale = maxDimensionPx.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (width * scale).toInt().coerceAtLeast(1),
                            (height * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val longest = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sampleSize = 1
                while (longest / sampleSize > maxDimensionPx) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun parseOcrText(
        rawText: String,
        preferredGameType: LottoGameType = LottoGameType.LOTTO_6AUS49
    ): LottoScanResult {
        val lines = rawText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        return parseOcrLines(lines, rawText, preferredGameType)
    }

    internal fun parseOcrLines(
        lines: List<String>,
        rawText: String = lines.joinToString("\n"),
        preferredGameType: LottoGameType = LottoGameType.LOTTO_6AUS49
    ): LottoScanResult {
        val losnummer = extractLosnummer(lines)
        val keywordGameType = detectGameTypeFromKeywords(lines)

        val euroRows = extractEurojackpotRows(lines)
        val lotto649Rows = extract6aus49Rows(lines)

        val resolvedGameType = when {
            keywordGameType != null -> keywordGameType
            euroRows.isNotEmpty() && euroRows.any { it.eurozahlen.size == 2 || 50 in it.numbers } ->
                LottoGameType.EUROJACKPOT
            lotto649Rows.isNotEmpty() && euroRows.isEmpty() -> LottoGameType.LOTTO_6AUS49
            euroRows.isNotEmpty() && lotto649Rows.isEmpty() -> LottoGameType.EUROJACKPOT
            else -> preferredGameType
        }

        val finalRows = when (resolvedGameType) {
            LottoGameType.EUROJACKPOT -> euroRows
            LottoGameType.LOTTO_6AUS49 -> lotto649Rows
        }

        val detectedSuperzahl = if (resolvedGameType == LottoGameType.LOTTO_6AUS49) {
            LottoEvaluator.extractSuperzahlFromLosnummer(losnummer) ?: extractExplicitSuperzahl(lines)
        } else {
            null
        }

        return LottoScanResult(
            detectedGameType = keywordGameType ?: resolvedGameType.takeIf { finalRows.isNotEmpty() },
            rows = finalRows,
            losnummer = if (resolvedGameType == LottoGameType.LOTTO_6AUS49) losnummer else "",
            detectedSuperzahl = detectedSuperzahl,
            rawText = rawText
        )
    }

    private fun detectGameTypeFromKeywords(lines: List<String>): LottoGameType? {
        val fullText = lines.joinToString("\n")
        return when {
            EUROJACKPOT_KEYWORD_REGEX.containsMatchIn(fullText) -> LottoGameType.EUROJACKPOT
            LOTTO_6AUS49_KEYWORD_REGEX.containsMatchIn(fullText) -> LottoGameType.LOTTO_6AUS49
            else -> null
        }
    }

    private fun extractLosnummer(lines: List<String>): String {
        for (line in lines) {
            if (LOSNUMMER_KEYWORD_REGEX.containsMatchIn(line)) {
                val cleaned = line.replace(DATE_REGEX, " ")
                val sevenMatch = SEVEN_DIGIT_REGEX.find(cleaned)
                if (sevenMatch != null) return sevenMatch.groupValues[1]
                val spacedDigits = Regex("""(?:\d[\s\-]?){7}""").find(cleaned)
                    ?.value
                    ?.filter { it.isDigit() }
                if (spacedDigits != null && spacedDigits.length == 7) return spacedDigits
                val nearMatch = SIX_TO_EIGHT_DIGIT_REGEX.find(cleaned)
                if (nearMatch != null) return nearMatch.groupValues[1].takeLast(7)
            }
        }
        for (line in lines) {
            val cleaned = line
                .replace(DATE_REGEX, " ")
                .replace(LONG_DIGITS_REGEX, " ")
                .replace(PRICE_REGEX, " ")
            val match = SEVEN_DIGIT_REGEX.find(cleaned)
            if (match != null) return match.groupValues[1]
        }
        return ""
    }

    private fun extractExplicitSuperzahl(lines: List<String>): Int? {
        for (line in lines) {
            val match = SUPERZAHL_KEYWORD_REGEX.find(line)
            if (match != null) {
                return match.groupValues[1].toIntOrNull()
            }
        }
        return null
    }

    private fun sanitizeLineForNumbers(rawLine: String): String {
        return rawLine
            .replace(DATE_REGEX, " ")
            .replace(TIME_REGEX, " ")
            .replace(PRICE_REGEX, " ")
            .replace(LONG_DIGITS_REGEX, " ")
            .replace(SEVEN_DIGIT_REGEX, " ")
            .replace(LEADING_ROW_LABEL_REGEX, "")
            .trim()
    }

    private fun extract6aus49Rows(lines: List<String>): List<LottoParsedRow> {
        val rows = mutableListOf<LottoParsedRow>()
        val seen = mutableSetOf<List<Int>>()

        for (rawLine in lines) {
            if (rows.size >= LottoEvaluator.MAX_ROWS) break
            val sanitized = sanitizeLineForNumbers(rawLine)
            if (sanitized.isEmpty()) continue

            val numbers = NUMBER_TOKEN_REGEX.findAll(sanitized)
                .mapNotNull { it.value.toIntOrNull() }
                .filter { it in 1..49 }
                .toList()

            if (numbers.size < LottoEvaluator.NUMBERS_PER_ROW) continue

            val candidate = findBestSixNumberGroup(numbers) ?: continue
            if (seen.add(candidate)) {
                rows.add(LottoParsedRow(numbers = candidate))
            }
        }
        return rows
    }

    private fun extractEurojackpotRows(lines: List<String>): List<LottoParsedRow> {
        val rows = mutableListOf<LottoParsedRow>()
        val seen = mutableSetOf<Pair<List<Int>, List<Int>>>()
        var idx = 0

        while (idx < lines.size && rows.size < LottoEvaluator.MAX_ROWS) {
            val sanitized = sanitizeLineForNumbers(lines[idx])
            if (sanitized.isEmpty()) {
                idx++
                continue
            }

            // Skip pure Eurozahlen lines unless consumed by the preceding row
            if (EURO_ONLY_KEYWORD_REGEX.containsMatchIn(sanitized)) {
                idx++
                continue
            }

            val parsedFromSingleLine = parseSingleEurojackpotLine(sanitized)
            if (parsedFromSingleLine != null) {
                var finalRow = parsedFromSingleLine
                // Check next line for trailing EZ if single line only yielded 5 main numbers
                if (finalRow.eurozahlen.isEmpty() && idx + 1 < lines.size) {
                    val nextEuro = parseTrailingEurozahlenLine(sanitizeLineForNumbers(lines[idx + 1]))
                    if (nextEuro.size == LottoEvaluator.EUROJACKPOT_EURO_COUNT) {
                        finalRow = finalRow.copy(eurozahlen = nextEuro)
                        idx++
                    }
                }
                val key = finalRow.numbers to finalRow.eurozahlen
                if (seen.add(key)) {
                    rows.add(finalRow)
                }
            }
            idx++
        }

        return rows
    }

    private fun parseSingleEurojackpotLine(sanitized: String): LottoParsedRow? {
        // Case 1: Explicit separator ("+", "|", "/", "EZ")
        val splitMatch = EURO_LINE_SPLIT_REGEX.find(sanitized)
        if (splitMatch != null) {
            val leftPart = sanitized.substring(0, splitMatch.range.first)
            val rightPart = sanitized.substring(splitMatch.range.last + 1)
            val leftNumbers = extractNumbersInRange(leftPart, 1, 50)
            val rightNumbers = extractNumbersInRange(rightPart, 1, 12)
            val main = findBestFiveNumberGroup(leftNumbers)
            if (main != null && rightNumbers.distinct().size >= 2) {
                val euro = rightNumbers.distinct().take(2).sorted()
                return LottoParsedRow(numbers = main, eurozahlen = euro)
            }
        }

        val allIn50 = extractNumbersInRange(sanitized, 1, 50)
        if (allIn50.size < LottoEvaluator.EUROJACKPOT_MAIN_COUNT) return null

        // Case 2: Leading row index (1..12) + 5 main numbers + 2 eurozahlen
        if (allIn50.size == 8 && allIn50.first() in 1..12) {
            val main = allIn50.subList(1, 6)
            val euro = allIn50.subList(6, 8)
            if (isStrictlyAscending(main) && euro.all { it in 1..12 } && euro.distinct().size == 2) {
                return LottoParsedRow(numbers = main.toList(), eurozahlen = euro.sorted())
            }
        }

        // Case 3: 5 strictly ascending main numbers (1..50) + 2 distinct eurozahlen (1..12)
        if (allIn50.size >= 7) {
            for (start in 0..allIn50.size - 7) {
                val main = allIn50.subList(start, start + 5)
                val euro = allIn50.subList(start + 5, start + 7)
                if (isStrictlyAscending(main) &&
                    euro.all { it in 1..12 } &&
                    isStrictlyAscending(euro)
                ) {
                    return LottoParsedRow(numbers = main.toList(), eurozahlen = euro.toList())
                }
            }
            for (start in 0..allIn50.size - 7) {
                val main = allIn50.subList(start, start + 5)
                val euro = allIn50.subList(start + 5, start + 7)
                if (isStrictlyAscending(main) &&
                    euro.all { it in 1..12 } &&
                    euro.distinct().size == 2
                ) {
                    return LottoParsedRow(numbers = main.toList(), eurozahlen = euro.sorted())
                }
            }
        }

        // Case 4: 5 main numbers only (Eurozahlen may be on the next line or added manually)
        val fiveOnly = findBestFiveNumberGroup(allIn50)
        if (fiveOnly != null && allIn50.size <= 6) {
            return LottoParsedRow(numbers = fiveOnly, eurozahlen = emptyList())
        }

        return null
    }

    private fun parseTrailingEurozahlenLine(sanitized: String): List<Int> {
        val explicitMatch = EURO_ONLY_KEYWORD_REGEX.find(sanitized)
        val target = explicitMatch?.groupValues?.getOrNull(1) ?: sanitized
        val nums = extractNumbersInRange(target, 1, 12)
        if (explicitMatch != null && nums.distinct().size >= 2) {
            return nums.distinct().take(2).sorted()
        }
        val allIn50 = extractNumbersInRange(sanitized, 1, 50)
        return if (allIn50.size == 2 && allIn50.all { it in 1..12 } && allIn50.distinct().size == 2) {
            allIn50.sorted()
        } else {
            emptyList()
        }
    }

    private fun extractNumbersInRange(text: String, min: Int, max: Int): List<Int> {
        return NUMBER_TOKEN_REGEX.findAll(text)
            .mapNotNull { it.value.toIntOrNull() }
            .filter { it in min..max }
            .toList()
    }

    private fun findBestSixNumberGroup(numbers: List<Int>): List<Int>? {
        for (start in 0..numbers.size - LottoEvaluator.NUMBERS_PER_ROW) {
            val window = numbers.subList(start, start + LottoEvaluator.NUMBERS_PER_ROW)
            if (isStrictlyAscending(window)) {
                return window.toList()
            }
        }
        if (numbers.size == LottoEvaluator.NUMBERS_PER_ROW + 1 && numbers.first() in 1..12) {
            val tail = numbers.drop(1)
            if (tail.distinct().size == LottoEvaluator.NUMBERS_PER_ROW) {
                return tail.sorted()
            }
        }
        val distinct = numbers.distinct()
        if (distinct.size == LottoEvaluator.NUMBERS_PER_ROW) {
            return distinct.sorted()
        }
        return null
    }

    private fun findBestFiveNumberGroup(numbers: List<Int>): List<Int>? {
        if (numbers.size < LottoEvaluator.EUROJACKPOT_MAIN_COUNT) return null
        if (numbers.size == LottoEvaluator.EUROJACKPOT_MAIN_COUNT + 1 && numbers.first() in 1..12) {
            val tail = numbers.drop(1)
            if (tail.distinct().size == LottoEvaluator.EUROJACKPOT_MAIN_COUNT) {
                return tail.sorted()
            }
        }
        for (start in 0..numbers.size - LottoEvaluator.EUROJACKPOT_MAIN_COUNT) {
            val window = numbers.subList(start, start + LottoEvaluator.EUROJACKPOT_MAIN_COUNT)
            if (isStrictlyAscending(window)) {
                return window.toList()
            }
        }
        val distinct = numbers.distinct()
        if (distinct.size == LottoEvaluator.EUROJACKPOT_MAIN_COUNT) {
            return distinct.sorted()
        }
        return null
    }

    private fun isStrictlyAscending(list: List<Int>): Boolean {
        for (i in 0 until list.size - 1) {
            if (list[i] >= list[i + 1]) return false
        }
        return true
    }

    private fun buildVisualLines(text: Text): List<String> {
        val rawLines = text.textBlocks.flatMap { it.lines }
        if (rawLines.isEmpty()) return emptyList()

        val sorted = rawLines.sortedBy { it.boundingBox?.centerY() ?: 0 }
        val groupedRows = mutableListOf<MutableList<Text.Line>>()

        for (line in sorted) {
            val box = line.boundingBox
            if (box == null) {
                groupedRows.add(mutableListOf(line))
                continue
            }
            val centerY = box.centerY()
            val height = box.height().coerceAtLeast(16)
            val matchingRow = groupedRows.lastOrNull()?.let { lastRow ->
                val refBox = lastRow.firstOrNull()?.boundingBox
                if (refBox != null) {
                    val tolerance = max(14, (max(height, refBox.height()) * 0.6f).toInt())
                    abs(centerY - refBox.centerY()) <= tolerance
                } else {
                    false
                }
            } ?: false

            if (matchingRow) {
                groupedRows.last().add(line)
            } else {
                groupedRows.add(mutableListOf(line))
            }
        }

        return groupedRows.map { rowLines ->
            rowLines
                .sortedBy { it.boundingBox?.left ?: 0 }
                .joinToString(" ") { it.text.trim() }
                .trim()
        }.filter { it.isNotEmpty() }
    }

    private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitTask(): T =
        suspendCancellableCoroutine { cont ->
            addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            addOnFailureListener { exception ->
                if (cont.isActive) cont.resumeWithException(exception)
            }
            addOnCanceledListener {
                if (cont.isActive) cont.cancel()
            }
        }
}
