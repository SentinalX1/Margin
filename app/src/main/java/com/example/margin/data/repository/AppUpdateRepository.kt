package com.example.margin.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.margin.BuildConfig
import com.example.margin.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val isMajor: Boolean = false,
)

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data object UpToDate : AppUpdateState
    data class Available(val release: ReleaseInfo) : AppUpdateState
    data class Downloading(
        val release: ReleaseInfo,
        val bytesDownloaded: Long,
        val totalBytes: Long,
    ) : AppUpdateState {
        val progress: Float
            get() = if (totalBytes <= 0L) 0f else (bytesDownloaded.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
    }
    data class ReadyToInstall(val release: ReleaseInfo, val apkFile: File) : AppUpdateState
    data class Installing(val release: ReleaseInfo, val apkFile: File) : AppUpdateState
    data class Error(val message: String, val failedRelease: ReleaseInfo? = null) : AppUpdateState
}

class AppUpdateRepository(private val context: Context) {

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    suspend fun checkForUpdate(
        silentIfOffline: Boolean = false,
        preferences: UserPreferences? = null,
    ) {
        if (_state.value is AppUpdateState.Downloading || _state.value is AppUpdateState.Installing) return
        _state.value = AppUpdateState.Checking

        val result = withContext(Dispatchers.IO) {
            runCatching {
                val release = fetchLatestRelease()
                val cachedApk = if (release != null && isNewerVersion(release.versionName, BuildConfig.VERSION_NAME)) {
                    findCompleteCachedApk(release)
                } else {
                    // Installed version is current (or no release found); clear any leftover cached APKs
                    clearCachedUpdates()
                    null
                }
                release to cachedApk
            }
        }

        result.onSuccess { (release, cachedApk) ->
            if (release == null || !isNewerVersion(release.versionName, BuildConfig.VERSION_NAME)) {
                _state.value = if (silentIfOffline) AppUpdateState.Idle else AppUpdateState.UpToDate
            } else if (silentIfOffline && release.isMajor && preferences != null && !preferences.shouldShowMajorUpdate(release.tagName)) {
                // Respect the 24-hour cooldown for automatic prompts after the user pressed Back
                _state.value = AppUpdateState.Idle
            } else {
                _state.value = if (cachedApk != null) {
                    AppUpdateState.ReadyToInstall(release, cachedApk)
                } else {
                    AppUpdateState.Available(release)
                }
            }
        }.onFailure { err ->
            _state.value = if (silentIfOffline) {
                AppUpdateState.Idle
            } else {
                AppUpdateState.Error(err.localizedMessage ?: "Unable to check for updates")
            }
        }
    }

