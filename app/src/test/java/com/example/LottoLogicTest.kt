package com.example

import com.example.data.model.LottoDrawResult
import com.example.data.model.LottoDrawSchedule
import com.example.data.model.LottoEvaluator
import com.example.data.model.LottoGameType
import com.example.data.model.LottoTicketRow
import com.example.data.model.SavedLottoRow
import com.example.data.model.SavedLottoTicket
import com.example.data.repository.LottoDrawRepository
import com.example.data.repository.LottoHessenDrawDto
import com.example.data.repository.LottoTicketScanner
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LottoLogicTest {

    @Test
    fun `generateRows creates valid sorted unique numbers for 6aus49 and Eurojackpot`() {
        val rows649 = LottoEvaluator.generateRows(count = 4, gameType = LottoGameType.LOTTO_6AUS49, random = Random(42))
        assertEquals(4, rows649.size)
        rows649.forEach { row ->
            assertEquals(6, row.numbers.size)
            assertEquals(row.numbers.distinct().sorted(), row.numbers)
            assertTrue(row.numbers.all { it in 1..49 })
            assertTrue(row.eurozahlen.isEmpty())
        }

        val rowsEj = LottoEvaluator.generateRows(count = 3, gameType = LottoGameType.EUROJACKPOT, random = Random(99))
        assertEquals(3, rowsEj.size)
        rowsEj.forEach { row ->
            assertEquals(5, row.numbers.size)
            assertEquals(row.numbers.distinct().sorted(), row.numbers)
            assertTrue(row.numbers.all { it in 1..50 })
            assertEquals(2, row.eurozahlen.size)
            assertEquals(row.eurozahlen.distinct().sorted(), row.eurozahlen)
            assertTrue(row.eurozahlen.all { it in 1..12 })
        }
    }

    @Test
    fun `extractSuperzahlFromLosnummer returns last digit`() {
        assertEquals(7, LottoEvaluator.extractSuperzahlFromLosnummer("4829107"))
        assertEquals(0, LottoEvaluator.extractSuperzahlFromLosnummer("0000000"))
        assertEquals(5, LottoEvaluator.extractSuperzahlFromLosnummer("5"))
        assertNull(LottoEvaluator.extractSuperzahlFromLosnummer(""))
    }

    @Test
    fun `evaluate computes 6aus49 hits superzahl and gewinnklassen accurately`() {
        val rows = listOf(
            LottoTicketRow(id = "r1", numbers = listOf(3, 12, 19, 28, 37, 45)), // 6 hits -> GK 1
            LottoTicketRow(id = "r2", numbers = listOf(3, 12, 19, 28, 37, 44)), // 5 hits + SZ -> GK 3
            LottoTicketRow(id = "r3", numbers = listOf(3, 12, 5, 6, 7, 8)),      // 2 hits + SZ -> GK 9
            LottoTicketRow(id = "r4", numbers = listOf(1, 2, 4, 5, 6, 7))       // 0 hits -> null
        )
        val draw = LottoDrawResult(
            winningNumbers = listOf(3, 12, 19, 28, 37, 45),
            superzahl = 9
        )

        val summary = LottoEvaluator.evaluate(
            rows = rows,
            losnummer = "1234569",
            draw = draw,
            gameType = LottoGameType.LOTTO_6AUS49
        )

        assertTrue(summary.isDrawComplete)
        assertTrue(summary.superzahlMatched)
        assertEquals(9, summary.ticketSuperzahl)
        assertEquals(3, summary.winningRowsCount)
        assertEquals(1, summary.bestRowEvaluation?.rowIndex)
        assertEquals(1, summary.evaluations[0].gewinnklasse)
        assertEquals(3, summary.evaluations[1].gewinnklasse)
        assertEquals(9, summary.evaluations[2].gewinnklasse)
        assertNull(summary.evaluations[3].gewinnklasse)
    }

    @Test
    fun `evaluate without matching superzahl lowers 6aus49 gewinnklasse correctly`() {
        val rows = listOf(
            LottoTicketRow(id = "r1", numbers = listOf(3, 12, 19, 28, 37, 45)), // 6 hits without SZ -> GK 2
            LottoTicketRow(id = "r2", numbers = listOf(3, 12, 4, 5, 6, 7))      // 2 hits without SZ -> no win
        )
        val draw = LottoDrawResult(
            winningNumbers = listOf(3, 12, 19, 28, 37, 45),
            superzahl = 4
        )

        val summary = LottoEvaluator.evaluate(
            rows = rows,
            losnummer = "1234569",
            draw = draw,
            gameType = LottoGameType.LOTTO_6AUS49
        )

        assertFalse(summary.superzahlMatched)
        assertEquals(1, summary.winningRowsCount)
        assertEquals(2, summary.evaluations[0].gewinnklasse)
        assertNull(summary.evaluations[1].gewinnklasse)
    }

    @Test
    fun `evaluate computes Eurojackpot hits eurozahlen and all 12 gewinnklassen accurately`() {
        val draw = LottoDrawResult(
            winningNumbers = listOf(5, 14, 23, 38, 50),
            winningEurozahlen = listOf(3, 11)
        )
        val rows = listOf(
            LottoTicketRow(id = "e1", numbers = listOf(5, 14, 23, 38, 50), eurozahlen = listOf(3, 11)), // 5+2 -> GK 1
            LottoTicketRow(id = "e2", numbers = listOf(5, 14, 1, 2, 4), eurozahlen = listOf(3, 11)),     // 2+2 -> GK 8
            LottoTicketRow(id = "e3", numbers = listOf(5, 14, 23, 1, 2), eurozahlen = listOf(3, 9)),     // 3+1 -> GK 9
            LottoTicketRow(id = "e4", numbers = listOf(5, 1, 2, 4, 6), eurozahlen = listOf(3, 11)),      // 1+2 -> GK 11
            LottoTicketRow(id = "e5", numbers = listOf(5, 14, 1, 2, 4), eurozahlen = listOf(11, 12)),    // 2+1 -> GK 12
            LottoTicketRow(id = "e6", numbers = listOf(5, 14, 1, 2, 4), eurozahlen = listOf(1, 2)),      // 2+0 -> null
            LottoTicketRow(id = "e7", numbers = listOf(5, 1, 2, 4, 6), eurozahlen = listOf(3, 8))        // 1+1 -> null
        )

        val summary = LottoEvaluator.evaluate(
            rows = rows,
            losnummer = "",
            draw = draw,
            gameType = LottoGameType.EUROJACKPOT
        )

        assertEquals(LottoGameType.EUROJACKPOT, summary.gameType)
        assertTrue(summary.isDrawComplete)
        assertEquals(5, summary.winningRowsCount)
        assertEquals(1, summary.bestRowEvaluation?.rowIndex)
        assertEquals(1, summary.evaluations[0].gewinnklasse)
        assertEquals(8, summary.evaluations[1].gewinnklasse)
        assertEquals(9, summary.evaluations[2].gewinnklasse)
        assertEquals(11, summary.evaluations[3].gewinnklasse)
        assertEquals(12, summary.evaluations[4].gewinnklasse)
        assertNull(summary.evaluations[5].gewinnklasse)
        assertNull(summary.evaluations[6].gewinnklasse)
    }

    @Test
    fun `parseOcrText detects and parses 6aus49 ticket accurately`() {
        val sampleOcr = """
            LOTTO 6aus49 Spielschein
            Datum: 14.12.2026 18:45
            1. 04 11 19 27 35 44
            2. 02 09 14 23 31 48
            C: 07 15 22 33 41 49
            Losnummer: 4829107
            Einsatz: 4,20 EUR
            Quittung: 9876543210123
        """.trimIndent()

        val result = LottoTicketScanner.parseOcrText(sampleOcr)

        assertEquals(LottoGameType.LOTTO_6AUS49, result.detectedGameType)
        assertEquals(3, result.rows.size)
        assertEquals(listOf(4, 11, 19, 27, 35, 44), result.rows[0].numbers)
        assertEquals(listOf(2, 9, 14, 23, 31, 48), result.rows[1].numbers)
        assertEquals(listOf(7, 15, 22, 33, 41, 49), result.rows[2].numbers)
        assertEquals("4829107", result.losnummer)
        assertEquals(7, result.detectedSuperzahl)
    }

    @Test
    fun `parseOcrText detects and parses Eurojackpot ticket with 5 plus 2 numbers`() {
        val euroOcr = """
            EUROJACKPOT
            Datum: 15.12.2026 19:10
            1. 05 14 23 38 50 + 03 11
            2. 02 09 18 29 44   01 12
            3. 07 16 25 34 46
            EZ: 04 08
            Einsatz: 6,50 EUR
        """.trimIndent()

        val result = LottoTicketScanner.parseOcrText(euroOcr)

        assertEquals(LottoGameType.EUROJACKPOT, result.detectedGameType)
        assertEquals(3, result.rows.size)
        assertEquals(listOf(5, 14, 23, 38, 50), result.rows[0].numbers)
        assertEquals(listOf(3, 11), result.rows[0].eurozahlen)
        assertEquals(listOf(2, 9, 18, 29, 44), result.rows[1].numbers)
        assertEquals(listOf(1, 12), result.rows[1].eurozahlen)
        assertEquals(listOf(7, 16, 25, 34, 46), result.rows[2].numbers)
        assertEquals(listOf(4, 8), result.rows[2].eurozahlen)
    }

    @Test
    fun `saved ticket helpers and explicit superzahl prize calculation work accurately`() {
        val ticket = SavedLottoTicket(
            id = "ticket-1",
            title = "Samstagsschein",
            gameType = LottoGameType.LOTTO_6AUS49.name,
            rows = listOf(
                SavedLottoRow(numbers = listOf(3, 12, 19, 28, 37, 45)),
                SavedLottoRow(numbers = listOf(3, 12, 5, 6, 7, 8))
            ),
            losnummer = "",
            superzahl = 7,
            drawSchedule = LottoDrawSchedule.MI_SA.name,
            weekLabel = "KW 50",
            durationWeeks = 2
        )

        assertEquals(LottoGameType.LOTTO_6AUS49, ticket.resolvedGameType())
        assertEquals(LottoDrawSchedule.MI_SA, ticket.resolvedSchedule())
        assertEquals(7, ticket.effectiveSuperzahl())

        val rows = ticket.toTicketRows()
        assertEquals(2, rows.size)

        val summary = LottoEvaluator.evaluate(
            rows = rows,
            losnummer = ticket.losnummer,
            draw = LottoDrawResult(winningNumbers = listOf(3, 12, 19, 28, 37, 45), superzahl = 7),
            gameType = ticket.resolvedGameType(),
            explicitTicketSuperzahl = ticket.effectiveSuperzahl()
        )

        assertEquals(7, summary.ticketSuperzahl)
        assertTrue(summary.superzahlMatched)
        assertEquals(1, summary.evaluations[0].gewinnklasse)
        assertEquals(9, summary.evaluations[1].gewinnklasse)
        assertEquals(1_000_006.0, summary.totalEstimatedWinEuros, 0.01)
        assertEquals("6,00 € (fest)", summary.evaluations[1].prizeInfo?.label)
        assertEquals(3, LottoDrawSchedule.optionsFor(LottoGameType.EUROJACKPOT).size)
    }

    @Test
    fun `evaluateSpiel77 and evaluateSuper6 match right-aligned digits accurately`() {
        val s77Gk7 = LottoEvaluator.evaluateSpiel77("4829107", "9999997")
        assertEquals(1, s77Gk7?.matchedRightDigits)
        assertEquals(7, s77Gk7?.gewinnklasse)
        assertEquals(5.0, s77Gk7?.prizeInfo?.estimatedEuros ?: 0.0, 0.01)

        val s77Gk4 = LottoEvaluator.evaluateSpiel77("4829107", "1119107")
        assertEquals(4, s77Gk4?.matchedRightDigits)
        assertEquals(4, s77Gk4?.gewinnklasse)
        assertEquals(777.0, s77Gk4?.prizeInfo?.estimatedEuros ?: 0.0, 0.01)

        val s77None = LottoEvaluator.evaluateSpiel77("4829107", "4829108")
        assertEquals(0, s77None?.matchedRightDigits)
        assertNull(s77None?.gewinnklasse)

        val s6Gk5 = LottoEvaluator.evaluateSuper6("4829107", "999907")
        assertEquals(2, s6Gk5?.matchedRightDigits)
        assertEquals(5, s6Gk5?.gewinnklasse)
        assertEquals(6.0, s6Gk5?.prizeInfo?.estimatedEuros ?: 0.0, 0.01)

        val s6Gk1 = LottoEvaluator.evaluateSuper6("4829107", "829107")
        assertEquals(6, s6Gk1?.matchedRightDigits)
        assertEquals(1, s6Gk1?.gewinnklasse)
        assertEquals(100_000.0, s6Gk1?.prizeInfo?.estimatedEuros ?: 0.0, 0.01)

        val combined = LottoEvaluator.evaluate(
            rows = listOf(LottoTicketRow(id = "r1", numbers = listOf(3, 12, 19, 28, 37, 45))),
            losnummer = "4829107",
            draw = LottoDrawResult(
                winningNumbers = listOf(3, 12, 5, 6, 7, 8),
                superzahl = 7,
                spiel77Number = "9998107",
                super6Number = "999907"
            ),
            gameType = LottoGameType.LOTTO_6AUS49,
            spiel77Enabled = true,
            super6Enabled = true
        )
        // 6aus49 GK 9 (6 EUR) + Spiel 77 3 digits GK 5 (77 EUR) + SUPER 6 2 digits GK 5 (6 EUR)
        assertTrue(combined.hasAnyWin)
        assertEquals(6.0, combined.mainWinEuros, 0.01)
        assertEquals(89.0, combined.totalEstimatedWinEuros, 0.01)
    }

    @Test
    fun `AnnualLottoBalance separates calendar years and Sachsen-Anhalt vs Eurojackpot`() {
        val entries = listOf(
            com.example.data.model.LottoWinEntry(
                id = "e1",
                ticketId = "t1",
                ticketTitle = "Samstagsschein",
                year = 2026,
                drawDateIso = "2026-06-13",
                category = com.example.data.model.LottoWinCategory.LOTTO_6AUS49,
                amountEuros = 22.50,
                gewinnklasse = 7
            ),
            com.example.data.model.LottoWinEntry(
                id = "e2",
                ticketId = "t1",
                ticketTitle = "Samstagsschein",
                year = 2026,
                drawDateIso = "2026-06-13",
                category = com.example.data.model.LottoWinCategory.SPIEL_77,
                amountEuros = 17.0,
                gewinnklasse = 6
            ),
            com.example.data.model.LottoWinEntry(
                id = "e3",
                ticketId = "t1",
                ticketTitle = "Samstagsschein",
                year = 2026,
                drawDateIso = "2026-06-13",
                category = com.example.data.model.LottoWinCategory.SUPER_6,
                amountEuros = 6.0,
                gewinnklasse = 5
            ),
            com.example.data.model.LottoWinEntry(
                id = "e4",
                ticketId = "t2",
                ticketTitle = "Freitag EJ",
                year = 2026,
                drawDateIso = "2026-06-12",
                category = com.example.data.model.LottoWinCategory.EUROJACKPOT,
                amountEuros = 18.0,
                gewinnklasse = 9
            ),
            com.example.data.model.LottoWinEntry(
                id = "e5",
                ticketId = "t1",
                ticketTitle = "Alter Schein",
                year = 2025,
                drawDateIso = "2025-12-27",
                category = com.example.data.model.LottoWinCategory.LOTTO_6AUS49,
                amountEuros = 50.0,
                gewinnklasse = 6
            )
        )

        val bal2026 = com.example.data.model.AnnualLottoBalance.computeForYear(2026, entries)
        assertEquals(2026, bal2026.year)
        assertEquals(45.50, bal2026.sachsenAnhaltEuros, 0.01)
        assertEquals(22.50, bal2026.lotto6aus49Euros, 0.01)
        assertEquals(17.0, bal2026.spiel77Euros, 0.01)
        assertEquals(6.0, bal2026.super6Euros, 0.01)
        assertEquals(18.0, bal2026.eurojackpotEuros, 0.01)
        assertEquals(63.50, bal2026.totalEuros, 0.01)
        assertEquals(4, bal2026.winCount)

        val bal2025 = com.example.data.model.AnnualLottoBalance.computeForYear(2025, entries)
        assertEquals(50.0, bal2025.totalEuros, 0.01)
        assertEquals(1, bal2025.winCount)

        val bal2027 = com.example.data.model.AnnualLottoBalance.computeForYear(2027, entries)
        assertEquals(0.0, bal2027.totalEuros, 0.01)
        assertEquals(0, bal2027.winCount)
    }

    @Test
    fun `LottoDateUtils and LocalBackupManager JSON roundtrip work accurately`() {
        assertEquals("2026-12-16", com.example.data.model.LottoDateUtils.parseGermanOrIsoToIso("16.12.2026"))
        assertEquals("2026-01-05", com.example.data.model.LottoDateUtils.parseGermanOrIsoToIso("5.1.2026"))
        assertEquals("16.12.2026", com.example.data.model.LottoDateUtils.isoToGermanDisplay("2026-12-16"))
        assertEquals(2026, com.example.data.model.LottoDateUtils.extractYear("16.12.2026"))
        assertEquals("SeitenWelt_Backup_2026-12-16.json", com.example.data.local.LocalBackupManager.defaultBackupFileName("2026-12-16"))

        val payload = com.example.data.local.SeitenWeltBackupPayload(
            exportedAtDate = "2026-12-16",
            bookmarks = listOf(
                com.example.data.model.Bookmark(
                    id = "b1",
                    title = "LOTTO Sachsen-Anhalt",
                    url = "https://www.lottosachsenanhalt.de"
                )
            ),
            lottoTickets = listOf(
                SavedLottoTicket(
                    id = "t1",
                    title = "Mein Schein",
                    rows = listOf(SavedLottoRow(numbers = listOf(1, 2, 3, 4, 5, 6))),
                    losnummer = "4829107",
                    spiel77Enabled = true,
                    super6Enabled = true,
                    stakeEuros = 4.95
                )
            ),
            annualWinEntries = listOf(
                com.example.data.model.LottoWinEntry(
                    id = "w1",
                    ticketId = "t1",
                    ticketTitle = "Mein Schein",
                    year = 2026,
                    drawDateIso = "2026-12-16",
                    category = com.example.data.model.LottoWinCategory.SPIEL_77,
                    amountEuros = 77.0,
                    gewinnklasse = 5
                )
            )
        )

        val json = com.example.data.local.LocalBackupManager.encodeBackupJson(payload)
        val parsed = com.example.data.local.LocalBackupManager.parseBackupJson(json)
        assertEquals(payload.bookmarks.size, parsed?.bookmarks?.size)
        assertEquals(payload.lottoTickets.first().spiel77Enabled, parsed?.lottoTickets?.first()?.spiel77Enabled)
        assertEquals(payload.annualWinEntries.first().amountEuros, parsed?.annualWinEntries?.first()?.amountEuros ?: 0.0, 0.01)
    }

    @Test
    fun `parseDrawDto parses valid 6aus49 and Eurojackpot draws and rejects incomplete payloads`() {
        val dto649 = LottoHessenDrawDto(
            datum = "12.12.2026",
            ziehung = "Samstag",
            superzahl = 3,
            zahl = listOf(25, 16, 4, 41, 24, 13)
        )
        val result649 = LottoDrawRepository.parseDrawDto(dto649, LottoGameType.LOTTO_6AUS49)
        assertTrue(result649.isSuccess)
        val fetched649 = result649.getOrThrow()
        assertEquals(listOf(4, 13, 16, 24, 25, 41), fetched649.drawResult.winningNumbers)
        assertEquals(3, fetched649.drawResult.superzahl)
        assertEquals("Samstag, 12.12.2026", fetched649.formattedSummaryLabel())

        val dtoEj = LottoHessenDrawDto(
            datum = "11.12.2026",
            ziehung = "Freitag",
            zahl = listOf(43, 22, 1, 27, 21),
            eurozahl = listOf(2, 1)
        )
        val resultEj = LottoDrawRepository.parseDrawDto(dtoEj, LottoGameType.EUROJACKPOT)
        assertTrue(resultEj.isSuccess)
        val fetchedEj = resultEj.getOrThrow()
        assertEquals(listOf(1, 21, 22, 27, 43), fetchedEj.drawResult.winningNumbers)
        assertEquals(listOf(1, 2), fetchedEj.drawResult.winningEurozahlen)
        assertEquals("Freitag, 11.12.2026", fetchedEj.formattedSummaryLabel())

        val incomplete649 = LottoHessenDrawDto(
            datum = "12.12.2026",
            ziehung = "Samstag",
            zahl = listOf(4, 13, 16, 24, 25)
        )
        assertTrue(LottoDrawRepository.parseDrawDto(incomplete649, LottoGameType.LOTTO_6AUS49).isFailure)

        val incompleteEj = LottoHessenDrawDto(
            datum = "11.12.2026",
            ziehung = "Freitag",
            zahl = listOf(1, 21, 22, 27, 43),
            eurozahl = listOf(1)
        )
        assertTrue(LottoDrawRepository.parseDrawDto(incompleteEj, LottoGameType.EUROJACKPOT).isFailure)
    }
}
