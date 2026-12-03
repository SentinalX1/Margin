package com.example.margin.ui.wallets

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.BankProvider
import com.example.margin.domain.model.MobileMoneyProvider
import com.example.margin.domain.model.TransactionItem
import com.example.margin.domain.model.TransactionType
import com.example.margin.domain.model.Wallet
import com.example.margin.domain.model.WalletCardStyle
import com.example.margin.domain.model.WalletType
import com.example.margin.ui.components.EmptyStateCard
import com.example.margin.ui.components.MarginCard
import com.example.margin.ui.components.ProviderMonogramBadge
import com.example.margin.ui.components.TransactionRow
import com.example.margin.ui.components.WalletTrackingCard
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.marginGlass
import com.example.margin.ui.theme.tabular

@Composable
fun WalletsScreen(
    viewModel: WalletsViewModel,
    onOpenWalletDetail: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    var showCreateSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 16.dp,
            bottom = 124.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Wallets",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Total: ${MoneyFormatter.format(state.totalActiveBalanceMinor, state.preferences.currencyCode, masked = state.preferences.hideBalances)}",
                        style = MaterialTheme.typography.bodyLarge.tabular(),
                        color = colors.textSecondary,
                    )
                }
                Button(
                    onClick = { showCreateSheet = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary,
                    ),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New wallet")
                }
            }
        }

        // Manual tracking notice
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.divider.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Wallets are manually tracked and not connected to any bank or mobile money service.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        if (state.activeWallets.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "No wallets yet",
                    subtitle = "Create a Cash, Bank, Mobile money, or Savings wallet to start tracking balances.",
                    actionLabel = "Create wallet",
                    onAction = { showCreateSheet = true },
                )
            }
        } else {
            items(state.activeWallets, key = { it.id }) { wallet ->
                WalletTrackingCard(
                    wallet = wallet,
                    currencyCode = state.preferences.currencyCode,
                    hideBalances = state.preferences.hideBalances,
                    onClick = { onOpenWalletDetail(wallet.id) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (state.archivedWallets.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Archived wallets",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textSecondary,
                )
            }
            items(state.archivedWallets, key = { it.id }) { wallet ->
                WalletTrackingCard(
                    wallet = wallet,
                    currencyCode = state.preferences.currencyCode,
                    hideBalances = state.preferences.hideBalances,
                    onClick = { onOpenWalletDetail(wallet.id) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showCreateSheet) {
        AddEditWalletSheet(
            existingWallet = null,
            currencyCode = state.preferences.currencyCode,
            onDismiss = { showCreateSheet = false },
            onSave = { name, type, providerCode, customProvider, openingMinor, style ->
                viewModel.saveWallet(null, name, type, providerCode, customProvider, openingMinor, style)
                showCreateSheet = false
            },
        )
    }
}

@Composable
fun WalletDetailScreen(
    viewModel: WalletDetailViewModel,
    onBack: () -> Unit,
    onSelectTransaction: (TransactionItem) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val wallet = state.wallet

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 12.dp,
            bottom = 120.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary,
                        )
                    }
                    Text(
                        text = wallet?.name ?: "Wallet",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                }
                if (wallet != null) {
                    Row {
                        IconButton(onClick = { showEditSheet = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit wallet", tint = colors.textPrimary)
                        }
                        IconButton(onClick = { viewModel.setArchived(!wallet.isArchived) }) {
                            Icon(
                                imageVector = if (wallet.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                contentDescription = if (wallet.isArchived) "Unarchive" else "Archive",
                                tint = colors.textSecondary,
                            )
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete wallet", tint = colors.coral)
                        }
                    }
                }
            }
        }

        if (wallet != null) {
            item {
                WalletTrackingCard(
                    wallet = wallet,
                    currencyCode = state.preferences.currencyCode,
                    hideBalances = state.preferences.hideBalances,
                    onClick = { showEditSheet = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                val inflows = state.transactions.sumOf {
                    when {
                        it.type == TransactionType.INCOME -> it.amountMinor
                        it.type == TransactionType.TRANSFER && it.toWalletId == wallet.id -> it.amountMinor
                        else -> 0L
                    }
                }
                val outflows = state.transactions.sumOf {
                    when {
                        it.type == TransactionType.EXPENSE -> it.amountMinor
                        it.type == TransactionType.TRANSFER && it.walletId == wallet.id -> it.amountMinor
                        else -> 0L
                    }
                }
                MarginCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Opening", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Text(
                                text = MoneyFormatter.format(wallet.openingBalanceMinor, state.preferences.currencyCode, masked = state.preferences.hideBalances),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = colors.textPrimary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Inflows", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Text(
                                text = MoneyFormatter.format(inflows, state.preferences.currencyCode, showPlusSign = true, masked = state.preferences.hideBalances),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = colors.income,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Outflows", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Text(
                                text = MoneyFormatter.format(-outflows, state.preferences.currencyCode, masked = state.preferences.hideBalances),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = colors.expense,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Wallet activity",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
            }

            if (state.transactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "No transactions in this wallet",
                        subtitle = "Tap + to record an income, expense, or transfer using ${wallet.name}.",
                    )
                }
            } else {
                item {
                    MarginCard {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            state.transactions.forEach { tx ->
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

    if (showEditSheet && wallet != null) {
        AddEditWalletSheet(
            existingWallet = wallet,
            currencyCode = state.preferences.currencyCode,
            onDismiss = { showEditSheet = false },
            onSave = { name, type, providerCode, customProvider, openingMinor, style ->
                viewModel.saveWalletEdits(name, type, providerCode, customProvider, openingMinor, style)
                showEditSheet = false
            },
        )
    }

    if (showDeleteConfirm && wallet != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surface,
            title = { Text("Delete ${wallet.name}?", color = colors.textPrimary) },
            text = {
                val countText = if (state.transactionCount > 0) {
                    "This will permanently delete this wallet and its ${state.transactionCount} linked transaction(s)."
                } else {
                    "This wallet has no transactions and will be permanently removed."
                }
                Text(countText, color = colors.textSecondary)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteWallet(onBack)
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditWalletSheet(
    existingWallet: Wallet?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        type: WalletType,
        providerCode: String?,
        customProviderName: String?,
        openingBalanceMinor: Long,
        style: WalletCardStyle,
    ) -> Unit,
) {
    val colors = MarginThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(existingWallet) { mutableStateOf(existingWallet?.name.orEmpty()) }
    var type by remember(existingWallet) { mutableStateOf(existingWallet?.type ?: WalletType.CASH) }
    var bankProvider by remember(existingWallet) {
        mutableStateOf(BankProvider.fromCode(existingWallet?.providerCode) ?: BankProvider.NBM)
    }
    var mobileProvider by remember(existingWallet) {
        mutableStateOf(MobileMoneyProvider.fromCode(existingWallet?.providerCode) ?: MobileMoneyProvider.AIRTEL_MONEY)
    }
    var customProviderName by remember(existingWallet) {
        mutableStateOf(existingWallet?.customProviderName.orEmpty())
    }
    var openingText by remember(existingWallet) {
        mutableStateOf(
            existingWallet?.let { MoneyFormatter.minorToEditableString(it.openingBalanceMinor) } ?: ""
        )
    }
    var style by remember(existingWallet) {
        mutableStateOf(existingWallet?.style ?: WalletCardStyle.DEEP_PINE)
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
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (existingWallet == null) "New wallet" else "Edit wallet",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Wallet name") },
                placeholder = { Text("e.g. Everyday Cash") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Wallet type", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WalletType.entries.forEach { option ->
                    val selected = type == option
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                            .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                            .clickable { type = option }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.primary else colors.textPrimary,
                        )
                    }
                }
            }

            if (type == WalletType.BANK) {
                Text("Bank institution", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BankProvider.entries.forEach { bank ->
                        val selected = bankProvider == bank
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                                .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                                .clickable { bankProvider = bank }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ProviderMonogramBadge(
                                code = bank.code,
                                accentColor = if (selected) colors.primary else colors.textSecondary,
                                textColor = colors.textPrimary,
                            )
                            if (bank == BankProvider.CUSTOM) {
                                Text("Custom bank", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                            }
                        }
                    }
                }
                if (bankProvider == BankProvider.CUSTOM) {
                    OutlinedTextField(
                        value = customProviderName,
                        onValueChange = { customProviderName = it },
                        label = { Text("Custom bank name") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (type == WalletType.MOBILE_MONEY) {
                Text("Mobile money provider", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MobileMoneyProvider.entries.forEach { provider ->
                        val selected = mobileProvider == provider
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                                .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                                .clickable { mobileProvider = provider }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Text(
                                text = provider.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) colors.primary else colors.textPrimary,
                            )
                        }
                    }
                }
                if (mobileProvider == MobileMoneyProvider.CUSTOM) {
                    OutlinedTextField(
                        value = customProviderName,
                        onValueChange = { customProviderName = it },
                        label = { Text("Provider name") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (type == WalletType.CUSTOM) {
                OutlinedTextField(
                    value = customProviderName,
                    onValueChange = { customProviderName = it },
                    label = { Text("Wallet label (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = openingText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) {
                        openingText = input
                    }
                },
                label = { Text("Opening balance ($currencyCode)") },
                placeholder = { Text("0") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Card style", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WalletCardStyle.entries.forEach { option ->
                    val swatch = when (option) {
                        WalletCardStyle.DEEP_PINE -> Color(0xFF1B362B)
                        WalletCardStyle.SAGE_SLATE -> Color(0xFF283B36)
                        WalletCardStyle.WARM_GOLD -> Color(0xFF3A301C)
                        WalletCardStyle.CHARCOAL_MINT -> Color(0xFF1E2825)
                        WalletCardStyle.FOREST_BRONZE -> Color(0xFF255943)
                    }
                    val selected = style == option
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) colors.secondary else colors.divider,
                                shape = CircleShape,
                            )
                            .clickable { style = option },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).height(52.dp),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val providerCode = when (type) {
                            WalletType.BANK -> bankProvider.code
                            WalletType.MOBILE_MONEY -> mobileProvider.code
                            else -> null
                        }
                        val customName = when (type) {
                            WalletType.BANK -> if (bankProvider == BankProvider.CUSTOM) customProviderName else null
                            WalletType.MOBILE_MONEY -> if (mobileProvider == MobileMoneyProvider.CUSTOM) customProviderName else null
                            WalletType.CUSTOM -> customProviderName
                            else -> null
                        }
                        onSave(
                            name.trim(),
                            type,
                            providerCode,
                            customName,
                            MoneyFormatter.parseInputToMinor(openingText),
                            style,
                        )
                    },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary,
                    ),
                    modifier = Modifier.weight(1.4f).height(52.dp),
                ) {
                    Text(if (existingWallet == null) "Create wallet" else "Save changes")
                }
            }
        }
    }
}
