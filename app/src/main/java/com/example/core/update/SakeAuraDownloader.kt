package com.example.core.update

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.di.AegisContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.lang.ref.WeakReference
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

data class SakeAuraReleaseInfo(
    val versionTag: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long = 0L,
    val expectedSha256: String? = null
)

sealed class SakeAuraDownloadState {
    data object Idle : SakeAuraDownloadState()
    data object Checking : SakeAuraDownloadState()
    data class Downloading(
        val progress: Float?,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val versionLabel: String = ""
    ) : SakeAuraDownloadState()
    data object Verifying : SakeAuraDownloadState()
    data class ReadyToInstall(
        val apkFile: File,
        val versionLabel: String = "",
        val needsInstallPermission: Boolean = false
    ) : SakeAuraDownloadState()
    data object Installing : SakeAuraDownloadState()
    data class Failed(val message: String) : SakeAuraDownloadState()
}

/**
 * Dedicated downloader & launcher for the standalone GeckoView SakeAura browser app
 * hosted on GitHub at Ahsantcr/sakeAura (package: com.ahsantcr.sakeaura).
 */
object SakeAuraDownloader {
    private const val TAG = "SakeAuraDownloader"
    const val SAKEAURA_PACKAGE_NAME = "com.ahsantcr.sakeaura"
    const val GITHUB_OWNER = "Ahsantcr"
    const val GITHUB_REPO = "sakeAura"
    const val GITHUB_RELEASES_WEB_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"
    private const val GITHUB_LATEST_RELEASE_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    private const val GITHUB_ALL_RELEASES_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=10"

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Unhandled SakeAura download error", throwable)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    private val _isInstalled = MutableStateFlow(false)
    val isInstalled: StateFlow<Boolean> = _isInstalled.asStateFlow()

    private val _installedVersion = MutableStateFlow<String?>(null)
    val installedVersion: StateFlow<String?> = _installedVersion.asStateFlow()

    private val _downloadState = MutableStateFlow<SakeAuraDownloadState>(SakeAuraDownloadState.Idle)
    val downloadState: StateFlow<SakeAuraDownloadState> = _downloadState.asStateFlow()

    private val _latestRelease = MutableStateFlow<SakeAuraReleaseInfo?>(null)
    val latestRelease: StateFlow<SakeAuraReleaseInfo?> = _latestRelease.asStateFlow()

    private val _updateAvailable = MutableStateFlow(false)
    val updateAvailable: StateFlow<Boolean> = _updateAvailable.asStateFlow()

    private val _availableUpdateVersion = MutableStateFlow<String?>(null)
    val availableUpdateVersion: StateFlow<String?> = _availableUpdateVersion.asStateFlow()

    @Volatile
    private var lastUpdateCheckMillis: Long = 0L

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var pendingApkFile: File? = null

    @Volatile
    private var lastActivityRef: WeakReference<Activity>? = null

    private const val UPDATE_CHECK_COOLDOWN_MS = 15L * 60L * 1000L

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private fun rememberUiActivity(context: Context?) {
        val activity = context?.findActivity() ?: return
        if (!activity.isFinishing && !activity.isDestroyed) {
            lastActivityRef = WeakReference(activity)
        }
    }

