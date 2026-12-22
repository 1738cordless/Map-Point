package com.cordless.mappoint.desktop

import com.cordless.mappoint.data.updater.AppReleaseInfo
import com.cordless.mappoint.data.updater.GitHubReleaseDto
import com.cordless.mappoint.data.updater.UpdateUiState
import com.cordless.mappoint.platform.openUrlInBrowser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.awt.Desktop
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class DesktopAppUpdater(
    val currentVersion: String = "1.2.0",
    private val githubOwner: String = "1738cordless",
    private val githubRepo: String = "Map-Point"
) {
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

    val repoReleasesUrl: String
        get() = "https://github.com/$githubOwner/$githubRepo/releases"

    private val updatesDir: File by lazy {
        val localAppData = System.getenv("LOCALAPPDATA") ?: System.getProperty("user.home") ?: "."
        File(localAppData, "MapPoint/updates").apply { mkdirs() }
    }

    suspend fun checkForUpdates(silent: Boolean = false) {
        if (!silent) _state.value = UpdateUiState.Checking
        withContext(Dispatchers.IO) {
            try {
                val url = "https://api.github.com/repos/$githubOwner/$githubRepo/releases?per_page=5"
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "MapPoint-Windows/$currentVersion")
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        if (!silent) _state.value = UpdateUiState.Error("Update server returned HTTP ${resp.code}")
                        return@withContext
                    }
                    val body = resp.body?.string().orEmpty()
                    val releases = json.decodeFromString<List<GitHubReleaseDto>>(body)
                    val latest = releases.firstOrNull { !it.draft && !it.prerelease } ?: releases.firstOrNull()
                    if (latest == null) {
                        if (!silent) _state.value = UpdateUiState.UpToDate(currentVersion)
                        return@withContext
                    }

                    val remoteVer = latest.tagName.trim().removePrefix("v").removePrefix("V")
                    val winAsset = latest.assets.firstOrNull {
                        it.name.endsWith(".exe", ignoreCase = true) ||
                            (it.name.contains("windows", ignoreCase = true) && it.name.endsWith(".zip", ignoreCase = true))
                    }

                    val info = AppReleaseInfo(
                        versionName = remoteVer,
                        tagName = latest.tagName,
                        title = latest.name.ifBlank { "Map Point $remoteVer" },
                        releaseNotes = latest.body.ifBlank { "Bug fixes and map improvements." },
                        htmlUrl = latest.htmlUrl.ifBlank { repoReleasesUrl },
                        publishedDate = latest.publishedAt.take(10),
                        apkDownloadUrl = winAsset?.downloadUrl,
                        apkFileName = winAsset?.name,
                        apkSizeBytes = winAsset?.size ?: 0L
                    )

                    if (isNewerVersion(remoteVer, currentVersion)) {
                        _state.value = UpdateUiState.UpdateAvailable(info)
                    } else if (!silent) {
                        _state.value = UpdateUiState.UpToDate(currentVersion)
                    }
                }
            } catch (e: Throwable) {
                if (!silent) _state.value = UpdateUiState.Error(e.message ?: "Unable to check for updates")
            }
        }
    }

    suspend fun downloadUpdate(release: AppReleaseInfo) {
        val url = release.apkDownloadUrl ?: run {
            openReleasePage(release.htmlUrl)
            return
        }
        val fileName = release.apkFileName ?: "Map-Point.${release.versionName}-windows.zip"
        val destFile = File(updatesDir, fileName)

        withContext(Dispatchers.IO) {
            try {
                _state.value = UpdateUiState.Downloading(release, 0L, release.apkSizeBytes, 0f)
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "MapPoint-Windows/$currentVersion")
                    .build()
                val call = client.newCall(req)
                activeDownloadCall = call

                call.execute().use { resp ->
                    if (!resp.isSuccessful) {
                        _state.value = UpdateUiState.Error("Download failed (HTTP ${resp.code})")
                        return@withContext
                    }
                    val body = resp.body ?: run {
                        _state.value = UpdateUiState.Error("Empty download stream")
                        return@withContext
                    }
                    val total = if (body.contentLength() > 0) body.contentLength() else release.apkSizeBytes
                    val tmpFile = File(updatesDir, "$fileName.part")
                    var downloaded = 0L
                    var lastTickMs = System.currentTimeMillis()
                    var lastTickBytes = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tmpFile).use { output ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read < 0) break
                                output.write(buf, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastTickMs >= 120L || downloaded == total) {
                                    val elapsed = (now - lastTickMs).coerceAtLeast(1L)
                                    val speed = ((downloaded - lastTickBytes) * 1000L) / elapsed
                                    val progress = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                    _state.value = UpdateUiState.Downloading(release, downloaded, total, progress, speed)
                                    lastTickMs = now
                                    lastTickBytes = downloaded
                                }
                            }
                        }
                    }

                    tmpFile.copyTo(destFile, overwrite = true)
                    tmpFile.delete()
                    _state.value = UpdateUiState.ReadyToInstall(release, destFile)
                }
            } catch (e: Throwable) {
                if (activeDownloadCall?.isCanceled() == true) {
                    _state.value = UpdateUiState.UpdateAvailable(release)
                } else {
                    _state.value = UpdateUiState.Error(e.message ?: "Download failed")
                }
            } finally {
                activeDownloadCall = null
            }
        }
    }

    fun cancelDownload() {
        activeDownloadCall?.cancel()
    }

    fun openDownloadedUpdate(file: File) {
        runCatching {
            if (file.extension.equals("exe", ignoreCase = true)) {
                ProcessBuilder(file.absolutePath).start()
            } else if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(file.parentFile ?: file)
            }
        }
    }

    fun openReleasePage(url: String = repoReleasesUrl) {
        openUrlInBrowser(url)
    }

    fun resetIfFinished() {
        val cur = _state.value
        if (cur is UpdateUiState.UpToDate || cur is UpdateUiState.Error) {
            _state.value = UpdateUiState.Idle
        }
    }

    private fun isNewerVersion(remote: String, local: String): Boolean {
        val rParts = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val lParts = local.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}
