package com.example.margin.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.margin.BuildConfig
import com.example.margin.data.repository.AppUpdateRepository
import com.example.margin.data.repository.AppUpdateState
import com.example.margin.data.repository.ReleaseInfo
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.tabular
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun InAppUpdateDialog(
    state: AppUpdateState,
    updateRepository: AppUpdateRepository,
    onDownload: (ReleaseInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MarginThemeTokens.colors
    var pendingInstallFile by remember { mutableStateOf<File?>(null) }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        val file = pendingInstallFile
        if (file != null && updateRepository.canRequestPackageInstalls()) {
            updateRepository.launchApkInstaller(file)
            pendingInstallFile = null
        }
    }

    fun triggerInstall(apkFile: File) {
        if (updateRepository.canRequestPackageInstalls()) {
            updateRepository.launchApkInstaller(apkFile)
        } else {
            pendingInstallFile = apkFile
            unknownSourcesLauncher.launch(updateRepository.buildUnknownSourcesSettingsIntent())
        }
    }

    when (state) {
        AppUpdateState.Idle, AppUpdateState.Checking -> Unit

        AppUpdateState.UpToDate -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = colors.surface,
                title = { Text("You're up to date", color = colors.textPrimary) },
                text = {
                    Text(
                        "Margin v${BuildConfig.VERSION_NAME} is the latest release.",
                        color = colors.textSecondary,
                    )
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) {
                        Text("OK", color = colors.primary)
                    }
                },
            )
        }

        is AppUpdateState.Available -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = colors.surface,
                title = { Text("Update available (${state.release.tagName})", color = colors.textPrimary) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Installed: v${BuildConfig.VERSION_NAME}  ->  New: ${state.release.tagName}",
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = colors.primary,
                        )
                        if (state.release.releaseNotes.isNotBlank()) {
                            Text(
                                text = state.release.releaseNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onDownload(state.release) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    ) {
                        Text("Download & Install")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Later", color = colors.textSecondary)
                    }
                },
            )
        }

        is AppUpdateState.Downloading -> {
            val pct = (state.progress * 100f).roundToInt()
            val downloadedMb = String.format(Locale.US, "%.1f", state.bytesDownloaded / (1024.0 * 1024.0))
            val totalMb = if (state.totalBytes > 0L) {
                String.format(Locale.US, "%.1f", state.totalBytes / (1024.0 * 1024.0))
            } else null

            AlertDialog(
                onDismissRequest = {},
                containerColor = colors.surface,
                title = { Text("Downloading ${state.release.tagName}", color = colors.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (state.totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = { state.progress },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                color = colors.primary,
                                trackColor = colors.surfaceElevated,
                                strokeCap = StrokeCap.Round,
                            )
                            Text(
                                text = "$pct% · $downloadedMb / $totalMb MB",
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                                color = colors.textSecondary,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                color = colors.primary,
                                trackColor = colors.surfaceElevated,
                                strokeCap = StrokeCap.Round,
                            )
                            Text(
                                text = "$downloadedMb MB downloaded...",
                                style = MaterialTheme.typography.bodyMedium.tabular(),
                                color = colors.textSecondary,
                            )
                        }
                    }
                },
                confirmButton = {},
            )
        }

        is AppUpdateState.ReadyToInstall -> {
            val needsPermission = !updateRepository.canRequestPackageInstalls()
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = colors.surface,
                title = { Text("Ready to install ${state.release.tagName}", color = colors.textPrimary) },
                text = {
                    Text(
                        text = if (needsPermission) {
                            "Allow \"Install unknown apps\" for Margin when prompted, then confirm the update."
                        } else {
                            "Download complete. Tap Install now to update Margin."
                        },
                        color = colors.textSecondary,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { triggerInstall(state.apkFile) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    ) {
                        Text(if (needsPermission) "Allow & Install" else "Install now")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Later", color = colors.textSecondary)
                    }
                },
            )
        }

        is AppUpdateState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = colors.surface,
                title = { Text("Update error", color = colors.textPrimary) },
                text = { Text(state.message, color = colors.textSecondary) },
                confirmButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = colors.primary)
                    }
                },
            )
        }
    }
}