    private fun resolveLaunchContext(fallback: Context): Context {
        fallback.findActivity()?.takeIf { !it.isFinishing && !it.isDestroyed }?.let { return it }
        lastActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }?.let { return it }
        return fallback.applicationContext
    }

    fun isSakeAuraInstalled(context: Context): Boolean {
        return getInstalledPackageInfo(context) != null
    }

    fun getInstalledVersion(context: Context): String? {
        return getInstalledPackageInfo(context)?.versionName
    }

    fun refreshInstallStatus(context: Context): Boolean {
        val previousVersion = _installedVersion.value
        val info = getInstalledPackageInfo(context)
        val installed = info != null
        val newVersion = info?.versionName
        _isInstalled.value = installed
        _installedVersion.value = newVersion
        if (installed) {
            val latestVer = _availableUpdateVersion.value
            if (!latestVer.isNullOrBlank() && !isNewerVersion(newVersion, latestVer)) {
                _updateAvailable.value = false
                _availableUpdateVersion.value = null
            }
            val versionChanged = previousVersion != null && previousVersion != newVersion
            if (versionChanged || activeJob?.isActive != true) {
                if (versionChanged) {
                    pendingApkFile = null
                    _downloadState.value = SakeAuraDownloadState.Idle
                } else if (_downloadState.value is SakeAuraDownloadState.Installing) {
                    pendingApkFile = null
                    _downloadState.value = SakeAuraDownloadState.Idle
                }
            }
        } else {
            _updateAvailable.value = false
            _availableUpdateVersion.value = null
        }
        return installed
    }

    internal fun isNewerVersion(installedVersion: String?, candidateTag: String?): Boolean {
        if (candidateTag.isNullOrBlank()) return false
        val cleanCandidate = cleanVersionTag(candidateTag)
        if (cleanCandidate.isBlank()) return false
        if (installedVersion.isNullOrBlank()) return true
        val cleanInstalled = cleanVersionTag(installedVersion)
        if (cleanInstalled.isBlank()) return true
        return compareVersions(cleanCandidate, cleanInstalled) > 0
    }

    fun evaluateUpdateAvailability(installedVersion: String?, release: SakeAuraReleaseInfo) {
        val newer = !installedVersion.isNullOrBlank() &&
            !release.apkDownloadUrl.isNullOrBlank() &&
            isNewerVersion(installedVersion, release.versionTag)
        _latestRelease.value = release
        _updateAvailable.value = newer
        _availableUpdateVersion.value = if (newer) cleanVersionTag(release.versionTag) else null
    }

    fun checkForUpdateIfInstalled(context: Context, force: Boolean = false) {
        val appCtx = context.applicationContext
        if (!refreshInstallStatus(appCtx)) return
        val now = System.currentTimeMillis()
        if (!force && now - lastUpdateCheckMillis < UPDATE_CHECK_COOLDOWN_MS) return
        if (activeJob?.isActive == true) return
        lastUpdateCheckMillis = now
        val currentVersion = _installedVersion.value
        scope.launch {
            val result = fetchLatestRelease(appCtx)
            result.onSuccess { release ->
                evaluateUpdateAvailability(currentVersion, release)
            }
        }
    }

    private fun getInstalledPackageInfo(context: Context): PackageInfo? {
        return try {
            val pm = context.applicationContext.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(SAKEAURA_PACKAGE_NAME, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(SAKEAURA_PACKAGE_NAME, 0)
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun triggerPrimaryAction(context: Context) {
        rememberUiActivity(context)
        if (refreshInstallStatus(context)) {
            launchSakeAura(context)
            return
        }
        val currentState = _downloadState.value
        if (currentState is SakeAuraDownloadState.ReadyToInstall && currentState.apkFile.exists()) {
            installApk(context, currentState.apkFile, currentState.versionLabel)
            return
        }
        if (currentState is SakeAuraDownloadState.Checking ||
            currentState is SakeAuraDownloadState.Downloading ||
            currentState is SakeAuraDownloadState.Verifying
        ) {
            return
        }
        startDownloadAndInstall(context)
    }

    fun launchSakeAura(context: Context, targetUrl: String? = null): Boolean {
        val appCtx = context.applicationContext
        val launchCtx = resolveLaunchContext(context)
        return try {
            runCatching {
                AegisContainer.getInstance(appCtx).preferences.beginAuthorizedExternalFlow()
            }
            val pm = appCtx.packageManager
            val intent = if (!targetUrl.isNullOrBlank()) {
                Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                    setPackage(SAKEAURA_PACKAGE_NAME)
                }
            } else {
                pm.getLaunchIntentForPackage(SAKEAURA_PACKAGE_NAME)
            }
            if (intent == null) {
                Toast.makeText(appCtx, "SakeAura browser is not installed yet.", Toast.LENGTH_SHORT).show()
                return false
            }
            if (launchCtx !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launchCtx.startActivity(intent)
            true
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to launch SakeAura", t)
            Toast.makeText(appCtx, "Unable to open SakeAura browser.", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun cancelDownload() {
        activeJob?.cancel()
        activeJob = null
        val cur = _downloadState.value
        if (cur is SakeAuraDownloadState.Checking ||
            cur is SakeAuraDownloadState.Downloading ||
            cur is SakeAuraDownloadState.Verifying
        ) {
            _downloadState.value = SakeAuraDownloadState.Idle
        }
    }

    fun retryPendingInstallIfAuthorized(context: Context) {
        rememberUiActivity(context)
        if (refreshInstallStatus(context)) return
        val state = _downloadState.value
        val file = pendingApkFile ?: (state as? SakeAuraDownloadState.ReadyToInstall)?.apkFile ?: return
        if (!file.exists()) return
        if (state is SakeAuraDownloadState.ReadyToInstall && state.needsInstallPermission) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()) {
                installApk(context, file, state.versionLabel)
            }
        }
    }

    fun startDownloadAndInstall(context: Context) {
        rememberUiActivity(context)
        val appCtx = context.applicationContext
        if (activeJob?.isActive == true) return

        activeJob = scope.launch {
            try {
                _downloadState.value = SakeAuraDownloadState.Checking
                val releaseResult = fetchLatestRelease(appCtx)
                val release = releaseResult.getOrElse { err ->
                    _downloadState.value = SakeAuraDownloadState.Failed(
                        err.message ?: "Unable to reach Ahsantcr/sakeAura releases."
                    )
                    return@launch
                }
                _latestRelease.value = release

                val apkUrl = release.apkDownloadUrl
                if (apkUrl.isNullOrBlank()) {
                    _downloadState.value = SakeAuraDownloadState.Failed(
                        "No SakeAura APK release found yet in $GITHUB_OWNER/$GITHUB_REPO."
                    )
                    return@launch
                }

                val cleanVer = cleanVersionTag(release.versionTag).ifBlank { "latest" }
                val downloadResult = downloadApkResumable(
                    context = appCtx,
                    apkUrl = apkUrl,
                    versionTag = cleanVer,
                    expectedTotalBytes = release.apkSizeBytes,
                    expectedSha256 = release.expectedSha256
                )
                downloadResult.onSuccess { apkFile ->
                    pendingApkFile = apkFile
                    withContext(Dispatchers.Main) {
                        installApk(resolveLaunchContext(appCtx), apkFile, cleanVer)
                    }
                }.onFailure { err ->
                    if (err !is CancellationException) {
                        _downloadState.value = SakeAuraDownloadState.Failed(
                            err.message ?: "Failed to download SakeAura APK."
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.e(TAG, "SakeAura download failed", t)
                _downloadState.value = SakeAuraDownloadState.Failed(
                    "Unable to download SakeAura right now. Check connection and retry."
                )
            }
        }
    }

    suspend fun fetchLatestRelease(context: Context? = null): Result<SakeAuraReleaseInfo> = withContext(Dispatchers.IO) {
        try {
            if (context != null && !isNetworkAvailable(context)) {
                return@withContext Result.failure(
                    Exception("You are offline. Connect to the internet to download SakeAura.")
                )
            }

            val candidates = mutableListOf<JSONObject>()
            val allResult = runCatching { fetchJson(GITHUB_ALL_RELEASES_URL) }.getOrNull()
            if (allResult != null && allResult.first == 200 && !allResult.second.isNullOrBlank()) {
                val arr = JSONArray(allResult.second)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (!obj.optBoolean("draft", false)) candidates.add(obj)
                }
            }

            if (candidates.isEmpty()) {
                val latestResult = runCatching { fetchJson(GITHUB_LATEST_RELEASE_URL) }.getOrNull()
                if (latestResult != null && latestResult.first == 200 && !latestResult.second.isNullOrBlank()) {
                    val obj = JSONObject(latestResult.second)
                    if (!obj.optBoolean("draft", false)) candidates.add(obj)
                } else {
                    val webFallback = fetchLatestViaWebRedirect()
                    if (webFallback != null) return@withContext Result.success(webFallback)
                    return@withContext Result.failure(
                        Exception("No published release found yet on $GITHUB_OWNER/$GITHUB_REPO.")
                    )
                }
            }

            val withApk = candidates.filter { hasApkAsset(it) }
            val pool = withApk.ifEmpty { candidates }
            val best = pool.maxWithOrNull { a, b ->
                compareVersions(
                    cleanVersionTag(a.optString("tag_name", "")),
                    cleanVersionTag(b.optString("tag_name", ""))
                )
            } ?: return@withContext Result.failure(Exception("No release available yet."))

            var parsed = parseReleaseJson(best)
            if (parsed.apkDownloadUrl.isNullOrBlank()) {
                val expanded = fetchExpandedAssetsApkUrl(parsed.versionTag)
                if (!expanded.isNullOrBlank()) {
                    parsed = parsed.copy(apkDownloadUrl = expanded)
                }
            }
            Result.success(parsed)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "fetchLatestRelease error: ${t.message}")
            Result.failure(Exception("Unable to reach $GITHUB_OWNER/$GITHUB_REPO releases."))
        }
    }

    internal fun parseReleaseJson(json: JSONObject): SakeAuraReleaseInfo {
        val tagName = json.optString("tag_name", "1.00")
        val htmlUrl = json.optString("html_url", GITHUB_RELEASES_WEB_URL)
        val body = json.optString("body", "")
        val supportedAbis = Build.SUPPORTED_ABIS.map { it.lowercase(Locale.US) }

        var chosenUrl: String? = null
        var chosenSize = 0L
        var chosenDigest: String? = null
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            var bestScore = Int.MIN_VALUE
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "")
                val contentType = asset.optString("content_type", "")
                val isApk = name.endsWith(".apk", ignoreCase = true) ||
                    downloadUrl.substringBefore('?').endsWith(".apk", ignoreCase = true) ||
                    contentType.equals("application/vnd.android.package-archive", ignoreCase = true)
                if (!isApk || downloadUrl.isBlank()) continue

                val lowerName = name.lowercase(Locale.US)
                var score = 10
                if (supportedAbis.isNotEmpty() && lowerName.contains(supportedAbis.first())) score += 35
                else if (supportedAbis.any { abi -> lowerName.contains(abi) }) score += 25
                else if (lowerName.contains("universal")) score += 20
                else if (lowerName.contains("arm64") || lowerName.contains("armeabi")) score -= 5
                if (lowerName.contains("release")) score += 15
                if (lowerName.contains("debug")) score -= 10

                if (score > bestScore) {
                    bestScore = score
                    chosenUrl = downloadUrl
                    chosenSize = asset.optLong("size", 0L)
                    chosenDigest = extractSha256(asset.optString("digest", ""))
                }
            }
        }
        if (chosenUrl.isNullOrBlank()) {
            chosenUrl = Regex("https://[^\\s)\"'<>]+\\.apk(?:\\?[^\\s)\"'<>]*)?", RegexOption.IGNORE_CASE)
                .find(body)
                ?.value
        }

        return SakeAuraReleaseInfo(
            versionTag = tagName,
            releaseUrl = htmlUrl,
            apkDownloadUrl = chosenUrl,
            apkSizeBytes = chosenSize,
            expectedSha256 = chosenDigest ?: extractSha256(body)
        )
    }

    private suspend fun downloadApkResumable(
        context: Context,
        apkUrl: String,
        versionTag: String,
        expectedTotalBytes: Long,
        expectedSha256: String?
    ): Result<File> = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "sakeaura_downloads").apply { if (!exists()) mkdirs() }
        val partFile = File(dir, "SakeAura-v$versionTag.apk.part")
        val finalApk = File(dir, "SakeAura-v$versionTag.apk")
        dir.listFiles()?.forEach { f ->
            if (f != partFile && f != finalApk) f.delete()
        }

        if (finalApk.exists()) {
            _downloadState.value = SakeAuraDownloadState.Verifying
            if (verifyDownloadedApk(context, finalApk, expectedTotalBytes, expectedSha256)) {
                return@withContext Result.success(finalApk)
            }
            finalApk.delete()
        }

        if (expectedTotalBytes > 0L && partFile.exists() && partFile.length() > expectedTotalBytes) {
            partFile.delete()
        }

        var existingBytes = if (partFile.exists()) partFile.length() else 0L
        val reqBuilder = Request.Builder()
            .url(apkUrl)
            .header("User-Agent", "Sheildlenz-Android-App")
            .header("Accept-Encoding", "identity")
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        client.newCall(reqBuilder.build()).execute().use { response ->
            if (!response.isSuccessful && response.code != 206) {
                return@withContext Result.failure(Exception("Download failed (HTTP ${response.code}). Tap to retry."))
            }
            val contentType = response.header("Content-Type").orEmpty()
            if (contentType.contains("text/html", ignoreCase = true)) {
                partFile.delete()
                return@withContext Result.failure(Exception("Network returned HTML instead of APK. Check Wi-Fi/DNS."))
            }

            val appendMode = response.code == 206 && existingBytes > 0L
            if (!appendMode && partFile.exists()) {
                partFile.delete()
                existingBytes = 0L
            }
            val body = response.body ?: return@withContext Result.failure(Exception("Empty response body."))
            val totalBytes = resolveTotalBytes(
                response.header("Content-Range"),
                body.contentLength(),
                existingBytes,
                expectedTotalBytes
            )

            _downloadState.value = SakeAuraDownloadState.Downloading(
                progress = if (totalBytes > 0L) (existingBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null,
                bytesDownloaded = existingBytes,
                totalBytes = totalBytes,
                versionLabel = versionTag
            )

            var downloaded = existingBytes
            var lastEmit = 0L
            body.byteStream().use { input ->
                FileOutputStream(partFile, appendMode).use { output ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 160L) {
                            lastEmit = now
                            val pct = if (totalBytes > 0L) (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
                            _downloadState.value = SakeAuraDownloadState.Downloading(pct, downloaded, totalBytes, versionTag)
                        }
                    }
                    output.flush()
                }
            }
        }

        _downloadState.value = SakeAuraDownloadState.Verifying
        if (!partFile.renameTo(finalApk)) {
            partFile.copyTo(finalApk, overwrite = true)
            partFile.delete()
        }
        if (!verifyDownloadedApk(context, finalApk, expectedTotalBytes, expectedSha256)) {
            finalApk.delete()
            return@withContext Result.failure(Exception("SakeAura APK verification failed. Tap to re-download."))
        }
        Result.success(finalApk)
    }

    private fun verifyDownloadedApk(
        context: Context,
        apkFile: File,
        expectedBytes: Long,
        expectedSha256: String?
    ): Boolean {
        if (!apkFile.exists() || apkFile.length() < 10_000L) return false
        if (expectedBytes > 0L && apkFile.length() != expectedBytes) return false
        if (!expectedSha256.isNullOrBlank()) {
            val digest = computeSha256Hex(apkFile)
            if (!digest.equals(expectedSha256.trim(), ignoreCase = true)) return false
        }
        val archiveInfo = runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
        }.getOrNull() ?: return false
        if (archiveInfo.packageName != SAKEAURA_PACKAGE_NAME) {
            Log.w(TAG, "Unexpected APK package name: ${archiveInfo.packageName}")
            return false
        }
        return true
    }

    fun installApk(context: Context, apkFile: File, versionLabel: String = ""): Boolean {
        rememberUiActivity(context)
        val appCtx = context.applicationContext
        val launchCtx = resolveLaunchContext(context)
        pendingApkFile = apkFile

        return try {
            runCatching {
                AegisContainer.getInstance(appCtx).preferences.grantTemporarySettingsAuthorization()
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !appCtx.packageManager.canRequestPackageInstalls()) {
                _downloadState.value = SakeAuraDownloadState.ReadyToInstall(
                    apkFile = apkFile,
                    versionLabel = versionLabel,
                    needsInstallPermission = true
                )
                val permIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${appCtx.packageName}")
                    if (launchCtx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                launchCtx.startActivity(permIntent)
                return false
            }

            _downloadState.value = SakeAuraDownloadState.Installing
            val apkUri = FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", apkFile)
            val pm = appCtx.packageManager

            @Suppress("DEPRECATION")
            val installPkgIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                data = apkUri
                clipData = ClipData.newRawUri("SakeAura Browser", apkUri)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                putExtra(Intent.EXTRA_INSTALLER_PACKAGE_NAME, appCtx.packageName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (launchCtx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }.also { intent ->
                UpdateChecker.resolveNonBrowserInstallerPackage(pm, intent)?.let { intent.setPackage(it) }
            }

            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri("SakeAura Browser", apkUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (launchCtx !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }.also { intent ->
                UpdateChecker.resolveNonBrowserInstallerPackage(pm, intent)?.let { intent.setPackage(it) }
            }

            val primary = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) installPkgIntent else viewIntent
            val secondary = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) viewIntent else installPkgIntent

            try {
                launchCtx.startActivity(primary)
            } catch (_: Throwable) {
                launchCtx.startActivity(secondary)
            }
            _downloadState.value = SakeAuraDownloadState.ReadyToInstall(apkFile, versionLabel, needsInstallPermission = false)
            true
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to start SakeAura installer", t)
            _downloadState.value = SakeAuraDownloadState.Failed("Unable to launch Android installer. Tap to retry.")
            false
        }
    }

    private fun fetchJson(url: String): Pair<Int, String?> {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Sheildlenz-Android-App")
            .header("Cache-Control", "no-cache")
            .build()
        client.newCall(req).execute().use { resp ->
            return resp.code to resp.body?.string()
        }
    }

    private fun fetchLatestViaWebRedirect(): SakeAuraReleaseInfo? {
        return try {
            val req = Request.Builder()
                .url("https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest")
                .header("User-Agent", "Sheildlenz-Android-App")
                .header("Cache-Control", "no-cache")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val finalUrl = resp.request.url.toString()
                val tag = finalUrl.substringAfter("/releases/tag/", "").substringBefore('?').substringBefore('#').trim()
                if (tag.isBlank()) return null
                val apkUrl = fetchExpandedAssetsApkUrl(tag)
                SakeAuraReleaseInfo(
                    versionTag = tag,
                    releaseUrl = finalUrl,
                    apkDownloadUrl = apkUrl
                )
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun fetchExpandedAssetsApkUrl(tag: String): String? {
        return try {
            val req = Request.Builder()
                .url("https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/expanded_assets/${tag.trim()}")
                .header("User-Agent", "Sheildlenz-Android-App")
                .header("Cache-Control", "no-cache")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val html = resp.body?.string().orEmpty()
                val match = Regex(
                    "href=[\"'](/[^\"']*releases/download/[^\"']*\\.apk(?:\\?[^\"']*)?)[\"']",
                    RegexOption.IGNORE_CASE
                ).find(html)
                match?.groupValues?.getOrNull(1)?.let { "https://github.com$it" }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun hasApkAsset(json: JSONObject): Boolean {
        val assets = json.optJSONArray("assets") ?: return false
        for (i in 0 until assets.length()) {
            val obj = assets.optJSONObject(i) ?: continue
            val name = obj.optString("name", "")
            val url = obj.optString("browser_download_url", "")
            if ((name.endsWith(".apk", true) || url.endsWith(".apk", true)) && url.isNotBlank()) {
                return true
            }
        }
        return false
    }

    internal fun cleanVersionTag(raw: String): String {
        val trimmed = raw.trim()
        return Regex("(\\d+(?:\\.\\d+)*)").find(trimmed)?.value
            ?: trimmed.removePrefix("v").removePrefix("V").trim()
    }

    internal fun extractSha256(text: String?): String? {
        if (text.isNullOrBlank()) return null
        Regex("APK_SHA256\\s*[:=]\\s*([a-fA-F0-9]{64})").find(text)?.let {
            return it.groupValues[1].lowercase(Locale.US)
        }
        Regex("sha256:([a-fA-F0-9]{64})").find(text)?.let {
            return it.groupValues[1].lowercase(Locale.US)
        }
        return null
    }

    private fun computeSha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(32 * 1024)
        FileInputStream(file).use { input ->
            var read: Int
            while (input.read(buf).also { read = it } != -1) {
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun resolveTotalBytes(
        contentRange: String?,
        contentLength: Long,
        offset: Long,
        fallbackExpected: Long
    ): Long {
        if (!contentRange.isNullOrBlank()) {
            contentRange.substringAfterLast('/', "").trim().toLongOrNull()?.takeIf { it > 0L }?.let { return it }
        }
        if (contentLength > 0L) return offset + contentLength
        return fallbackExpected.coerceAtLeast(0L)
    }

    private fun compareVersions(a: String, b: String): Int {
        val pA = a.split(".")
        val pB = b.split(".")
        val max = maxOf(pA.size, pB.size)
        for (i in 0 until max) {
            val vA = pA.getOrNull(i)?.toIntOrNull() ?: 0
            val vB = pB.getOrNull(i)?.toIntOrNull() ?: 0
            if (vA != vB) return vA.compareTo(vB)
        }
        return 0
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val active = cm.activeNetwork
            val caps = active?.let { cm.getNetworkCapabilities(it) }
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        } catch (_: Throwable) {
            false
        }
    }

    fun formatBytesMb(bytes: Long): String {
        if (bytes <= 0L) return "0.0 MB"
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