    suspend fun downloadUpdate(release: ReleaseInfo) {
        if (_state.value is AppUpdateState.Downloading || _state.value is AppUpdateState.Installing) return

        val existingApk = withContext(Dispatchers.IO) { findCompleteCachedApk(release) }
        if (existingApk != null) {
            if (release.isMajor && canRequestPackageInstalls()) {
                _state.value = AppUpdateState.Installing(release, existingApk)
                launchApkInstaller(existingApk)
            } else {
                _state.value = AppUpdateState.ReadyToInstall(release, existingApk)
            }
            return
        }

        _state.value = AppUpdateState.Downloading(release, 0L, release.apkSizeBytes)

        val result = withContext(Dispatchers.IO) {
            runCatching {
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                val targetFile = File(updatesDir, "Margin-${release.tagName}.apk")
                val partFile = File(updatesDir, "Margin-${release.tagName}.apk.part")
                updatesDir.listFiles()?.forEach { file ->
                    if (file.name != targetFile.name) file.delete()
                }

                val conn = (URL(release.apkDownloadUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("Accept", "application/octet-stream")
                }
                conn.connect()
                if (conn.responseCode !in 200..299) {
                    error("Download failed (HTTP ${conn.responseCode})")
                }

                val total = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
                var downloaded = 0L
                val buffer = ByteArray(8192)
                conn.inputStream.use { input ->
                    partFile.outputStream().use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            _state.value = AppUpdateState.Downloading(release, downloaded, total)
                        }
                    }
                }
                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }
                targetFile
            }
        }

        result.onSuccess { file ->
            if (release.isMajor && canRequestPackageInstalls()) {
                _state.value = AppUpdateState.Installing(release, file)
                launchApkInstaller(file)
            } else {
                _state.value = AppUpdateState.ReadyToInstall(release, file)
            }
        }.onFailure { err ->
            _state.value = AppUpdateState.Error(
                message = err.localizedMessage ?: "Download failed",
                failedRelease = release,
            )
        }
    }

    fun markInstallingAndLaunch(release: ReleaseInfo, apkFile: File) {
        _state.value = AppUpdateState.Installing(release, apkFile)
        launchApkInstaller(apkFile)
    }

    fun canRequestPackageInstalls(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun buildUnknownSourcesSettingsIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))

    fun launchApkInstaller(apkFile: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun dismissDialogState() {
        if (_state.value !is AppUpdateState.Downloading) {
            _state.value = AppUpdateState.Idle
        }
    }

    private fun clearCachedUpdates() {
        File(context.cacheDir, "updates").deleteRecursively()
    }

    private fun findCompleteCachedApk(release: ReleaseInfo): File? {
        val updatesDir = File(context.cacheDir, "updates")
        val targetFile = File(updatesDir, "Margin-${release.tagName}.apk")
        if (!targetFile.exists() || !targetFile.isFile) return null
        val size = targetFile.length()
        if (size <= 0L) return null
        if (release.apkSizeBytes > 0L && size != release.apkSizeBytes) return null
        return targetFile
    }

    private fun fetchLatestRelease(): ReleaseInfo? {
        val conn = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Margin-Android/${BuildConfig.VERSION_NAME}")
        }
        conn.connect()
        if (conn.responseCode == 404) return null
        if (conn.responseCode !in 200..299) {
            error("GitHub returned HTTP ${conn.responseCode}")
        }

        val jsonText = conn.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(jsonText)
        val tagName = json.optString("tag_name")
        if (tagName.isBlank()) return null

        val assets = json.optJSONArray("assets") ?: return null
        var apkUrl: String? = null
        var apkSize = 0L
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            val name = asset.optString("name")
            if (name.endsWith(".apk", ignoreCase = true)) {
                apkUrl = asset.optString("browser_download_url")
                apkSize = asset.optLong("size", 0L)
                break
            }
        }
        if (apkUrl.isNullOrBlank()) return null

        val releaseTitle = json.optString("name").trim()
        val rawBody = json.optString("body").trim()
        val isMajor = detectMajorUpdate(
            remoteVersion = tagName,
            currentVersion = BuildConfig.VERSION_NAME,
            releaseTitle = releaseTitle,
            releaseNotes = rawBody,
        )

        return ReleaseInfo(
            tagName = tagName,
            versionName = tagName.removePrefix("v").removePrefix("V"),
            releaseNotes = cleanReleaseNotes(rawBody),
            apkDownloadUrl = apkUrl,
            apkSizeBytes = apkSize,
            isMajor = isMajor,
        )
    }

    companion object {
        private const val LATEST_RELEASE_URL = "https://api.github.com/repos/SentinalX1/Margin/releases/latest"

        fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
            val remoteParts = parseSemverParts(remoteVersion)
            val currentParts = parseSemverParts(currentVersion)
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }
            return false
        }

        fun detectMajorUpdate(
            remoteVersion: String,
            currentVersion: String,
            releaseTitle: String,
            releaseNotes: String,
        ): Boolean {
            val remoteMajor = parseSemverParts(remoteVersion).firstOrNull() ?: 0
            val currentMajor = parseSemverParts(currentVersion).firstOrNull() ?: 0
            if (remoteMajor > currentMajor) return true

            val combined = "$releaseTitle\n$releaseNotes"
            return combined.contains("[MAJOR]", ignoreCase = true) ||
                combined.contains("<!-- major -->", ignoreCase = true)
        }

        fun cleanReleaseNotes(raw: String): String {
            return raw
                .replace("<!-- major -->", "", ignoreCase = true)
                .replace("[MAJOR]", "", ignoreCase = true)
                .trim()
        }

        private fun parseSemverParts(raw: String): List<Int> {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
            return cleaned.split('.').map { it.toIntOrNull() ?: 0 }
        }
    }
}
