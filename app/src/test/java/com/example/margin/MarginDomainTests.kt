package com.example.margin

import com.example.margin.data.repository.AppUpdateRepository
import com.example.margin.data.repository.CsvExportRepository
import com.example.margin.domain.security.PinHasher
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.CategorySpend
import com.example.margin.domain.model.MonthlyCashFlow
import com.example.margin.domain.model.RecurrenceType
import com.example.margin.domain.model.TransactionItem
import com.example.margin.domain.model.TransactionType
import com.example.margin.domain.model.UserPreferences
import com.example.margin.domain.usecase.RecapGenerator
import com.example.margin.domain.usecase.RecurrenceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MarginDomainTests {

    @Test
    fun `money formatter formats MWK whole and fractional minor units`() {
        assertEquals("MWK 150,000", MoneyFormatter.format(150_000_00L, "MWK"))
        assertEquals("MWK 18,500.50", MoneyFormatter.format(18_500_50L, "MWK"))
        assertEquals("+MWK 5,000", MoneyFormatter.format(5_000_00L, "MWK", showPlusSign = true))
        assertEquals("-MWK 5,000", MoneyFormatter.format(-5_000_00L, "MWK"))
        assertEquals("MWK ••••••", MoneyFormatter.format(150_000_00L, "MWK", masked = true))
    }

    @Test
    fun `money parser handles decimals cleanly`() {
        assertEquals(32_000_00L, MoneyFormatter.parseInputToMinor("32000"))
        assertEquals(18_500_50L, MoneyFormatter.parseInputToMinor("18500.5"))
        assertEquals(0L, MoneyFormatter.parseInputToMinor(""))
    }

    @Test
    fun `recurrence calculator advances dates and respects end date`() {
        val jan31 = LocalDate.of(2026, 1, 31)
        assertEquals(
            LocalDate.of(2026, 2, 28),
            RecurrenceCalculator.nextDueDate(jan31, RecurrenceType.MONTHLY, null, null),
        )
        assertNull(
            RecurrenceCalculator.nextDueDate(
                jan31,
                RecurrenceType.MONTHLY,
                null,
                LocalDate.of(2026, 2, 15),
            )
        )
        assertEquals(
            LocalDate.of(2026, 2, 10),
            RecurrenceCalculator.nextDueDate(jan31, RecurrenceType.CUSTOM, 10, null),
        )
    }

    @Test
    fun `recap home visibility only triggers on last day or first day of month`() {
        assertEquals(YearMonth.of(2026, 11), RecapGenerator.activeHomeRecapMonth(LocalDate.of(2026, 11, 30)))
        assertEquals(YearMonth.of(2026, 11), RecapGenerator.activeHomeRecapMonth(LocalDate.of(2026, 12, 1)))
        assertNull(RecapGenerator.activeHomeRecapMonth(LocalDate.of(2026, 12, 3)))
    }

    @Test
    fun `recap insight avoids celebrating lower spending when income dropped sharply`() {
        val target = YearMonth.of(2026, 11)
        val flows = listOf(
            MonthlyCashFlow(target.minusMonths(3), 500_000_00L, 400_000_00L),
            MonthlyCashFlow(target.minusMonths(2), 500_000_00L, 400_000_00L),
            MonthlyCashFlow(target.minusMonths(1), 500_000_00L, 400_000_00L),
            MonthlyCashFlow(target, 200_000_00L, 300_000_00L),
        )
        val recap = RecapGenerator.buildRecap(
            targetMonth = target,
            monthlyCashFlows = flows,
            categorySpends = listOf(
                CategorySpend(1L, "Food", "restaurant", 0xFF9DB8A3, 300_000_00L, 1f, 350_000_00L)
            ),
            totalBudgetMinor = 350_000_00L,
            currencyCode = "MWK",
        )
        assertTrue(recap.shortInsight.contains("lower income", ignoreCase = true))
        assertFalse(recap.shortInsight.contains("great", ignoreCase = true))
    }

    @Test
    fun `csv exporter escapes commas and quotes properly`() {
        val txs = listOf(
            TransactionItem(
                id = 1L,
                type = TransactionType.EXPENSE,
                amountMinor = 32_000_00L,
                walletId = 1L,
                walletName = "Cash",
                toWalletId = null,
                toWalletName = null,
                categoryId = 1L,
                categoryName = "Food",
                categoryIconKey = "restaurant",
                categoryColorHex = 0xFF9DB8A3,
                description = "Groceries, \"market\"",
                date = LocalDate.of(2026, 12, 3),
                createdAtEpochMs = 0L,
            )
        )
        val csv = CsvExportRepository.formatTransactionsAsCsv(txs, "MWK")
        assertTrue(csv.contains("\"Groceries, \"\"market\"\"\""))
    }

    @Test
    fun `app update semver comparison detects newer releases accurately`() {
        assertTrue(AppUpdateRepository.isNewerVersion("v1.0.2", "1.0.1"))
        assertTrue(AppUpdateRepository.isNewerVersion("v1.1.0", "1.0.9"))
        assertTrue(AppUpdateRepository.isNewerVersion("v2.0.0", "1.9.9"))
        assertFalse(AppUpdateRepository.isNewerVersion("v1.0.1", "1.0.1"))
        assertFalse(AppUpdateRepository.isNewerVersion("v1.0.0", "1.0.1"))
    }

    @Test
    fun `pin hasher creates salted hash and verifies correctly`() {
        val hash = PinHasher.hashPin("4821")
        assertTrue(PinHasher.verifyPin("4821", hash))
        assertFalse(PinHasher.verifyPin("0000", hash))
        assertFalse(PinHasher.verifyPin("4821", null))
    }

    @Test
    fun `major update detection and 24 hour cooldown work as expected`() {
        assertTrue(AppUpdateRepository.detectMajorUpdate("v2.0.0", "1.0.3", "", ""))
        assertTrue(AppUpdateRepository.detectMajorUpdate("v1.2.0", "1.0.3", "", "<!-- major -->\nNew redesign"))
        assertTrue(AppUpdateRepository.detectMajorUpdate("v1.2.0", "1.0.3", "[MAJOR] Margin", ""))
        assertFalse(AppUpdateRepository.detectMajorUpdate("v1.0.4", "1.0.3", "Bug fixes", "Small tweaks"))

        val now = 1_700_000_000_000L
        val prefs = UserPreferences(
            dismissedMajorTag = "v2.0.0",
            dismissedMajorAtMs = now - (12L * 60L * 60L * 1000L),
        )
        assertFalse(prefs.shouldShowMajorUpdate("v2.0.0", now))
        assertTrue(prefs.shouldShowMajorUpdate("v2.0.0", now + (13L * 60L * 60L * 1000L)))
        assertTrue(prefs.shouldShowMajorUpdate("v2.1.0", now))
    }
}
