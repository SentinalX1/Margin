package com.example.margin.ui.reminders

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.margin.domain.format.DateFormatter
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.DateFormatOption
import com.example.margin.domain.model.RecurrenceType
import com.example.margin.domain.model.ReminderItem
import com.example.margin.domain.model.ReminderType
import com.example.margin.domain.model.RepaymentDirection
import com.example.margin.domain.model.Wallet
import com.example.margin.ui.components.EmptyStateCard
import com.example.margin.ui.components.MarginCard
import com.example.margin.ui.components.RecordReminderAsTransactionDialog
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.marginGlass
import com.example.margin.ui.theme.tabular
import com.example.margin.worker.NotificationHelper
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun RemindersScreen(
    viewModel: RemindersViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasNotifPermission by remember { mutableStateOf(NotificationHelper.hasPostNotificationPermission(context)) }
    var hasAskedPermission by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = NotificationHelper.hasPostNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPermission = granted
    }

    fun openNotificationSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val activity = context as? Activity
        val showRationale = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.POST_NOTIFICATIONS,
        )
        if (hasAskedPermission && !showRationale) {
            openNotificationSettings()
            return
        }
        hasAskedPermission = true
        runCatching {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }.onFailure {
            openNotificationSettings()
        }
    }

    var showCreateSheet by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderItem?>(null) }
    var selectedReminder by remember { mutableStateOf<ReminderItem?>(null) }
    var pendingCompletion by remember { mutableStateOf<ReminderItem?>(null) }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                    Text("Reminders", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                }
                Button(
                    onClick = {
                        editingReminder = null
                        showCreateSheet = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            item {
                MarginCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable notifications", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Allow alerts so due bills and repayments notify you on time.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                        Spacer(Modifier.width(10.dp))
                        OutlinedButton(
                            onClick = { requestNotificationPermission() },
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Allow")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Reminders are not counted as transactions until you mark them paid or received and confirm.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        if (state.activeReminders.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "No active reminders",
                    subtitle = "Track upcoming bills or repayments owed to you or by you.",
                    actionLabel = "Add reminder",
                    onAction = {
                        editingReminder = null
                        showCreateSheet = true
                    },
                )
            }
        } else {
            items(state.activeReminders, key = { it.id }) { reminder ->
                val isOverdue = reminder.dueDate.isBefore(LocalDate.now())
                MarginCard(onClick = { selectedReminder = reminder }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = when {
                                        reminder.type == ReminderType.PAYMENT -> "Payment"
                                        reminder.repaymentDirection == RepaymentDirection.OWED_TO_ME -> "Owed to me"
                                        else -> "I owe"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (reminder.isIncomingMoney) colors.income else colors.secondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background((if (reminder.isIncomingMoney) colors.income else colors.secondary).copy(alpha = 0.14f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                                if (reminder.recurrence != RecurrenceType.NONE) {
                                    Text(
                                        text = reminder.recurrence.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                            Text(reminder.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                text = "${DateFormatter.formatRelative(reminder.dueDate, state.preferences.dateFormat)}${
                                    reminder.notificationTime?.let { " · ${DateFormatter.formatTime(it)}" }.orEmpty()
                                }",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isOverdue) colors.coral else colors.textSecondary,
                            )
                        }

                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = MoneyFormatter.format(
                                    reminder.amountMinor,
                                    state.preferences.currencyCode,
                                    masked = state.preferences.hideBalances,
                                ),
                                style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.primary.copy(alpha = 0.14f))
                                    .clickable { pendingCompletion = reminder }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = colors.primary, modifier = Modifier.size(15.dp))
                                Text(reminder.actionButtonLabel, style = MaterialTheme.typography.labelMedium, color = colors.primary)
                            }
                        }
                    }
                }
            }
        }

        if (state.completedReminders.isNotEmpty()) {
            item {
                Text("Completed", style = MaterialTheme.typography.titleMedium, color = colors.textSecondary)
            }
            items(state.completedReminders, key = { it.id }) { reminder ->
                MarginCard(onClick = { selectedReminder = reminder }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(reminder.title, style = MaterialTheme.typography.titleMedium, color = colors.textSecondary)
                            Text(DateFormatter.format(reminder.dueDate, state.preferences.dateFormat), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                        Text(
                            text = MoneyFormatter.format(reminder.amountMinor, state.preferences.currencyCode, masked = state.preferences.hideBalances),
                            style = MaterialTheme.typography.titleMedium.tabular(),
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }

    selectedReminder?.let { item ->
        ReminderDetailSheet(
            reminder = item,
            currencyCode = state.preferences.currencyCode,
            dateFormat = state.preferences.dateFormat,
            onDismiss = { selectedReminder = null },
            onEdit = {
                selectedReminder = null
                editingReminder = item
                showCreateSheet = true
            },
            onDelete = {
                viewModel.deleteReminder(item.id)
                selectedReminder = null
            },
            onMarkDone = {
                selectedReminder = null
                pendingCompletion = item
            },
        )
    }

    if (showCreateSheet) {
        AddEditReminderSheet(
            existing = editingReminder,
            wallets = state.activeWallets,
            currencyCode = state.preferences.currencyCode,
            dateFormat = state.preferences.dateFormat,
            defaultTime = state.preferences.defaultNotificationTime,
            onDismiss = { showCreateSheet = false },
            onSave = { type, dir, title, amount, desc, dueDate, notifTime, walletId, rec, interval, endDate ->
                viewModel.saveReminder(
                    id = editingReminder?.id,
                    type = type,
                    repaymentDirection = dir,
                    title = title,
                    amountMinor = amount,
                    description = desc,
                    dueDate = dueDate,
                    notificationTime = notifTime,
                    walletId = walletId,
                    recurrence = rec,
                    customIntervalDays = interval,
                    recurrenceEndDate = endDate,
                )
                showCreateSheet = false
            },
        )
    }

    pendingCompletion?.let { reminder ->
        RecordReminderAsTransactionDialog(
            reminder = reminder,
            activeWallets = state.activeWallets,
            currencyCode = state.preferences.currencyCode,
            onDismiss = { pendingCompletion = null },
            onConfirm = { recordTx, walletId ->
                viewModel.completeReminder(reminder.id, recordTx, walletId)
                pendingCompletion = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderDetailSheet(
    reminder: ReminderItem,
    currencyCode: String,
    dateFormat: DateFormatOption,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMarkDone: () -> Unit,
) {
    val colors = MarginThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(reminder.title, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            Text(
                text = MoneyFormatter.format(reminder.amountMinor, currencyCode),
                style = MaterialTheme.typography.displayMedium.tabular(),
                color = if (reminder.isIncomingMoney) colors.income else colors.secondary,
            )
            HorizontalDivider(color = colors.divider)

            ReminderInfoRow("Type", if (reminder.type == ReminderType.PAYMENT) "Payment reminder" else (reminder.repaymentDirection?.label ?: "Repayment"))
            ReminderInfoRow("Due date", DateFormatter.format(reminder.dueDate, dateFormat))
            reminder.notificationTime?.let { ReminderInfoRow("Notification time", DateFormatter.formatTime(it)) }
            reminder.walletName?.let { ReminderInfoRow("Linked wallet", it) }
            ReminderInfoRow("Recurrence", reminder.recurrence.label)
            reminder.recurrenceEndDate?.let { ReminderInfoRow("Ends on", DateFormatter.format(it, dateFormat)) }
            if (reminder.description.isNotBlank()) ReminderInfoRow("Notes", reminder.description)

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.coral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = colors.coral)
                }
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
            }
            if (reminder.status == com.example.margin.domain.model.ReminderStatus.ACTIVE) {
                Button(
                    onClick = onMarkDone,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text(reminder.actionButtonLabel)
                }
            }
        }
    }
}

@Composable
private fun ReminderInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MarginThemeTokens.colors.textSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, color = MarginThemeTokens.colors.textPrimary)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEditReminderSheet(
    existing: ReminderItem?,
    wallets: List<Wallet>,
    currencyCode: String,
    dateFormat: DateFormatOption,
    defaultTime: LocalTime,
    onDismiss: () -> Unit,
    onSave: (
        type: ReminderType,
        dir: RepaymentDirection?,
        title: String,
        amountMinor: Long,
        desc: String,
        dueDate: LocalDate,
        notifTime: LocalTime?,
        walletId: Long?,
        recurrence: RecurrenceType,
        customIntervalDays: Int?,
        endDate: LocalDate?,
    ) -> Unit,
) {
    val colors = MarginThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember(existing) { mutableStateOf(existing?.type ?: ReminderType.PAYMENT) }
    var direction by remember(existing) { mutableStateOf(existing?.repaymentDirection ?: RepaymentDirection.OWED_TO_ME) }
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var amountText by remember(existing) { mutableStateOf(existing?.let { MoneyFormatter.minorToEditableString(it.amountMinor) }.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var dueDate by remember(existing) { mutableStateOf(existing?.dueDate ?: LocalDate.now().plusDays(1)) }
    var notifTime by remember(existing) { mutableStateOf(existing?.notificationTime ?: defaultTime) }
    var walletId by remember(existing) { mutableStateOf(existing?.walletId) }
    var recurrence by remember(existing) { mutableStateOf(existing?.recurrence ?: RecurrenceType.NONE) }
    var customDaysText by remember(existing) { mutableStateOf(existing?.customIntervalDays?.toString() ?: "7") }
    var endDate by remember(existing) { mutableStateOf(existing?.recurrenceEndDate) }

    var showDueDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val amountMinor = MoneyFormatter.parseInputToMinor(amountText)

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (existing == null) "New reminder" else "Edit reminder",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )

            // Type toggle: Payment vs Repayment
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReminderType.entries.forEach { option ->
                    val selected = type == option
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                            .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                            .clickable { type = option }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.primary else colors.textPrimary,
                        )
                    }
                }
            }

            if (type == ReminderType.REPAYMENT) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RepaymentDirection.entries.forEach { dir ->
                        val selected = direction == dir
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.secondary.copy(alpha = 0.2f) else colors.surfaceElevated)
                                .border(1.dp, if (selected) colors.secondary else colors.divider, RoundedCornerShape(14.dp))
                                .clickable { direction = dir }
                                .padding(vertical = 9.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = dir.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) colors.secondary else colors.textPrimary,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                placeholder = { Text("e.g. Monthly Rent") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) amountText = it },
                label = { Text("Amount ($currencyCode)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showDueDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.2f),
                ) {
                    Text("Due: ${DateFormatter.format(dueDate, dateFormat)}")
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(DateFormatter.formatTime(notifTime))
                }
            }

            if (wallets.isNotEmpty()) {
                Text("Wallet (optional)", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (walletId == null) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                            .border(1.dp, if (walletId == null) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                            .clickable { walletId = null }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text("None", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    }
                    wallets.forEach { w ->
                        val selected = walletId == w.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                                .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                                .clickable { walletId = w.id }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(w.name, style = MaterialTheme.typography.labelMedium, color = if (selected) colors.primary else colors.textPrimary)
                        }
                    }
                }
            }

            Text("Recurrence", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RecurrenceType.entries.forEach { option ->
                    val selected = recurrence == option
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                            .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                            .clickable { recurrence = option }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(option.label, style = MaterialTheme.typography.labelMedium, color = if (selected) colors.primary else colors.textPrimary)
                    }
                }
            }

            if (recurrence == RecurrenceType.CUSTOM) {
                OutlinedTextField(
                    value = customDaysText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() }) customDaysText = it },
                    label = { Text("Repeat every N days") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (recurrence != RecurrenceType.NONE) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { showEndDatePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(endDate?.let { "Ends: ${DateFormatter.format(it, dateFormat)}" } ?: "Optional end date")
                    }
                    if (endDate != null) {
                        TextButton(onClick = { endDate = null }) {
                            Text("Clear", color = colors.secondary)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        type,
                        if (type == ReminderType.REPAYMENT) direction else null,
                        title,
                        amountMinor,
                        description,
                        dueDate,
                        notifTime,
                        walletId,
                        recurrence,
                        customDaysText.toIntOrNull(),
                        endDate,
                    )
                },
                enabled = title.isNotBlank() && amountMinor > 0L,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(if (existing == null) "Save reminder" else "Update reminder")
            }
        }
    }

    if (showDueDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = dueDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            dueDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDueDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showDueDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }

    if (showEndDatePicker) {
        val initial = endDate ?: dueDate.plusMonths(3)
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            endDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showEndDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = { TextButton(onClick = { showEndDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = notifTime.hour,
            initialMinute = notifTime.minute,
            is24Hour = true,
        )
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = colors.surface,
            title = { Text("Notification time", color = colors.textPrimary) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        notifTime = LocalTime.of(timeState.hour, timeState.minute)
                        showTimePicker = false
                    }
                ) { Text("Set", color = colors.primary) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            },
        )
    }
}
