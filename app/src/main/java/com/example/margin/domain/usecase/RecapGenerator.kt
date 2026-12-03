package com.example.margin.domain.usecase

import com.example.margin.domain.format.DateFormatter
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.CategorySpend
import com.example.margin.domain.model.MonthlyCashFlow
import com.example.margin.domain.model.RecapSummary
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

object RecapGenerator {

    /**
     * Live rule: Show the compact Margin Recap card on the last day of the month
     * (covering the ending month) and on the 1st of the month (covering the just-ended month).
     */
    fun activeHomeRecapMonth(today: LocalDate = LocalDate.now()): YearMonth? {
        val lastDayOfMonth = today.lengthOfMonth()
        return when (today.dayOfMonth) {
            1 -> YearMonth.from(today).minusMonths(1)
            lastDayOfMonth -> YearMonth.from(today)
            else -> null
        }
    }

    fun buildRecap(
        targetMonth: YearMonth,
        monthlyCashFlows: List<MonthlyCashFlow>,
        categorySpends: List<CategorySpend>,
        totalBudgetMinor: Long,
        currencyCode: String,
    ): RecapSummary {
        val currentFlow = monthlyCashFlows.firstOrNull { it.yearMonth == targetMonth }
            ?: MonthlyCashFlow(targetMonth, 0L, 0L)
        val prevMonthFlow = monthlyCashFlows.firstOrNull { it.yearMonth == targetMonth.minusMonths(1) }

        val priorThreeMonths = (1L..3L).mapNotNull { offset ->
            val ym = targetMonth.minusMonths(offset)
            monthlyCashFlows.firstOrNull { it.yearMonth == ym }
        }.filter { it.expenseMinor > 0L || it.incomeMinor > 0L }

        val threeMonthAvgExpense = if (priorThreeMonths.isNotEmpty()) {
            priorThreeMonths.map { it.expenseMinor }.average().toLong()
        } else {
            null
        }

        val pctVsPrevMonth = prevMonthFlow
            ?.takeIf { it.expenseMinor > 0L }
            ?.let { ((currentFlow.expenseMinor - it.expenseMinor).toDouble() / it.expenseMinor.toDouble()) * 100.0 }

        val pctVsThreeMonth = threeMonthAvgExpense
            ?.takeIf { it > 0L }
            ?.let { ((currentFlow.expenseMinor - it).toDouble() / it.toDouble()) * 100.0 }

        val fourMonthTrend = (3L downTo 0L).map { offset ->
            val ym = targetMonth.minusMonths(offset)
            monthlyCashFlows.firstOrNull { it.yearMonth == ym } ?: MonthlyCashFlow(ym, 0L, 0L)
        }

        val topCategory = categorySpends.maxByOrNull { it.spentMinor }

        val budgetAdherenceSummary = when {
            totalBudgetMinor <= 0L -> "No monthly budgets were set for ${DateFormatter.formatMonthYear(targetMonth)}."
            currentFlow.expenseMinor <= totalBudgetMinor -> {
                val pct = ((currentFlow.expenseMinor.toDouble() / totalBudgetMinor.toDouble()) * 100.0).roundToInt()
                val remaining = totalBudgetMinor - currentFlow.expenseMinor
                "You used $pct% of your budget, leaving ${MoneyFormatter.format(remaining, currencyCode)} unspent."
            }
            else -> {
                val over = currentFlow.expenseMinor - totalBudgetMinor
                "Spending went ${MoneyFormatter.format(over, currencyCode)} above your planned monthly budget."
            }
        }

        val shortInsight = buildHonestInsight(
            currentFlow = currentFlow,
            prevMonthFlow = prevMonthFlow,
            pctVsThreeMonth = pctVsThreeMonth,
            topCategory = topCategory,
            categorySpends = categorySpends,
            currencyCode = currencyCode,
        )

        val notableChanges = buildNotableChanges(
            currentFlow = currentFlow,
            prevMonthFlow = prevMonthFlow,
            pctVsThreeMonth = pctVsThreeMonth,
            categorySpends = categorySpends,
            totalBudgetMinor = totalBudgetMinor,
            currencyCode = currencyCode,
        )

        return RecapSummary(
            yearMonth = targetMonth,
            totalIncomeMinor = currentFlow.incomeMinor,
            totalExpenseMinor = currentFlow.expenseMinor,
            netCashFlowMinor = currentFlow.netMinor,
            previousMonthExpenseMinor = prevMonthFlow?.expenseMinor,
            previousMonthIncomeMinor = prevMonthFlow?.incomeMinor,
            threeMonthAvgExpenseMinor = threeMonthAvgExpense,
            pctChangeVsPrevMonth = pctVsPrevMonth,
            pctChangeVsThreeMonthAvg = pctVsThreeMonth,
            categorySpends = categorySpends,
            topCategory = topCategory,
            fourMonthTrend = fourMonthTrend,
            totalBudgetMinor = totalBudgetMinor,
            budgetAdherenceSummary = budgetAdherenceSummary,
            shortInsight = shortInsight,
            notableChanges = notableChanges,
        )
    }

