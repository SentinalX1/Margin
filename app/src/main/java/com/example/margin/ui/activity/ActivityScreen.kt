package com.example.margin.ui.activity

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.margin.domain.format.DateFormatter
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.Category
import com.example.margin.domain.model.DateFormatOption
import com.example.margin.domain.model.TransactionItem
import com.example.margin.domain.model.TransactionType
import com.example.margin.domain.model.Wallet
import com.example.margin.ui.components.CategoryIconMapper
import com.example.margin.ui.components.EmptyStateCard
import com.example.margin.ui.components.MarginCard
import com.example.margin.ui.components.TransactionRow
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.marginGlass
import com.example.margin.ui.theme.tabular
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun ActivityScreen(
    viewModel: ActivityViewModel,
    onEditTransaction: (TransactionItem) -> Unit,
    onOpenAddTransaction: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf<TransactionItem?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 16.dp,
            bottom = 136.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Activity",
                style = MaterialTheme.typography.displayMedium,
                color = colors.textPrimary,
            )
        }

        // Search + Sort + Filter controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearch,
                    placeholder = { Text("Search description, category, or wallet") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearch("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.divider, RoundedCornerShape(14.dp))
                            .clickable(onClick = viewModel::toggleSortOrder)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                        Text(state.sortOrder.label, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (state.filter.activeCount > 0) colors.primary.copy(alpha = 0.18f) else colors.surface)
                            .border(
                                1.dp,
                                if (state.filter.activeCount > 0) colors.primary else colors.divider,
                                RoundedCornerShape(14.dp),
                            )
                            .clickable { showFilterSheet = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.FilterList, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (state.filter.activeCount > 0) "Filters (${state.filter.activeCount})" else "Filter",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                        )
                    }

                    if (state.filter.activeCount > 0) {
                        TextButton(onClick = { viewModel.applyFilter(ActivityFilter()) }) {
                            Text("Reset", color = colors.secondary)
                        }
                    }
                }
            }
        }

        if (state.groupedTransactions.isEmpty()) {
            item {
                val hasActiveFilters = state.searchQuery.isNotBlank() || state.filter.activeCount > 0
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = if (hasActiveFilters) "No matching transactions" else "No activity recorded yet",
                    subtitle = if (hasActiveFilters) {
                        "Try clearing your search or adjusting filter ranges."
                    } else {
                        "Your expenses, income, and transfers will appear here grouped by date."
                    },
                    actionLabel = if (hasActiveFilters) "Clear filters" else "Add transaction",
                    onAction = {
                        if (hasActiveFilters) {
                            viewModel.updateSearch("")
                            viewModel.applyFilter(ActivityFilter())
                        } else {
                            onOpenAddTransaction()
                        }
                    },
                )
            }
        } else {
            state.groupedTransactions.forEach { (date, txs) ->
                item(key = "header_$date") {
                    val dayIncome = txs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMinor }
                    val dayExpense = txs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountMinor }
                    val dayNet = dayIncome - dayExpense

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = DateFormatter.formatDayHeader(date),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary,
                            )
                            if (dayIncome > 0L || dayExpense > 0L) {
                                Text(
                                    text = MoneyFormatter.format(
                                        amountMinor = dayNet,
                                        currencyCode = state.preferences.currencyCode,
                                        showPlusSign = true,
                                        masked = state.preferences.hideBalances,
                                    ),
                                    style = MaterialTheme.typography.labelMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
                                    color = if (dayNet >= 0L) colors.income else colors.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (dayNet >= 0L) colors.income.copy(alpha = 0.14f)
                                            else colors.surfaceElevated
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        MarginCard {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                txs.forEach { tx ->
                                    TransactionRow(
                                        transaction = tx,
                                        currencyCode = state.preferences.currencyCode,
                                        dateFormat = state.preferences.dateFormat,
                                        hideBalances = state.preferences.hideBalances,
                                        showDate = false,
                                        onClick = { selectedTransaction = tx },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ActivityFilterSheet(
            initialFilter = state.filter,
            categories = state.allCategories,
            wallets = state.allWallets,
            currencyCode = state.preferences.currencyCode,
            dateFormat = state.preferences.dateFormat,
            onDismiss = { showFilterSheet = false },
            onApply = { newFilter ->
                viewModel.applyFilter(newFilter)
                showFilterSheet = false
            },
        )
    }

    selectedTransaction?.let { tx ->
        TransactionDetailSheet(
            transaction = tx,
            currencyCode = state.preferences.currencyCode,
            dateFormat = state.preferences.dateFormat,
            onDismiss = { selectedTransaction = null },
            onEdit = {
                selectedTransaction = null
                onEditTransaction(tx)
            },
            onDelete = {
                viewModel.deleteTransaction(tx.id)
                selectedTransaction = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ActivityFilterSheet(
    initialFilter: ActivityFilter,
    categories: List<Category>,
    wallets: List<Wallet>,
    currencyCode: String,
    dateFormat: DateFormatOption,
    onDismiss: () -> Unit,
    onApply: (ActivityFilter) -> Unit,
) {
    val colors = MarginThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTypes by remember(initialFilter) { mutableStateOf(initialFilter.types) }
    var selectedCategories by remember(initialFilter) { mutableStateOf(initialFilter.categoryIds) }
    var selectedWallets by remember(initialFilter) { mutableStateOf(initialFilter.walletIds) }
    var startDate by remember(initialFilter) { mutableStateOf(initialFilter.startDate) }
    var endDate by remember(initialFilter) { mutableStateOf(initialFilter.endDate) }
    var minText by remember(initialFilter) {
        mutableStateOf(initialFilter.minAmountMinor?.let { MoneyFormatter.minorToEditableString(it) }.orEmpty())
    }
    var maxText by remember(initialFilter) {
        mutableStateOf(initialFilter.maxAmountMinor?.let { MoneyFormatter.minorToEditableString(it) }.orEmpty())
    }

    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 12.dp)
                .marginGlass(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    tintColor = colors.surface.copy(alpha = 0.96f),
                )
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Filter activity", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                TextButton(
                    onClick = {
                        selectedTypes = emptySet()
                        selectedCategories = emptySet()
                        selectedWallets = emptySet()
                        startDate = null
                        endDate = null
                        minText = ""
                        maxText = ""
                    }
                ) {
                    Text("Clear all", color = colors.secondary)
                }
            }

            Text("Type", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TransactionType.entries.forEach { t ->
                    val selected = t in selectedTypes
                    FilterChipBox(
                        label = t.label,
                        selected = selected,
                        onClick = {
                            selectedTypes = if (selected) selectedTypes - t else selectedTypes + t
                        },
                    )
                }
            }

            if (wallets.isNotEmpty()) {
                Text("Wallets", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    wallets.forEach { w ->
                        val selected = w.id in selectedWallets
                        FilterChipBox(
                            label = w.name,
                            selected = selected,
                            onClick = {
                                selectedWallets = if (selected) selectedWallets - w.id else selectedWallets + w.id
                            },
                        )
                    }
                }
            }

            Text("Categories", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { c ->
                    val selected = c.id in selectedCategories
                    FilterChipBox(
                        label = c.name,
                        selected = selected,
                        onClick = {
                            selectedCategories = if (selected) selectedCategories - c.id else selectedCategories + c.id
                        },
                    )
                }
            }

            Text("Date range", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { pickingStartDate = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(startDate?.let { DateFormatter.format(it, dateFormat) } ?: "From date")
                }
                OutlinedButton(
                    onClick = { pickingEndDate = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(endDate?.let { DateFormatter.format(it, dateFormat) } ?: "To date")
                }
            }

            Text("Amount range ($currencyCode)", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minText,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) minText = it },
                    label = { Text("Min") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = maxText,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) maxText = it },
                    label = { Text("Max") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Button(
                onClick = {
                    onApply(
                        ActivityFilter(
                            types = selectedTypes,
                            categoryIds = selectedCategories,
                            walletIds = selectedWallets,
                            startDate = startDate,
                            endDate = endDate,
                            minAmountMinor = minText.takeIf { it.isNotBlank() }?.let { MoneyFormatter.parseInputToMinor(it) },
                            maxAmountMinor = maxText.takeIf { it.isNotBlank() }?.let { MoneyFormatter.parseInputToMinor(it) },
                        )
                    )
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("Apply filters")
            }
        }
    }

    if (pickingStartDate) {
        DatePickerDialogForFilter(
            initial = startDate ?: LocalDate.now(),
            onDismiss = { pickingStartDate = false },
            onSelect = {
                startDate = it
                pickingStartDate = false
            },
        )
    }

    if (pickingEndDate) {
        DatePickerDialogForFilter(
            initial = endDate ?: LocalDate.now(),
            onDismiss = { pickingEndDate = false },
            onSelect = {
                endDate = it
                pickingEndDate = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    transaction: TransactionItem,
    currencyCode: String,
    dateFormat: DateFormatOption,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MarginThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val iconTint = when (transaction.type) {
        TransactionType.TRANSFER -> colors.secondary
        else -> transaction.categoryColorHex?.let { Color(it) } ?: colors.primary
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 12.dp)
                .marginGlass(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    tintColor = colors.surface.copy(alpha = 0.96f),
                )
                .navigationBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (transaction.type == TransactionType.TRANSFER) {
                            CategoryIconMapper.iconFor("transfer")
                        } else {
                            CategoryIconMapper.iconFor(transaction.categoryIconKey)
                        },
                        contentDescription = null,
                        tint = iconTint,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (transaction.type == TransactionType.TRANSFER) "Transfer" else (transaction.categoryName ?: "Other"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = transaction.type.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }

            Text(
                text = when (transaction.type) {
                    TransactionType.INCOME -> MoneyFormatter.format(transaction.amountMinor, currencyCode, showPlusSign = true)
                    TransactionType.EXPENSE -> MoneyFormatter.format(-transaction.amountMinor, currencyCode)
                    TransactionType.TRANSFER -> MoneyFormatter.format(transaction.amountMinor, currencyCode)
                },
                style = MaterialTheme.typography.displayMedium.tabular().copy(fontWeight = FontWeight.Bold),
                color = if (transaction.type == TransactionType.INCOME) colors.income else colors.textPrimary,
            )

            HorizontalDivider(color = colors.divider)

            DetailField("Date", DateFormatter.format(transaction.date, dateFormat))
            if (transaction.type == TransactionType.TRANSFER) {
                DetailField("From wallet", transaction.walletName)
                DetailField("To wallet", transaction.toWalletName ?: "Wallet")
            } else {
                DetailField("Wallet", transaction.walletName)
            }
            if (transaction.description.isNotBlank()) {
                DetailField("Description", transaction.description)
            }

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.coral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete", color = colors.coral)
                }
                Button(
                    onClick = onEdit,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    modifier = Modifier.weight(1.3f).height(50.dp),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit")
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surface,
            title = { Text("Delete transaction?", color = colors.textPrimary) },
            text = { Text("This will remove the transaction and recalculate affected wallet balances.", color = colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.coral, contentColor = Color.White),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun DetailField(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MarginThemeTokens.colors.textSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, color = MarginThemeTokens.colors.textPrimary)
    }
}

@Composable
private fun FilterChipBox(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MarginThemeTokens.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
            .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.primary else colors.textPrimary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerDialogForFilter(
    initial: LocalDate,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let {
                        onSelect(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    } ?: onDismiss()
                }
            ) { Text("Select") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state)
    }
}
