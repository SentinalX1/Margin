package com.example.margin.ui.transaction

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.margin.domain.format.DateFormatter
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.Category
import com.example.margin.domain.model.CategoryType
import com.example.margin.domain.model.CurrencyOption
import com.example.margin.domain.model.TransactionItem
import com.example.margin.domain.model.TransactionType
import com.example.margin.ui.components.CategoryIconMapper
import com.example.margin.ui.components.NumericKeypad
import com.example.margin.ui.components.appendKeypadInput
import com.example.margin.ui.components.backspaceKeypadInput
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.marginGlass
import com.example.margin.ui.theme.tabular
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionSheet(
    viewModel: TransactionSheetViewModel,
    editingTransaction: TransactionItem? = null,
    initialDate: LocalDate = LocalDate.now(),
    onDismiss: () -> Unit,
    onCreateWalletRequested: () -> Unit,
) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.type ?: TransactionType.EXPENSE)
    }
    var amountRaw by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.let { MoneyFormatter.minorToEditableString(it.amountMinor) } ?: ""
        )
    }
    var selectedCategoryId by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.categoryId)
    }
    var selectedWalletId by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.walletId)
    }
    var selectedToWalletId by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.toWalletId)
    }
    var description by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.description.orEmpty())
    }
    var date by remember(editingTransaction, initialDate) {
        mutableStateOf(editingTransaction?.date ?: initialDate)
    }
    var showDatePicker by remember { mutableStateOf(false) }

    // Collapsible categories + inline "+ Create category" state
    var categoriesExpanded by remember { mutableStateOf(false) }
    var showInlineCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var newCategoryIcon by remember { mutableStateOf("category") }
    var newCategoryColor by remember { mutableStateOf(CategoryIconMapper.presetColorPalette.first()) }

    val categories = when (type) {
        TransactionType.EXPENSE -> data.expenseCategories
        TransactionType.INCOME -> data.incomeCategories
        TransactionType.TRANSFER -> emptyList()
    }

    LaunchedEffect(data.activeWallets) {
        if (selectedWalletId == null || data.activeWallets.none { it.id == selectedWalletId }) {
            selectedWalletId = data.activeWallets.firstOrNull()?.id
        }
        if (selectedToWalletId == null || selectedToWalletId == selectedWalletId) {
            selectedToWalletId = data.activeWallets.firstOrNull { it.id != selectedWalletId }?.id
        }
    }

    LaunchedEffect(type, categories) {
        if (type != TransactionType.TRANSFER && categories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = categories.firstOrNull()?.id
        }
    }

    val amountMinor = MoneyFormatter.parseInputToMinor(amountRaw)
    val currency = CurrencyOption.fromCode(data.preferences.currencyCode)
    val today = LocalDate.now()

    val canSave = amountMinor > 0L &&
        selectedWalletId != null &&
        when (type) {
            TransactionType.TRANSFER -> selectedToWalletId != null && selectedToWalletId != selectedWalletId
            else -> selectedCategoryId != null
        }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 12.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .marginGlass(
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        tintColor = colors.surface.copy(alpha = 0.96f),
                    )
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                // Subtle drag handle indicator
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.divider),
                )

                // Top segmented control + close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surfaceElevated)
                            .padding(4.dp),
                    ) {
                        TransactionType.entries.forEach { option ->
                            val selected = type == option
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) colors.surface else Color.Transparent)
                                    .clickable {
                                        type = option
                                        showInlineCategory = false
                                        categoriesExpanded = false
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) colors.primary else colors.textSecondary,
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textSecondary)
                    }
                }

                // Big tabular amount display
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (amountRaw.isEmpty()) {
                            "${currency.symbol} 0"
                        } else {
                            buildString {
                                append(currency.symbol)
                                if (currency.symbol.length > 1) append(" ")
                                val parts = amountRaw.split('.')
                                val wholeFormatted = parts[0].toLongOrNull()?.let {
                                    java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(it)
                                } ?: "0"
                                append(wholeFormatted)
                                if (parts.size > 1) {
                                    append(".")
                                    append(parts[1])
                                }
                            }
                        },
                        style = MaterialTheme.typography.displayLarge.tabular(),
                        color = when (type) {
                            TransactionType.INCOME -> colors.income
                            TransactionType.TRANSFER -> colors.secondary
                            TransactionType.EXPENSE -> colors.textPrimary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Wallet selector (single or From -> To for Transfer)
                if (data.activeWallets.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Add a wallet first to log transactions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onCreateWalletRequested()
                            },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Create wallet")
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (type == TransactionType.TRANSFER) "From wallet" else "Wallet",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            data.activeWallets.forEach { wallet ->
                                val selected = wallet.id == selectedWalletId
                                SheetSelectableChip(
                                    label = wallet.name,
                                    selected = selected,
                                    accent = colors.primary,
                                    onClick = {
                                        selectedWalletId = wallet.id
                                        if (type == TransactionType.TRANSFER && selectedToWalletId == wallet.id) {
                                            selectedToWalletId = data.activeWallets.firstOrNull { it.id != wallet.id }?.id
                                        }
                                    },
                                )
                            }
                        }

                        if (type == TransactionType.TRANSFER) {
                            Text(
                                text = "To wallet",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            if (data.activeWallets.size < 2) {
                                Text(
                                    text = "Create at least two active wallets to transfer between them.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.warning,
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    data.activeWallets.filter { it.id != selectedWalletId }.forEach { wallet ->
                                        val selected = wallet.id == selectedToWalletId
                                        SheetSelectableChip(
                                            label = wallet.name,
                                            selected = selected,
                                            accent = colors.secondary,
                                            onClick = { selectedToWalletId = wallet.id },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Minimized / Expandable Category chips + inline "+ Create category"
                if (type != TransactionType.TRANSFER) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Category",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        categoriesExpanded = !categoriesExpanded
                                        if (!categoriesExpanded) showInlineCategory = false
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = if (categoriesExpanded) "Less" else "More (${categories.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.primary,
                                )
                                Icon(
                                    imageVector = if (categoriesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (categoriesExpanded) "Collapse categories" else "Expand categories",
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        if (!categoriesExpanded) {
                            // Compact single-row preview keeping selected category visible + "More" chip
                            val selectedCat = categories.firstOrNull { it.id == selectedCategoryId }
                            val previewCats = buildList {
                                if (selectedCat != null) add(selectedCat)
                                categories.filter { it.id != selectedCategoryId }.take(2).forEach { add(it) }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                previewCats.forEach { cat ->
                                    CategoryChip(
                                        category = cat,
                                        selected = cat.id == selectedCategoryId,
                                        onClick = { selectedCategoryId = cat.id },
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.primary.copy(alpha = 0.14f))
                                        .border(1.dp, colors.primary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                        .clickable { categoriesExpanded = true }
                                        .padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "All",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.primary,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = "Expand categories",
                                        tint = colors.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                categories.forEach { cat ->
                                    CategoryChip(
                                        category = cat,
                                        selected = cat.id == selectedCategoryId,
                                        onClick = {
                                            selectedCategoryId = cat.id
                                            showInlineCategory = false
                                            categoriesExpanded = false
                                        },
                                    )
                                }

                                // "+ Create category" chip
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.primary.copy(alpha = 0.14f))
                                        .border(1.dp, colors.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                        .clickable { showInlineCategory = !showInlineCategory }
                                        .padding(horizontal = 11.dp, vertical = 7.dp),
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
                                        text = "Create category",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.primary,
                                    )
                                }
                            }

                            AnimatedVisibility(visible = showInlineCategory) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(colors.surface)
                                        .border(1.dp, colors.divider, RoundedCornerShape(18.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedTextField(
                                            value = newCategoryName,
                                            onValueChange = { newCategoryName = it },
                                            label = { Text("New ${type.label.lowercase()} category") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Button(
                                            onClick = {
                                                val catType = if (type == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
                                                viewModel.createInlineCategory(
                                                    name = newCategoryName,
                                                    type = catType,
                                                    iconKey = newCategoryIcon,
                                                    colorHex = newCategoryColor,
                                                ) { createdId ->
                                                    selectedCategoryId = createdId
                                                    newCategoryName = ""
                                                    showInlineCategory = false
                                                    categoriesExpanded = false
                                                }
                                            },
                                            enabled = newCategoryName.isNotBlank(),
                                            shape = RoundedCornerShape(14.dp),
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Save category")
                                        }
                                    }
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
                                                    .border(
                                                        width = if (newCategoryColor == hex) 2.dp else 0.dp,
                                                        color = colors.textPrimary,
                                                        shape = CircleShape,
                                                    )
                                                    .clickable { newCategoryColor = hex },
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CategoryIconMapper.availableIcons.take(12).forEach { (key, icon) ->
                                            val selected = newCategoryIcon == key
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (selected) Color(newCategoryColor).copy(alpha = 0.25f) else colors.surfaceElevated)
                                                    .clickable { newCategoryIcon = key },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(icon, contentDescription = key, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Date chips + optional description
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SheetSelectableChip(
                        label = "Today",
                        selected = date == today,
                        accent = colors.primary,
                        onClick = { date = today },
                    )
                    SheetSelectableChip(
                        label = "Yesterday",
                        selected = date == today.minusDays(1),
                        accent = colors.primary,
                        onClick = { date = today.minusDays(1) },
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (date != today && date != today.minusDays(1)) colors.primary.copy(alpha = 0.2f)
                                else colors.surfaceElevated
                            )
                            .border(
                                1.dp,
                                if (date != today && date != today.minusDays(1)) colors.primary else colors.divider,
                                RoundedCornerShape(14.dp),
                            )
                            .clickable { showDatePicker = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (date != today && date != today.minusDays(1)) {
                                DateFormatter.format(date, data.preferences.dateFormat)
                            } else {
                                "Pick date"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = { Text("Add a note (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Fast on-screen numeric keypad
                NumericKeypad(
                    onDigit = { ch -> amountRaw = appendKeypadInput(amountRaw, ch) },
                    onDecimal = { amountRaw = appendKeypadInput(amountRaw, '.') },
                    onBackspace = { amountRaw = backspaceKeypadInput(amountRaw) },
                )

                Button(
                    onClick = {
                        val walletId = selectedWalletId ?: return@Button
                        viewModel.saveTransaction(
                            existingId = editingTransaction?.id,
                            type = type,
                            amountMinor = amountMinor,
                            walletId = walletId,
                            toWalletId = if (type == TransactionType.TRANSFER) selectedToWalletId else null,
                            categoryId = if (type == TransactionType.TRANSFER) null else selectedCategoryId,
                            description = description,
                            date = date,
                            onDone = onDismiss,
                        )
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = if (editingTransaction == null) "Save" else "Update transaction",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun CategoryChip(
    category: Category,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MarginThemeTokens.colors
    val catColor = Color(category.colorHex)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) catColor.copy(alpha = 0.22f) else colors.surfaceElevated)
            .border(
                1.dp,
                if (selected) catColor else colors.divider,
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = CategoryIconMapper.iconFor(category.iconKey),
            contentDescription = null,
            tint = if (selected) catColor else colors.textSecondary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = category.name,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.textPrimary else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SheetSelectableChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val colors = MarginThemeTokens.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else colors.surfaceElevated)
            .border(1.dp, if (selected) accent else colors.divider, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
