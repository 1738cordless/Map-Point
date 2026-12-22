package com.cordless.mappoint.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.cordless.mappoint.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val downloadUrl: String = "",
    @SerialName("content_type") val contentType: String = ""
)

data class AppReleaseInfo(
    val versionName: String,
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedDate: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateUiState
    data class Downloading(
        val release: AppReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progress: Float,
        val speedBytesPerSec: Long = 0L
    ) : UpdateUiState
    data class ReadyToInstall(val release: AppReleaseInfo, val apkFile: File) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

class AppUpdater(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    @Volatile
    private var activeDownloadCall: Call? = null

    val currentVersion: String
        get() = BuildConfig.VERSION_NAME

    val repoReleasesUrl: String
        get() = "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases"

    suspend fun checkForUpdates(silent: Boolean = false) {
        if (!silent) {
            _state.value = UpdateUiState.Checking
        }

        withContext(Dispatchers.IO) {
            // Use /releases?per_page=5 instead of /releases/latest to avoid GitHub's 404 edge-cache lag
            val apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases?per_page=5"
            val request = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github+json")
                .header("Cache-Control", "no-cache")
                .header("User-Agent", "MapPoint-Android/${BuildConfig.VERSION_NAME}")
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        if (!silent) {
                            _state.value = UpdateUiState.Error("GitHub returned HTTP ${response.code}.")
                        }
                        return@withContext
                    }

                    val bodyStr = response.body?.string().orEmpty()
                    val releases = json.decodeFromString<List<GitHubReleaseDto>>(bodyStr)
                        .filter { !it.draft }

                    val best = releases.firstOrNull { dto ->
                        dto.assets.any { it.name.endsWith(".apk", ignoreCase = true) }
                    } ?: releases.firstOrNull()

                    if (best == null) {
                        if (!silent) _state.value = UpdateUiState.UpToDate(currentVersion)
                        return@withContext
                    }

                    val remoteVersion = normalizeVersion(best.tagName.ifBlank { best.name })
                    val apkAsset = best.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }

                    val releaseInfo = AppReleaseInfo(
                        versionName = remoteVersion,
                        tagName = best.tagName.ifBlank { remoteVersion },
                        title = best.name.ifBlank { "Map Point $remoteVersion" },
                        releaseNotes = best.body
                            .replace(Regex("^#+\\s*", RegexOption.MULTILINE), "")
                            .trim()
                            .ifBlank { "Performance improvements, map updates, and refinements." },
                        htmlUrl = best.htmlUrl.ifBlank { repoReleasesUrl },
                        publishedDate = best.publishedAt.take(10),
                        apkDownloadUrl = apkAsset?.downloadUrl,
                        apkFileName = apkAsset?.name,
                        apkSizeBytes = apkAsset?.size ?: 0L
                    )

                    if (isNewerVersion(remoteVersion, currentVersion)) {
                        // Reuse already-downloaded APK if valid
                        val cached = cachedApkFile(releaseInfo)
                        if (cached.exists() && cached.length() > 1024L &&
                            (releaseInfo.apkSizeBytes <= 0L || cached.length() == releaseInfo.apkSizeBytes)
                        ) {
                            _state.value = UpdateUiState.ReadyToInstall(releaseInfo, cached)
                        } else {
                            _state.value = UpdateUiState.UpdateAvailable(releaseInfo)
                        }
                    } else if (!silent) {
                        _state.value = UpdateUiState.UpToDate(currentVersion)
                    }
                }
            }.onFailure { err ->
                if (!silent) {
                    _state.value = UpdateUiState.Error(
                        err.localizedMessage ?: "Unable to reach GitHub Releases."
                    )
                }
            }
        }
    }

    private fun cachedApkFile(release: AppReleaseInfo): File {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val safeName = (release.apkFileName ?: "Map-Point.${release.versionName}.apk")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        return File(updatesDir, safeName)
    }

    suspend fun downloadUpdate(release: AppReleaseInfo) {
        val url = release.apkDownloadUrl
        if (url.isNullOrBlank()) {
            _state.value = UpdateUiState.Error("No APK asset attached to ${release.tagName}.")
            return
        }

        withContext(Dispatchers.IO) {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { it.delete() }
            val targetFile = cachedApkFile(release)

            _state.value = UpdateUiState.Downloading(
                release = release,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes,
                progress = 0f,
                speedBytesPerSec = 0L
            )

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "MapPoint-Android/${BuildConfig.VERSION_NAME}")
                .build()

            val call = client.newCall(request)
            activeDownloadCall = call

            runCatching {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Download failed (HTTP ${response.code})")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty APK response")
                    val total = body.contentLength().takeIf { it > 0 } ?: release.apkSizeBytes
                    val startMs = System.currentTimeMillis()

                    body.byteStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(32 * 1024)
                            var downloaded = 0L
                            var lastEmit = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                if (now - lastEmit >= 100L || (total > 0 && downloaded >= total)) {
                                    lastEmit = now
                                    val elapsedSec = ((now - startMs).coerceAtLeast(1L)) / 1000.0
                                    val speed = (downloaded / elapsedSec).toLong()
                                    val progress = if (total > 0) {
                                        (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    _state.value = UpdateUiState.Downloading(
                                        release = release,
                                        downloadedBytes = downloaded,
                                        totalBytes = total,
                                        progress = progress,
                                        speedBytesPerSec = speed
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!targetFile.exists() || targetFile.length() < 1024L) {
                        throw IllegalStateException("Downloaded APK appears incomplete.")
                    }

                    _state.value = UpdateUiState.ReadyToInstall(release, targetFile)
                }
            }.onFailure { err ->
                targetFile.delete()
                if (call.isCanceled()) {
                    _state.value = UpdateUiState.UpdateAvailable(release)
                } else {
                    _state.value = UpdateUiState.Error(
                        err.localizedMessage ?: "Failed to download update."
                    )
                }
            }
            activeDownloadCall = null
        }
    }

    fun cancelDownload() {
        activeDownloadCall?.cancel()
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }.onFailure { err ->
                _state.value = UpdateUiState.Error(err.localizedMessage ?: "Cannot open Android install settings.")
            }
        }
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        }.getOrElse { err ->
            _state.value = UpdateUiState.Error(err.localizedMessage ?: "Could not launch Android installer.")
            false
        }
    }

    fun openReleasePage(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun resetIfFinished() {
        if (_state.value is UpdateUiState.UpToDate || _state.value is UpdateUiState.Error) {
            _state.value = UpdateUiState.Idle
        }
    }

    companion object {
        fun normalizeVersion(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V")

        fun isNewerVersion(remote: String, local: String): Boolean {
            val rParts = normalizeVersion(remote).split("-", "+")[0]
                .split(".").mapNotNull { it.toIntOrNull() }
            val lParts = normalizeVersion(local).split("-", "+")[0]
                .split(".").mapNotNull { it.toIntOrNull() }
            val maxLen = maxOf(rParts.size, lParts.size)
            for (i in 0 until maxLen) {
                val r = rParts.getOrElse(i) { 0 }
                val l = lParts.getOrElse(i) { 0 }
                if (r != l) return r > l
            }
            return false
        }
    }
}
