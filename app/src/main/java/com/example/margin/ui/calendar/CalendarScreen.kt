package com.example.margin.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.margin.domain.format.DateFormatter
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.ReminderItem
import com.example.margin.domain.model.TransactionItem
import com.example.margin.ui.components.EmptyStateCard
import com.example.margin.ui.components.LegendDot
import com.example.margin.ui.components.MarginCard
import com.example.margin.ui.components.RecordReminderAsTransactionDialog
import com.example.margin.ui.components.TransactionRow
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.tabular
import java.time.DayOfWeek
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onSelectTransaction: (TransactionItem) -> Unit,
    onAddTransactionForDate: (java.time.LocalDate) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    var showMonthYearPicker by remember { mutableStateOf(false) }
    var reminderToComplete by remember { mutableStateOf<ReminderItem?>(null) }

    val daysInMonth = state.currentMonth.lengthOfMonth()
    val firstDayOfWeekIndex = (state.currentMonth.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val totalCells = ((firstDayOfWeekIndex + daysInMonth + 6) / 7) * 7
    val rows = totalCells / 7

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 14.dp,
            bottom = 128.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Month/year navigation + Today button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showMonthYearPicker = true }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = DateFormatter.formatMonthYear(state.currentMonth),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Choose month and year",
                        tint = colors.textSecondary,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.selectedDate != state.today || state.currentMonth != YearMonth.from(state.today)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.primary.copy(alpha = 0.16f))
                                .clickable(onClick = viewModel::jumpToToday)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primary,
                            )
                        }
                    }
                    IconButton(onClick = viewModel::previousMonth) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = colors.textPrimary)
                    }
                    IconButton(onClick = viewModel::nextMonth) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = colors.textPrimary)
                    }
                }
            }
        }

        // Full comfortable monthly grid
        item {
            MarginCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DayOfWeek.entries.forEach { dow ->
                            Text(
                                text = dow.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - firstDayOfWeekIndex + 1
                                if (dayNum in 1..daysInMonth) {
                                    val cellDate = state.currentMonth.atDay(dayNum)
                                    val isToday = cellDate == state.today
                                    val isSelected = cellDate == state.selectedDate
                                    val markers = state.markersByDate[cellDate]

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.92f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                when {
                                                    isSelected -> colors.primary.copy(alpha = 0.22f)
                                                    isToday -> colors.surfaceElevated
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .border(
                                                width = if (isSelected) 1.5.dp else if (isToday) 1.dp else 0.dp,
                                                color = when {
                                                    isSelected -> colors.primary
                                                    isToday -> colors.secondary.copy(alpha = 0.7f)
                                                    else -> Color.Transparent
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                            )
                                            .clickable { viewModel.selectDate(cellDate) }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.titleMedium.tabular().copy(
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (isSelected) colors.primary else colors.textPrimary,
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.height(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                if (markers?.hasIncome == true) {
                                                    Box(Modifier.size(5.dp).clip(CircleShape).background(colors.income))
                                                }
                                                if (markers?.hasExpense == true) {
                                                    Box(Modifier.size(5.dp).clip(CircleShape).background(colors.coral))
                                                }
                                                if (markers?.hasReminder == true) {
                                                    Box(
                                                        Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .border(1.5.dp, colors.secondary, CircleShape)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(0.92f))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        LegendDot(color = colors.income, label = "Income")
                        LegendDot(color = colors.coral, label = "Expense")
                        LegendDot(color = colors.secondary, label = "Reminder")
                    }
                }
            }
        }

        // Daily summary & activity for selected date
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = DateFormatter.formatDayHeader(state.selectedDate, state.today),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.primary.copy(alpha = 0.14f))
                            .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .clickable { onAddTransactionForDate(state.selectedDate) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Add for day",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                        )
                    }
                }

                MarginCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DayStatColumn(
                            label = "Income",
                            amount = MoneyFormatter.format(state.selectedDayIncomeMinor, state.preferences.currencyCode, masked = state.preferences.hideBalances),
                            color = colors.income,
                            modifier = Modifier.weight(1f),
                        )
                        DayStatColumn(
                            label = "Expense",
                            amount = MoneyFormatter.format(state.selectedDayExpenseMinor, state.preferences.currencyCode, masked = state.preferences.hideBalances),
                            color = colors.expense,
                            modifier = Modifier.weight(1f),
                        )
                        DayStatColumn(
                            label = "Net",
                            amount = MoneyFormatter.format(state.selectedDayNetMinor, state.preferences.currencyCode, showPlusSign = true, masked = state.preferences.hideBalances),
                            color = if (state.selectedDayNetMinor < 0L) colors.coral else colors.primary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        if (state.selectedDayPaymentsDue.isNotEmpty()) {
            item {
                MarginCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Payments due", style = MaterialTheme.typography.titleMedium, color = colors.secondary)
                        state.selectedDayPaymentsDue.forEach { reminder ->
                            CalendarReminderRow(
                                reminder = reminder,
                                currencyCode = state.preferences.currencyCode,
                                hideBalances = state.preferences.hideBalances,
                                onCompleteClick = { reminderToComplete = reminder },
                            )
                        }
                    }
                }
            }
        }

        if (state.selectedDayExpectedRepayments.isNotEmpty()) {
            item {
                MarginCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Expected repayments", style = MaterialTheme.typography.titleMedium, color = colors.income)
                        state.selectedDayExpectedRepayments.forEach { reminder ->
                            CalendarReminderRow(
                                reminder = reminder,
                                currencyCode = state.preferences.currencyCode,
                                hideBalances = state.preferences.hideBalances,
                                onCompleteClick = { reminderToComplete = reminder },
                            )
                        }
                    }
                }
            }
        }

        if (state.selectedDayTransactions.isEmpty() &&
            state.selectedDayPaymentsDue.isEmpty() &&
            state.selectedDayExpectedRepayments.isEmpty()
        ) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CalendarToday,
                    title = "Quiet day",
                    subtitle = "No transactions or reminders scheduled for ${DateFormatter.format(state.selectedDate, state.preferences.dateFormat)}.",
                    actionLabel = "Add transaction",
                    onAction = { onAddTransactionForDate(state.selectedDate) },
                )
            }
        } else if (state.selectedDayTransactions.isNotEmpty()) {
            item {
                MarginCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Transactions", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        state.selectedDayTransactions.forEach { tx ->
                            TransactionRow(
                                transaction = tx,
                                currencyCode = state.preferences.currencyCode,
                                dateFormat = state.preferences.dateFormat,
                                hideBalances = state.preferences.hideBalances,
                                showDate = false,
                                onClick = { onSelectTransaction(tx) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMonthYearPicker) {
        MonthYearJumpDialog(
            initialMonth = state.currentMonth,
            onDismiss = { showMonthYearPicker = false },
            onSelect = { ym ->
                viewModel.jumpToMonth(ym)
                showMonthYearPicker = false
            },
        )
    }

    reminderToComplete?.let { reminder ->
        RecordReminderAsTransactionDialog(
            reminder = reminder,
            activeWallets = state.activeWallets,
            currencyCode = state.preferences.currencyCode,
            onDismiss = { reminderToComplete = null },
            onConfirm = { recordTx, walletId ->
                viewModel.completeReminder(reminder.id, recordTx, walletId)
                reminderToComplete = null
            },
        )
    }
}

@Composable
private fun DayStatColumn(
    label: String,
    amount: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MarginThemeTokens.colors.textSecondary)
        Text(amount, style = MaterialTheme.typography.titleMedium.tabular(), color = color)
    }
}

