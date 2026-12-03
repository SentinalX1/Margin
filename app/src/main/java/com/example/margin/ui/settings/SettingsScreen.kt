package com.example.margin.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.margin.AppContainer
import com.example.margin.BuildConfig
import com.example.margin.data.repository.AppUpdateState
import com.example.margin.domain.model.CurrencyOption
import com.example.margin.domain.model.DateFormatOption
import com.example.margin.domain.model.ThemeMode
import com.example.margin.domain.model.UserPreferences
import com.example.margin.domain.security.BiometricCapability
import com.example.margin.domain.security.BiometricHelper
import com.example.margin.ui.components.MarginCard
import com.example.margin.ui.components.NamePromptDialog
import com.example.margin.ui.security.PinSetupDialog
import com.example.margin.ui.theme.MarginThemeTokens
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class SettingsViewModel(
    private val container: AppContainer,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = container.preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val updateState: StateFlow<AppUpdateState> = container.appUpdateRepository.state

    fun checkForUpdates() {
        viewModelScope.launch { container.appUpdateRepository.checkForUpdate(silentIfOffline = false) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.preferencesRepository.setThemeMode(mode) }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch { container.preferencesRepository.setCurrencyCode(code) }
    }

    fun setDateFormat(format: DateFormatOption) {
        viewModelScope.launch { container.preferencesRepository.setDateFormat(format) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setNotificationsEnabled(enabled) }
    }

    fun enablePinLock(pinHash: String, enableBiometrics: Boolean) {
        viewModelScope.launch { container.preferencesRepository.enablePinLock(pinHash, enableBiometrics) }
    }

    fun enableBiometricOnlyLock() {
        viewModelScope.launch { container.preferencesRepository.enableBiometricOnlyLock() }
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setBiometricUnlockEnabled(enabled) }
    }

    fun disableAppLock() {
        viewModelScope.launch { container.preferencesRepository.disableAppLock() }
    }

    fun setUserName(name: String) {
        viewModelScope.launch { container.preferencesRepository.setUserName(name) }
    }

    suspend fun writeCsvToUri(uri: android.net.Uri, currencyCode: String) {
        container.csvExportRepository.writeCsvToUri(uri, currencyCode)
    }

    suspend fun createShareCsvUri(currencyCode: String): android.net.Uri =
        container.csvExportRepository.createShareableCsvUri(currencyCode)

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(container) as T
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenWallets: () -> Unit,
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    val biometricCapability = remember { BiometricHelper.checkCapability(context) }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { viewModel.writeCsvToUri(uri, prefs.currencyCode) }
                    .onSuccess { statusMessage = "Transactions exported to CSV." }
                    .onFailure { statusMessage = "Export failed: ${it.localizedMessage}" }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                }
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
            }
        }

        statusMessage?.let { msg ->
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.primary.copy(alpha = 0.16f))
                        .padding(14.dp),
                ) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, color = colors.primary)
                }
            }
        }

        // Profile / Name
        item {
            MarginCard {
                SettingsNavRow(
                    title = if (prefs.userName.trim().length >= 2) {
                        "Your name: ${prefs.userName.trim()}"
                    } else {
                        "Add your name or nickname"
                    }
                ) {
                    showNameDialog = true
                }
            }
        }

        // Theme
        item {
            MarginCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = prefs.themeMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                                    .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                                    .clickable { viewModel.setThemeMode(mode) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) colors.primary else colors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Currency
        item {
            MarginCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Currency", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CurrencyOption.entries.forEach { cur ->
                            val selected = prefs.currencyCode == cur.code
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                                    .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                                    .clickable { viewModel.setCurrency(cur.code) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = cur.code,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) colors.primary else colors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Date format
        item {
            MarginCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Date format", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateFormatOption.entries.forEach { fmt ->
                            val selected = prefs.dateFormat == fmt
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surfaceElevated)
                                    .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                                    .clickable { viewModel.setDateFormat(fmt) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = fmt.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) colors.primary else colors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Notifications
        item {
            MarginCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reminder notifications", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("Alert on due dates at each reminder's chosen time", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = viewModel::setNotificationsEnabled,
                    )
                }
            }
        }

        // App Lock & Privacy
        item {
            val bioAvailable = biometricCapability == BiometricCapability.AVAILABLE
            MarginCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("App Lock", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                text = when {
                                    prefs.appLockEnabled && prefs.biometricUnlockEnabled && bioAvailable ->
                                        "Protected with fingerprint${if (prefs.hasPinSet) " & 4-digit PIN" else ""}"
                                    prefs.appLockEnabled && prefs.hasPinSet ->
                                        "Protected with 4-digit PIN"
                                    bioAvailable ->
                                        "Lock Margin with fingerprint or 4-digit PIN"
                                    else ->
                                        "No fingerprint enrolled on phone — uses 4-digit PIN until added in phone Settings"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                        Switch(
                            checked = prefs.appLockEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    if (bioAvailable && !prefs.hasPinSet) {
                                        viewModel.enableBiometricOnlyLock()
                                    } else {
                                        showPinSetupDialog = true
                                    }
                                } else {
                                    viewModel.disableAppLock()
                                }
                            },
                        )
                    }

                    if (prefs.appLockEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Fingerprint unlock", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                Text(
                                    text = if (bioAvailable) {
                                        "Use your phone's biometrics to unlock"
                                    } else {
                                        "Add a fingerprint in your phone Settings to enable"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                            }
                            Switch(
                                checked = prefs.biometricUnlockEnabled && bioAvailable,
                                enabled = bioAvailable && (prefs.hasPinSet || !prefs.biometricUnlockEnabled),
                                onCheckedChange = viewModel::setBiometricUnlockEnabled,
                            )
                        }

                        SettingsNavRow(
                            title = if (prefs.hasPinSet) "Change 4-digit PIN" else "Add 4-digit backup PIN",
                        ) {
                            showPinSetupDialog = true
                        }
                    }
                }
            }
        }

        // Management & Data links
        item {
            MarginCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsNavRow("Manage categories", onClick = onOpenCategories)
                    SettingsNavRow("Manage wallets", onClick = onOpenWallets)
                    SettingsNavRow("Export CSV (Save to device)") {
                        saveCsvLauncher.launch("margin-transactions-${LocalDate.now()}.csv")
                    }
                    SettingsNavRow("Share CSV") {
                        scope.launch {
                            val uri = viewModel.createShareCsvUri(prefs.currencyCode)
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Export Margin CSV"))
                        }
                    }
                    SettingsNavRow(
                        title = if (updateState is AppUpdateState.Checking) {
                            "Checking for updates..."
                        } else {
                            "Check for updates (v${BuildConfig.VERSION_NAME})"
                        }
                    ) {
                        viewModel.checkForUpdates()
                    }
                    SettingsNavRow("About Margin") { showAboutDialog = true }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            title = if (prefs.hasPinSet) "Change 4-digit PIN" else "Set 4-digit PIN",
            onDismiss = { showPinSetupDialog = false },
            onPinConfirmed = { pinHash ->
                viewModel.enablePinLock(
                    pinHash = pinHash,
                    enableBiometrics = biometricCapability == BiometricCapability.AVAILABLE,
                )
                showPinSetupDialog = false
            },
        )
    }

    if (showNameDialog) {
        NamePromptDialog(
            initialName = prefs.userName,
            isOnboarding = false,
            onDismiss = { showNameDialog = false },
            onSave = { name ->
                viewModel.setUserName(name)
                showNameDialog = false
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = colors.surface,
            title = { Text("Margin", color = colors.textPrimary) },
            text = {
                Text(
                    "Margin is an offline-first personal finance and budget tracker. All wallets, transactions, budgets, and reminders stay privately on your device.",
                    color = colors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = colors.primary)
                }
            },
        )
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    onClick: () -> Unit,
) {
    val colors = MarginThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
    }
}
