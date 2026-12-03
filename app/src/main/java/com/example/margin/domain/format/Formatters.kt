package com.example.margin.domain.format

import com.example.margin.domain.model.CurrencyOption
import com.example.margin.domain.model.DateFormatOption
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object MoneyFormatter {
    private val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    fun format(
        amountMinor: Long,
        currencyCode: String = "MWK",
        showPlusSign: Boolean = false,
        showNegativeSign: Boolean = true,
        masked: Boolean = false,
    ): String {
        val currency = CurrencyOption.fromCode(currencyCode)
        if (masked) {
            return "${currency.symbol} ••••••"
        }

        val absMinor = abs(amountMinor)
        val whole = absMinor / 100L
        val cents = absMinor % 100L

        val pattern = if (cents == 0L) "#,##0" else "#,##0.00"
        val decimalFormat = DecimalFormat(pattern, symbols)
        val numericValue = if (cents == 0L) {
            decimalFormat.format(whole)
        } else {
            decimalFormat.format(absMinor / 100.0)
        }

        val prefix = when {
            amountMinor < 0L && showNegativeSign -> "-"
            amountMinor > 0L && showPlusSign -> "+"
            else -> ""
        }

        return if (currency.symbol.length > 1) {
            "$prefix${currency.symbol} $numericValue"
        } else {
            "$prefix${currency.symbol}$numericValue"
        }
    }

    fun formatCompact(
        amountMinor: Long,
        currencyCode: String = "MWK",
        masked: Boolean = false,
    ): String {
        val currency = CurrencyOption.fromCode(currencyCode)
        if (masked) return "${currency.symbol} •••"

        val absVal = abs(amountMinor) / 100.0
        val sign = if (amountMinor < 0L) "-" else ""
        val formatted = when {
            absVal >= 1_000_000 -> String.format(Locale.US, "%.1fM", absVal / 1_000_000.0).removeSuffix(".0")
            absVal >= 1_000 -> String.format(Locale.US, "%.1fK", absVal / 1_000.0).removeSuffix(".0")
            else -> DecimalFormat("#,##0", symbols).format(absVal)
        }
        return if (currency.symbol.length > 1) {
            "$sign${currency.symbol} $formatted"
        } else {
            "$sign${currency.symbol}$formatted"
        }
    }

    fun parseInputToMinor(raw: String): Long {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty() || cleaned == ".") return 0L
        val parts = cleaned.split('.')
        val whole = parts[0].toLongOrNull() ?: 0L
        val fracStr = parts.getOrNull(1).orEmpty().padEnd(2, '0').take(2)
        val frac = fracStr.toLongOrNull() ?: 0L
        return (whole * 100L) + frac
    }

    fun minorToEditableString(amountMinor: Long): String {
        val absMinor = abs(amountMinor)
        val whole = absMinor / 100L
        val cents = absMinor % 100L
        return if (cents == 0L) {
            whole.toString()
        } else {
            "$whole.${cents.toString().padStart(2, '0')}"
        }
    }
}

object DateFormatter {
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())
    private val dayHeaderFormatter = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.getDefault())
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

    fun format(date: LocalDate, option: DateFormatOption): String {
        return date.format(DateTimeFormatter.ofPattern(option.pattern, Locale.getDefault()))
    }

    fun formatRelative(
        date: LocalDate,
        option: DateFormatOption,
        today: LocalDate = LocalDate.now(),
    ): String {
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            today.plusDays(1) -> "Tomorrow"
            else -> format(date, option)
        }
    }

    fun formatDayHeader(date: LocalDate, today: LocalDate = LocalDate.now()): String {
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            today.plusDays(1) -> "Tomorrow"
            else -> date.format(dayHeaderFormatter)
        }
    }

    fun formatMonthYear(yearMonth: YearMonth): String = yearMonth.format(monthYearFormatter)

    fun formatShortMonth(yearMonth: YearMonth): String = yearMonth.format(shortMonthFormatter)

    fun formatTime(time: LocalTime): String = time.format(timeFormatter)
}
