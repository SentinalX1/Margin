package com.example.margin.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.margin.domain.format.DateFormatter
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.ReminderItem
import com.example.margin.domain.model.TransactionItem
import com.example.margin.ui.components.CompactProgressRing
import com.example.margin.ui.components.EmptyStateCard
import com.example.margin.ui.components.MarginCard
import com.example.margin.ui.components.MarginProgressBar
import com.example.margin.ui.components.RecordReminderAsTransactionDialog
import com.example.margin.ui.components.SectionHeader
import com.example.margin.ui.components.TransactionRow
import com.example.margin.ui.components.WalletTrackingCard
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.tabular
import java.time.LocalTime
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenDrawer: () -> Unit,
    onOpenWalletDetail: (Long) -> Unit,
    onOpenWalletsTab: () -> Unit,
    onOpenRecap: (YearMonth) -> Unit,
    onOpenReports: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenActivityTab: () -> Unit,
    onOpenBudgetsTab: () -> Unit,
    onSelectTransaction: (TransactionItem) -> Unit,
    onOpenAddTransaction: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    var reminderPendingCompletion by remember { mutableStateOf<ReminderItem?>(null) }

    val greeting = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 14.dp,
            bottom = 136.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // 1. Greeting + Today's date + Profile/Menu icon
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val cleanName = state.preferences.userName.trim()
                    val fullGreeting = if (cleanName.length >= 2) "$greeting, $cleanName" else greeting
                    Text(
                        text = fullGreeting,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = DateFormatter.format(state.today, state.preferences.dateFormat),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.divider, CircleShape)
                        .clickable(onClick = onOpenDrawer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Open menu",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // 2. Total balance across all wallets + privacy eye icon
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = MoneyFormatter.format(
                            amountMinor = state.totalBalanceMinor,
                            currencyCode = state.preferences.currencyCode,
                            masked = state.preferences.hideBalances,
                        ),
                        style = MaterialTheme.typography.displayLarge.tabular(),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    IconButton(
                        onClick = { viewModel.toggleHideBalances() },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (state.preferences.hideBalances) {
                                Icons.Rounded.VisibilityOff
                            } else {
                                Icons.Rounded.Visibility
                            },
                            contentDescription = if (state.preferences.hideBalances) "Reveal balances" else "Hide balances",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Across all wallets",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    if (state.preferences.hideBalances) {
                        Text(
                            text = "Hidden",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.primary.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        // 3. Horizontally swipeable wallet cards
        item {
            if (state.activeWallets.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Add your first wallet",
                    subtitle = "Track Cash, Bank, Mobile money, or Savings manually in Margin.",
                    actionLabel = "Set up wallet",
                    onAction = onOpenWalletsTab,
                )
            } else {
                val pagerState = rememberPagerState(pageCount = { state.activeWallets.size })
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalPager(
                        state = pagerState,
                        pageSpacing = 12.dp,
                        contentPadding = PaddingValues(end = if (state.activeWallets.size > 1) 28.dp else 0.dp),
                    ) { page ->
                        state.activeWallets.getOrNull(page)?.let { wallet ->
                            WalletTrackingCard(
                                wallet = wallet,
                                currencyCode = state.preferences.currencyCode,
                                hideBalances = state.preferences.hideBalances,
                                onClick = { onOpenWalletDetail(wallet.id) },
                                compact = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (state.activeWallets.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            repeat(state.activeWallets.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(if (active) 18.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (active) colors.primary else colors.divider),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Monthly overview: income, expenses, remaining budget + progress ring
        item {
            val overview = state.monthlyOverview
            val hasBudget = overview.totalBudgetMinor > 0L
            val ratio = overview.budgetRatioUsed
            val ringColor = when {
                !hasBudget -> colors.primary
                ratio > 1f -> colors.coral
                ratio >= 0.8f -> colors.warning
                else -> colors.primary
            }

            MarginCard(onClick = onOpenBudgetsTab) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = DateFormatter.formatMonthYear(overview.yearMonth),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CompactProgressRing(
                                progress = if (hasBudget) ratio else {
                                    if (overview.incomeMinor > 0L) (overview.expenseMinor.toFloat() / overview.incomeMinor.toFloat()) else 0f
                                },
                                size = 24.dp,
                                strokeWidth = 3.5.dp,
                                indicatorColor = ringColor,
                            )
                            Text(
                                text = if (hasBudget) "${(ratio * 100).roundToInt()}% of budget" else "No budget set",
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = colors.textSecondary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OverviewStat(
                            label = "Income",
                            dotColor = colors.income,
                            value = MoneyFormatter.formatCompact(
                                overview.incomeMinor,
                                state.preferences.currencyCode,
                                state.preferences.hideBalances,
                            ),
                            valueColor = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(colors.divider),
                        )
                        OverviewStat(
                            label = "Expenses",
                            dotColor = colors.coral,
                            value = MoneyFormatter.formatCompact(
                                overview.expenseMinor,
                                state.preferences.currencyCode,
                                state.preferences.hideBalances,
                            ),
                            valueColor = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(colors.divider),
                        )
                        OverviewStat(
                            label = if (hasBudget) "Remaining" else "Net",
                            dotColor = if (hasBudget && overview.remainingBudgetMinor < 0L) colors.coral else colors.primary,
                            value = MoneyFormatter.formatCompact(
                                if (hasBudget) overview.remainingBudgetMinor else overview.netMinor,
                                state.preferences.currencyCode,
                                state.preferences.hideBalances,
                            ),
                            valueColor = when {
                                hasBudget && overview.remainingBudgetMinor < 0L -> colors.coral
                                !hasBudget && overview.netMinor < 0L -> colors.coral
                                else -> colors.textPrimary
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // 5. Compact Margin Recap card (only shown on last day & 1st of month when data exists)
        state.recapCard?.let { recap ->
            item {
                val monthName = recap.yearMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    colors.surface,
                                    colors.primary.copy(alpha = 0.14f),
                                )
                            )
                        )
                        .border(1.dp, colors.secondary.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                        .padding(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Margin Recap",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.secondary,
                            )
                        }
                        Text(
                            text = "Your $monthName recap is ready. Let's see how your money moved this month.",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Column {
                                Text("Spending", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                Text(
                                    text = MoneyFormatter.format(
                                        recap.totalExpenseMinor,
                                        state.preferences.currencyCode,
                                        masked = state.preferences.hideBalances,
                                    ),
                                    style = MaterialTheme.typography.titleMedium.tabular(),
                                    color = colors.textPrimary,
                                )
                            }
                            recap.pctChangeVsThreeMonthAvg?.let { pct ->
                                Column {
                                    Text("Vs 3-mo avg", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    val sign = if (pct > 0) "+" else "-"
                                    Text(
                                        text = "$sign${abs(pct).roundToInt()}%",
                                        style = MaterialTheme.typography.titleMedium.tabular(),
                                        color = if (pct > 5) colors.warning else colors.primary,
                                    )
                                }
                            }
                        }
                        Text(
                            text = recap.shortInsight,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        Button(
                            onClick = { onOpenRecap(recap.yearMonth) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.secondary,
                                contentColor = colors.onSecondary,
                            ),
                        ) {
                            Text("View my recap")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // 6. Spending overview (2-column compact category grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Spending overview",
                    actionLabel = "View report",
                    onActionClick = onOpenReports,
                )
                if (state.topCategorySpends.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = "No spending this month",
                        subtitle = "Expenses logged this month will appear here broken down by category.",
                    )
                } else {
                    val maxCategorySpend = state.topCategorySpends.maxOf { it.spentMinor }.coerceAtLeast(1L)
                    val rows = state.topCategorySpends.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { cat ->
                                    val barProgress = (cat.spentMinor.toDouble() / maxCategorySpend.toDouble()).toFloat()
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(colors.surface)
                                            .border(1.dp, colors.divider.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                                            .clickable(onClick = onOpenReports)
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = cat.categoryName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            Text(
                                                text = " · ${
                                                    MoneyFormatter.formatCompact(
                                                        cat.spentMinor,
                                                        state.preferences.currencyCode,
                                                        state.preferences.hideBalances,
                                                    )
                                                }",
                                                style = MaterialTheme.typography.labelLarge.tabular(),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                        MarginProgressBar(
                                            progress = barProgress.coerceIn(0.06f, 1f),
                                            color = Color(cat.colorHex),
                                            height = 6.dp,
                                        )
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Upcoming reminders (compact single-line prompt when empty, sleek rows when populated)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Upcoming reminders",
                    actionLabel = "See all",
                    onActionClick = onOpenReminders,
                )
                if (state.upcomingReminders.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.divider.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenReminders)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsNone,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "No upcoming bills or repayments",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "+ Add",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                            softWrap = false,
                        )
                    }
                } else {
                    MarginCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            state.upcomingReminders.forEach { reminder ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(onClick = onOpenReminders)
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = reminder.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${DateFormatter.formatRelative(reminder.dueDate, state.preferences.dateFormat, state.today)} · ${
                                                MoneyFormatter.format(
                                                    reminder.amountMinor,
                                                    state.preferences.currencyCode,
                                                    masked = state.preferences.hideBalances,
                                                )
                                            }",
                                            style = MaterialTheme.typography.bodyMedium.tabular(),
                                            color = colors.textSecondary,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(colors.primary.copy(alpha = 0.14f))
                                            .clickable { reminderPendingCompletion = reminder }
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircleOutline,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = reminder.actionButtonLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Recent transactions (latest 5)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Recent transactions",
                    actionLabel = "See all",
                    onActionClick = onOpenActivityTab,
                )
                if (state.recentTransactions.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = "No transactions yet",
                        subtitle = "Tap + to log your first expense, income, or wallet transfer.",
                        actionLabel = "Add transaction",
                        onAction = onOpenAddTransaction,
                    )
                } else {
                    MarginCard {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            state.recentTransactions.forEach { tx ->
                                TransactionRow(
                                    transaction = tx,
                                    currencyCode = state.preferences.currencyCode,
                                    dateFormat = state.preferences.dateFormat,
                                    hideBalances = state.preferences.hideBalances,
                                    onClick = { onSelectTransaction(tx) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    reminderPendingCompletion?.let { reminder ->
        RecordReminderAsTransactionDialog(
            reminder = reminder,
            activeWallets = state.activeWallets,
            currencyCode = state.preferences.currencyCode,
            onDismiss = { reminderPendingCompletion = null },
            onConfirm = { recordTx, walletId ->
                viewModel.completeReminder(reminder.id, recordTx, walletId)
                reminderPendingCompletion = null
            },
        )
    }
}

@Composable
private fun OverviewStat(
    label: String,
    dotColor: Color,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MarginThemeTokens.colors.textSecondary,
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