@Composable
private fun CalendarReminderRow(
    reminder: ReminderItem,
    currencyCode: String,
    hideBalances: Boolean,
    onCompleteClick: () -> Unit,
) {
    val colors = MarginThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(reminder.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(
                text = MoneyFormatter.format(reminder.amountMinor, currencyCode, masked = hideBalances),
                style = MaterialTheme.typography.bodyMedium.tabular(),
                color = colors.textSecondary,
            )
        }
        Text(
            text = reminder.actionButtonLabel,
            style = MaterialTheme.typography.labelMedium,
            color = colors.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colors.primary.copy(alpha = 0.14f))
                .clickable(onClick = onCompleteClick)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthYearJumpDialog(
    initialMonth: YearMonth,
    onDismiss: () -> Unit,
    onSelect: (YearMonth) -> Unit,
) {
    val colors = MarginThemeTokens.colors
    var year by remember(initialMonth) { mutableIntStateOf(initialMonth.year) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { year -= 1 }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous year", tint = colors.textPrimary)
                }
                Text(year.toString(), style = MaterialTheme.typography.titleLarge.tabular(), color = colors.textPrimary)
                IconButton(onClick = { year += 1 }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next year", tint = colors.textPrimary)
                }
            }
        },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Month.entries.forEach { m ->
                    val ym = YearMonth.of(year, m)
                    val selected = ym == initialMonth
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                            .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(12.dp))
                            .clickable { onSelect(ym) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = m.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.primary else colors.textPrimary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = colors.textSecondary)
            }
        },
    )
}
