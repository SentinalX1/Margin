package com.example.margin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.margin.domain.format.DateFormatter
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.DateFormatOption
import com.example.margin.domain.model.ReminderItem
import com.example.margin.domain.model.TransactionItem
import com.example.margin.domain.model.TransactionType
import com.example.margin.domain.model.Wallet
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.tabular

@Composable
fun MarginProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = MarginThemeTokens.colors.surfaceElevated,
    height: Dp = 8.dp,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(height)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
fun MarginCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MarginThemeTokens.colors
    val shape = RoundedCornerShape(24.dp)
    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.divider.copy(alpha = 0.65f), shape)
            .then(clickableModifier)
            .padding(20.dp),
        content = content,
    )
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MarginThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MarginThemeTokens.colors
    MarginCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

@Composable
fun TransactionRow(
    transaction: TransactionItem,
    currencyCode: String,
    dateFormat: DateFormatOption,
    hideBalances: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = true,
) {
    val colors = MarginThemeTokens.colors
    val isIncome = transaction.type == TransactionType.INCOME
    val isTransfer = transaction.type == TransactionType.TRANSFER

    val title = when (transaction.type) {
        TransactionType.TRANSFER -> "${transaction.walletName} -> ${transaction.toWalletName ?: "Wallet"}"
        else -> transaction.categoryName ?: "Other"
    }

    val subtitleParts = buildList {
        if (transaction.description.isNotBlank()) add(transaction.description)
        if (!isTransfer) add(transaction.walletName)
        if (showDate) add(DateFormatter.formatRelative(transaction.date, dateFormat))
    }

    val iconTint = when (transaction.type) {
        TransactionType.INCOME -> colors.income
        TransactionType.TRANSFER -> colors.secondary
        TransactionType.EXPENSE -> transaction.categoryColorHex?.let { Color(it) } ?: colors.primary
    }

    val amountText = when (transaction.type) {
        TransactionType.INCOME -> MoneyFormatter.format(
            amountMinor = transaction.amountMinor,
            currencyCode = currencyCode,
            showPlusSign = true,
            masked = hideBalances,
        )
        TransactionType.EXPENSE -> MoneyFormatter.format(
            amountMinor = -transaction.amountMinor,
            currencyCode = currencyCode,
            showNegativeSign = true,
            masked = hideBalances,
        )
        TransactionType.TRANSFER -> MoneyFormatter.format(
            amountMinor = transaction.amountMinor,
            currencyCode = currencyCode,
            masked = hideBalances,
        )
    }

    val amountColor = when {
        isIncome -> colors.income
        isTransfer -> colors.textSecondary
        else -> colors.expense
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isTransfer) {
                    CategoryIconMapper.iconFor("transfer")
                } else {
                    CategoryIconMapper.iconFor(transaction.categoryIconKey)
                },
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp),
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitleParts.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitleParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Text(
            text = amountText,
            style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
            color = amountColor,
            maxLines = 1,
        )
    }
}

@Composable
fun RecordReminderAsTransactionDialog(
    reminder: ReminderItem,
    activeWallets: List<Wallet>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onConfirm: (recordTransaction: Boolean, selectedWalletId: Long?) -> Unit,
) {
    val colors = MarginThemeTokens.colors
    var selectedWalletId by remember(reminder.id, activeWallets) {
        mutableStateOf(
            reminder.walletId?.takeIf { id -> activeWallets.any { it.id == id } }
                ?: activeWallets.firstOrNull()?.id
        )
    }

    val actionVerb = if (reminder.isIncomingMoney) "received" else "paid"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = "Record this as a transaction?",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "You're marking \"${reminder.title}\" (${MoneyFormatter.format(reminder.amountMinor, currencyCode)}) as $actionVerb. Would you also like to log it in your transactions?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                )
                if (activeWallets.isEmpty()) {
                    Text(
                        text = "No active wallets available yet. Add a wallet first to record it as a transaction.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.warning,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Wallet",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            activeWallets.take(3).forEach { wallet ->
                                val selected = wallet.id == selectedWalletId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) colors.primary.copy(alpha = 0.18f) else colors.surfaceElevated)
                                        .border(
                                            1.dp,
                                            if (selected) colors.primary else colors.divider,
                                            RoundedCornerShape(12.dp),
                                        )
                                        .clickable { selectedWalletId = wallet.id }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = wallet.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.primary else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(activeWallets.isNotEmpty() && selectedWalletId != null, selectedWalletId) },
                enabled = activeWallets.isNotEmpty() && selectedWalletId != null,
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            ) {
                Text("Yes, record")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = colors.textSecondary)
                }
                TextButton(onClick = { onConfirm(false, null) }) {
                    Text("Mark only", color = colors.primary)
                }
            }
        },
    )
}

@Composable
fun NamePromptDialog(
    initialName: String,
    isOnboarding: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = MarginThemeTokens.colors
    var input by remember(initialName) { mutableStateOf(initialName) }
    val trimmed = input.trim()
    val isValid = trimmed.length >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = if (isOnboarding) "What should Margin call you?" else "Your name or nickname",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isOnboarding) {
                        "Add a name or nickname for personal greetings (at least 2 characters), or skip to keep it minimal."
                    } else {
                        "Used on your Home greeting. Enter at least 2 characters, or leave empty to clear."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Name or nickname") },
                    placeholder = { Text("e.g. Alex") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(trimmed) },
                enabled = isValid || (!isOnboarding && trimmed.isEmpty()),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            ) {
                Text(if (!isOnboarding && trimmed.isEmpty()) "Clear" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isOnboarding) "Skip" else "Cancel", color = colors.textSecondary)
            }
        },
    )
}
