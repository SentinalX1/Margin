package com.example.margin.ui.budgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.margin.domain.format.DateFormatter
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.BudgetProgress
import com.example.margin.domain.model.Category
import com.example.margin.ui.components.CategoryIconMapper
import com.example.margin.ui.components.EmptyStateCard
import com.example.margin.ui.components.MarginCard
import com.example.margin.ui.components.MarginProgressBar
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.marginGlass
import com.example.margin.ui.theme.tabular
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun BudgetsScreen(
    viewModel: BudgetsViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    var showBudgetSheet by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetProgress?>(null) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Budgets",
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.textPrimary,
                )
                Button(
                    onClick = {
                        editingBudget = null
                        showBudgetSheet = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Set budget")
                }
            }
        }

        // Month selector + history pills
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = viewModel::previousMonth) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = colors.textPrimary)
                    }
                    Text(
                        text = DateFormatter.formatMonthYear(state.selectedMonth),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    IconButton(onClick = viewModel::nextMonth) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = colors.textPrimary)
                    }
                }

                if (state.monthsWithBudgets.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.monthsWithBudgets.forEach { ym ->
                            val selected = ym == state.selectedMonth
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surface)
                                    .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(12.dp))
                                    .clickable { viewModel.selectMonth(ym) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = DateFormatter.formatMonthYear(ym),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) colors.primary else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Total monthly budget summary
        if (state.budgets.isNotEmpty()) {
            item {
                val ratio = state.totalRatioUsed
                val progressColor = when {
                    state.totalSpentMinor > state.totalBudgetMinor -> colors.coral
                    ratio >= 0.80f -> colors.warning
                    else -> colors.primary
                }
                MarginCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Total monthly budget", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Text(
                                    text = MoneyFormatter.format(
                                        state.totalBudgetMinor,
                                        state.preferences.currencyCode,
                                        masked = state.preferences.hideBalances,
                                    ),
                                    style = MaterialTheme.typography.headlineMedium.tabular(),
                                    color = colors.textPrimary,
                                )
                            }
                            Text(
                                text = "${(ratio * 100f).roundToInt()}% used",
                                style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
                                color = progressColor,
                            )
                        }

                        MarginProgressBar(
                            progress = ratio,
                            color = progressColor,
                            height = 10.dp,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Spent ${MoneyFormatter.format(state.totalSpentMinor, state.preferences.currencyCode, masked = state.preferences.hideBalances)}",
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                                color = colors.textSecondary,
                            )
                            val rem = state.totalRemainingMinor
                            Text(
                                text = if (rem >= 0L) {
                                    "${MoneyFormatter.format(rem, state.preferences.currencyCode, masked = state.preferences.hideBalances)} left"
                                } else {
                                    "${MoneyFormatter.format(abs(rem), state.preferences.currencyCode, masked = state.preferences.hideBalances)} over"
                                },
                                style = MaterialTheme.typography.bodyMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
                                color = if (rem < 0L) colors.coral else colors.primary,
                            )
                        }
                    }
                }
            }

            items(state.budgets, key = { it.budgetId }) { budget ->
                val barColor = when {
                    budget.isExceeded -> colors.coral
                    budget.isWarning -> colors.warning
                    else -> colors.primary
                }
                MarginCard(
                    onClick = {
                        editingBudget = budget
                        showBudgetSheet = true
                    },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(budget.category.colorHex).copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = CategoryIconMapper.iconFor(budget.category.iconKey),
                                        contentDescription = null,
                                        tint = Color(budget.category.colorHex),
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = budget.category.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${MoneyFormatter.format(budget.spentMinor, state.preferences.currencyCode, masked = state.preferences.hideBalances)} / ${
                                            MoneyFormatter.format(budget.limitMinor, state.preferences.currencyCode, masked = state.preferences.hideBalances)
                                        }",
                                        style = MaterialTheme.typography.bodyMedium.tabular(),
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (budget.remainingMinor >= 0L) {
                                        "${MoneyFormatter.format(budget.remainingMinor, state.preferences.currencyCode, masked = state.preferences.hideBalances)} left"
                                    } else {
                                        "${MoneyFormatter.format(abs(budget.remainingMinor), state.preferences.currencyCode, masked = state.preferences.hideBalances)} over"
                                    },
                                    style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
                                    color = if (budget.isExceeded) colors.coral else if (budget.isWarning) colors.warning else colors.primary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Text(
                                    text = "${budget.percentUsed}% used",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }

                        MarginProgressBar(
                            progress = budget.ratioUsed,
                            color = barColor,
                            height = 8.dp,
                        )
                    }
                }
            }
        } else {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.PieChart,
                    title = "No budgets for ${DateFormatter.formatMonthYear(state.selectedMonth)}",
                    subtitle = "Set category limits to watch spending progress before limits are exceeded.",
                    actionLabel = "Create budget",
                    onAction = {
                        editingBudget = null
                        showBudgetSheet = true
                    },
                )
            }
            if (state.monthsWithBudgets.contains(state.selectedMonth.minusMonths(1))) {
                item {
                    OutlinedButton(
                        onClick = viewModel::copyPreviousMonth,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Copy previous month's budgets")
                    }
                }
            }
        }
    }

    if (showBudgetSheet) {
        AddEditBudgetSheet(
            editingBudget = editingBudget,
            expenseCategories = state.availableExpenseCategories,
            currencyCode = state.preferences.currencyCode,
            onDismiss = { showBudgetSheet = false },
            onSaveExistingCategory = { catId, limitMinor ->
                viewModel.saveBudget(catId, limitMinor)
                showBudgetSheet = false
            },
            onCreateCategoryAndSave = { name, iconKey, colorHex, limitMinor ->
                viewModel.createCategoryAndSaveBudget(name, iconKey, colorHex, limitMinor)
                showBudgetSheet = false
            },
            onDelete = editingBudget?.let { b ->
                {
                    viewModel.deleteBudget(b.budgetId)
                    showBudgetSheet = false
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEditBudgetSheet(
    editingBudget: BudgetProgress?,
    expenseCategories: List<Category>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSaveExistingCategory: (categoryId: Long, limitMinor: Long) -> Unit,
    onCreateCategoryAndSave: (name: String, iconKey: String, colorHex: Long, limitMinor: Long) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val colors = MarginThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCategoryId by remember(editingBudget, expenseCategories) {
        mutableStateOf(editingBudget?.category?.id ?: expenseCategories.firstOrNull()?.id)
    }
    var createCustom by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customIcon by remember { mutableStateOf("category") }
    var customColor by remember { mutableStateOf(CategoryIconMapper.presetColorPalette.first()) }
    var limitText by remember(editingBudget) {
        mutableStateOf(editingBudget?.let { MoneyFormatter.minorToEditableString(it.limitMinor) }.orEmpty())
    }

    val limitMinor = MoneyFormatter.parseInputToMinor(limitText)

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
                Text(
                    text = if (editingBudget == null) "Set category budget" else "Edit ${editingBudget.category.name} budget",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove budget", tint = colors.coral)
                    }
                }
            }

            if (editingBudget == null) {
                Text("Category", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    expenseCategories.forEach { cat ->
                        val selected = !createCustom && selectedCategoryId == cat.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                                .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                                .clickable {
                                    createCustom = false
                                    selectedCategoryId = cat.id
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) colors.primary else colors.textPrimary,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (createCustom) colors.secondary.copy(alpha = 0.22f) else colors.surfaceElevated)
                            .border(1.dp, if (createCustom) colors.secondary else colors.divider, RoundedCornerShape(14.dp))
                            .clickable { createCustom = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "+ Custom category",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.secondary,
                        )
                    }
                }

                AnimatedVisibility(visible = createCustom) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("New budget category name") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CategoryIconMapper.presetColorPalette.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (customColor == hex) 2.dp else 0.dp, colors.textPrimary, CircleShape)
                                        .clickable { customColor = hex },
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = limitText,
                onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) limitText = it },
                label = { Text("Monthly limit ($currencyCode)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel", color = colors.textSecondary)
                }
                Button(
                    onClick = {
                        if (createCustom) {
                            onCreateCategoryAndSave(customName, customIcon, customColor, limitMinor)
                        } else {
                            val catId = selectedCategoryId ?: return@Button
                            onSaveExistingCategory(catId, limitMinor)
                        }
                    },
                    enabled = limitMinor > 0L && (!createCustom || customName.isNotBlank()) && (createCustom || selectedCategoryId != null),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    modifier = Modifier.weight(1.5f).height(50.dp),
                ) {
                    Text("Save budget")
                }
            }
        }
    }
}
