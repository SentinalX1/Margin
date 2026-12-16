package com.example.margin.ui.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.margin.BuildConfig
import com.example.margin.R
import com.example.margin.data.repository.AppUpdateRepository
import com.example.margin.data.repository.AppUpdateState
import com.example.margin.data.repository.ReleaseInfo
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.tabular
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MajorUpdateScreen(
    state: AppUpdateState,
    release: ReleaseInfo,
    updateRepository: AppUpdateRepository,
    onDownload: (ReleaseInfo) -> Unit,
    onDismissForLater: (ReleaseInfo) -> Unit,
) {
    val colors = MarginThemeTokens.colors
    var pendingInstallFile by remember { mutableStateOf<File?>(null) }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        val file = pendingInstallFile
        if (file != null && updateRepository.canRequestPackageInstalls()) {
            updateRepository.markInstallingAndLaunch(release, file)
            pendingInstallFile = null
        }
    }

    fun triggerInstall(apkFile: File) {
        if (updateRepository.canRequestPackageInstalls()) {
            updateRepository.markInstallingAndLaunch(release, apkFile)
        } else {
            pendingInstallFile = apkFile
            unknownSourcesLauncher.launch(updateRepository.buildUnknownSourcesSettingsIntent())
        }
    }

    val canDismissWithBack = state !is AppUpdateState.Downloading && state !is AppUpdateState.Installing
    BackHandler(enabled = true) {
        if (canDismissWithBack) {
            onDismissForLater(release)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Responsive full-bleed background image
        Image(
            painter = painterResource(id = R.drawable.bg_major_update),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle gradient scrim so typography & controls remain legible on any screen size
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xB30C1210),
                            Color(0x660C1210),
                            Color(0xCC0C1210),
                            Color(0xF20C1210),
                        )
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: back/later button + Major Update pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canDismissWithBack) {
                    IconButton(
                        onClick = { onDismissForLater(release) },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0x66141D19)),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Update later",
                            tint = Color(0xFFF2EFE8),
                        )
                    }
                } else {
                    Spacer(Modifier.size(42.dp))
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x80141D19))
                        .border(1.dp, Color(0x4DD4B36A), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFD4B36A),
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "Major Update · ${release.tagName}",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = Color(0xFFF2EFE8),
                    )
                }
            }

            // Middle content: headline + version transition + release notes
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 24.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = "A new chapter\nfor Margin",
                    style = MaterialTheme.typography.displayLarge,
                    color = Color(0xFFF2EFE8),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "v${BuildConfig.VERSION_NAME}  ->  ${release.tagName}",
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    color = Color(0xFF9DB8A3),
                )
                if (release.releaseNotes.isNotBlank()) {
                    Spacer(Modifier.height(18.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0x99141D19))
                            .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(22.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "What's new",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFD4B36A),
                        )
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFF2EFE8).copy(alpha = 0.92f),
                        )
                    }
                }
            }

            // Bottom morphing action area: Download button -> Progress -> Installing
            AnimatedContent(
                targetState = state,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "majorUpdateActionMorph",
            ) { current ->
                when (current) {
                    is AppUpdateState.Downloading -> {
                        val pct = (current.progress * 100f).roundToInt()
                        val downloadedMb = String.format(Locale.US, "%.1f", current.bytesDownloaded / (1024.0 * 1024.0))
                        val totalMb = if (current.totalBytes > 0L) {
                            String.format(Locale.US, "%.1f", current.totalBytes / (1024.0 * 1024.0))
                        } else null

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xCC141D19))
                                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(22.dp))
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Download in progress...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFF2EFE8),
                                )
                                if (current.totalBytes > 0L) {
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.titleMedium.tabular(),
                                        color = Color(0xFF9DB8A3),
                                    )
                                }
                            }
                            if (current.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { current.progress },
                                    modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape),
                                    color = Color(0xFF9DB8A3),
                                    trackColor = Color(0xFF23302A),
                                    strokeCap = StrokeCap.Round,
                                )
                                Text(
                                    text = "$downloadedMb / $totalMb MB",
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                    color = Color(0xFF8A9A90),
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape),
                                    color = Color(0xFF9DB8A3),
                                    trackColor = Color(0xFF23302A),
                                    strokeCap = StrokeCap.Round,
                                )
                                Text(
                                    text = "$downloadedMb MB downloaded",
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                    color = Color(0xFF8A9A90),
                                )
                            }
                        }
                    }

                    is AppUpdateState.Installing -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xCC141D19))
                                .border(1.dp, Color(0x4D9DB8A3), RoundedCornerShape(22.dp))
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Installation in progress",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFF2EFE8),
                            )
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape),
                                color = Color(0xFFD4B36A),
                                trackColor = Color(0xFF23302A),
                                strokeCap = StrokeCap.Round,
                            )
                            Text(
                                text = "Almost there — please do not close the app.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF9DB8A3),
                            )
                            TextButton(
                                onClick = { triggerInstall(current.apkFile) },
                                modifier = Modifier.align(Alignment.End),
                            ) {
                                Text("Reopen installer", color = Color(0xFFD4B36A))
                            }
                        }
                    }

                    is AppUpdateState.ReadyToInstall -> {
                        val needsPermission = !updateRepository.canRequestPackageInstalls()
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (needsPermission) {
                                    "Download complete. Allow \"Install unknown apps\" for Margin to finish."
                                } else {
                                    "Almost there — tap below to install ${release.tagName}."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF9DB8A3),
                            )
                            Button(
                                onClick = { triggerInstall(current.apkFile) },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF9DB8A3),
                                    contentColor = Color(0xFF0B1410),
                                ),
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                            ) {
                                Text(
                                    text = if (needsPermission) "Allow & Install" else "Install now",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            OutlinedButton(
                                onClick = { onDismissForLater(release) },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text("Update later", color = Color(0xFFF2EFE8))
                            }
                        }
                    }

                    is AppUpdateState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = current.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.coral,
                            )
                            Button(
                                onClick = { onDownload(release) },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF9DB8A3),
                                    contentColor = Color(0xFF0B1410),
                                ),
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                            ) {
                                Text(
                                    text = "Retry download",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onDownload(release) },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF9DB8A3),
                                    contentColor = Color(0xFF0B1410),
                                ),
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = "Download update",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            OutlinedButton(
                                onClick = { onDismissForLater(release) },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text("Update later", color = Color(0xFFF2EFE8))
                            }
                        }
                    }
                }
            }
        }
    }
}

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
            updateRepository.markInstallingAndLaunch(
                release = (state as? AppUpdateState.ReadyToInstall)?.release ?: return@rememberLauncherForActivityResult,
                apkFile = file,
            )
            pendingInstallFile = null
        }
    }

    fun triggerInstall(release: ReleaseInfo, apkFile: File) {
        if (updateRepository.canRequestPackageInstalls()) {
            updateRepository.markInstallingAndLaunch(release, apkFile)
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
                        onClick = { triggerInstall(state.release, state.apkFile) },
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

        is AppUpdateState.Installing -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = colors.surface,
                title = { Text("Installing ${state.release.tagName}", color = colors.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = colors.primary,
                            trackColor = colors.surfaceElevated,
                            strokeCap = StrokeCap.Round,
                        )
                        Text(
                            text = "Installation in progress — please do not close the app.",
                            color = colors.textSecondary,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { triggerInstall(state.release, state.apkFile) }) {
                        Text("Reopen installer", color = colors.primary)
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