    private fun buildHonestInsight(
        currentFlow: MonthlyCashFlow,
        prevMonthFlow: MonthlyCashFlow?,
        pctVsThreeMonth: Double?,
        topCategory: CategorySpend?,
        categorySpends: List<CategorySpend>,
        currencyCode: String,
    ): String {
        val incomeDroppedSignificantly = prevMonthFlow != null &&
            prevMonthFlow.incomeMinor > 0L &&
            currentFlow.incomeMinor < (prevMonthFlow.incomeMinor * 0.85).toLong()

        val netWorsened = prevMonthFlow != null && currentFlow.netMinor < prevMonthFlow.netMinor

        if (pctVsThreeMonth != null) {
            val rounded = abs(pctVsThreeMonth).roundToInt()
            if (pctVsThreeMonth <= -5.0) {
                return if (incomeDroppedSignificantly || (currentFlow.netMinor < 0L && netWorsened)) {
                    "Spending fell $rounded% vs your 3-month average, though lower income kept net cash flow tighter."
                } else {
                    "Your spending decreased $rounded% vs your 3-month average."
                }
            } else if (pctVsThreeMonth >= 5.0) {
                val driver = categorySpends
                    .filter { it.previousMonthMinor > 0L && it.spentMinor > it.previousMonthMinor }
                    .maxByOrNull { it.spentMinor - it.previousMonthMinor }
                return if (driver != null) {
                    val catRise = (((driver.spentMinor - driver.previousMonthMinor).toDouble() / driver.previousMonthMinor) * 100.0).roundToInt()
                    "Spending rose $rounded% vs your 3-month average, led by ${driver.categoryName} (+$catRise%)."
                } else {
                    "Your spending rose $rounded% vs your 3-month average."
                }
            }
        }

        if (topCategory != null && currentFlow.expenseMinor > 0L) {
            val share = (topCategory.shareOfExpense * 100f).roundToInt()
            return "${topCategory.categoryName} accounted for $share% of your spending (${MoneyFormatter.format(topCategory.spentMinor, currencyCode)})."
        }

        return if (currentFlow.netMinor >= 0L) {
            "You ended the month with a net positive balance of ${MoneyFormatter.format(currentFlow.netMinor, currencyCode)}."
        } else {
            "Expenses exceeded income by ${MoneyFormatter.format(abs(currentFlow.netMinor), currencyCode)} this month."
        }
    }

    private fun buildNotableChanges(
        currentFlow: MonthlyCashFlow,
        prevMonthFlow: MonthlyCashFlow?,
        pctVsThreeMonth: Double?,
        categorySpends: List<CategorySpend>,
        totalBudgetMinor: Long,
        currencyCode: String,
    ): List<String> {
        val items = mutableListOf<String>()

        if (currentFlow.incomeMinor > 0L || currentFlow.expenseMinor > 0L) {
            val netText = if (currentFlow.netMinor >= 0L) {
                "Net cash flow was +${MoneyFormatter.format(currentFlow.netMinor, currencyCode)}."
            } else {
                "Outflows exceeded income by ${MoneyFormatter.format(abs(currentFlow.netMinor), currencyCode)}."
            }
            items.add(netText)
        }

        if (prevMonthFlow != null && prevMonthFlow.expenseMinor > 0L) {
            val delta = currentFlow.expenseMinor - prevMonthFlow.expenseMinor
            val pct = ((abs(delta).toDouble() / prevMonthFlow.expenseMinor.toDouble()) * 100.0).roundToInt()
            if (pct >= 3) {
                val dir = if (delta > 0) "increased" else "decreased"
                items.add("Total spending $dir $pct% compared to ${DateFormatter.formatShortMonth(prevMonthFlow.yearMonth)}.")
            }
        }

        if (pctVsThreeMonth != null && abs(pctVsThreeMonth).roundToInt() >= 3) {
            val dir = if (pctVsThreeMonth > 0) "above" else "below"
            items.add("Monthly outflow sits ${abs(pctVsThreeMonth).roundToInt()}% $dir your prior 3-month average.")
        }

        val biggestCategoryShift = categorySpends
            .filter { it.previousMonthMinor > 0L }
            .maxByOrNull { abs(it.spentMinor - it.previousMonthMinor) }
        if (biggestCategoryShift != null) {
            val diff = biggestCategoryShift.spentMinor - biggestCategoryShift.previousMonthMinor
            val pct = ((abs(diff).toDouble() / biggestCategoryShift.previousMonthMinor.toDouble()) * 100.0).roundToInt()
            if (pct >= 5) {
                val verb = if (diff > 0) "rose" else "dropped"
                items.add("${biggestCategoryShift.categoryName} $verb $pct% this month.")
            }
        }

        if (totalBudgetMinor > 0L) {
            if (currentFlow.expenseMinor > totalBudgetMinor) {
                items.add("Overall monthly spending finished above your budget target.")
            } else {
                items.add("Overall spending stayed within your monthly budget.")
            }
        }

        return items.ifEmpty {
            listOf("Keep tracking transactions across months to unlock deeper trend comparisons.")
        }
    }
}
