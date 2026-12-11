package com.example.data.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateCheckResult()
    data object RepoNotConfigured : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

data class DownloadProgress(
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val progress: Float,
    val speedBytesPerSec: Long
)

class InAppUpdateManager(private val context: Context) {

    private val updatesDir: File
        get() = File(context.cacheDir, UPDATES_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    suspend fun checkLatestRelease(
        repoSlug: String,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanedRepo = normalizeRepoSlug(repoSlug)
        if (cleanedRepo.isEmpty()) {
            return@withContext UpdateCheckResult.RepoNotConfigured
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://api.github.com/repos/$cleanedRepo/releases/latest")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "KasFlo-Android/$currentVersionName")
            }

            val code = conn.responseCode
            if (code == 404) {
                return@withContext UpdateCheckResult.Error(
                    "Rilis belum ditemukan di repository '$cleanedRepo'. Pastikan repository publik dan sudah memiliki GitHub Release."
                )
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    "Gagal menghubungi GitHub (HTTP $code). Periksa koneksi internet Anda."
                )
            }

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            if (tagName.isEmpty()) {
                return@withContext UpdateCheckResult.Error("Metadata rilis GitHub tidak memiliki tag versi.")
            }

            val latestCleanVersion = tagName.removePrefix("v").removePrefix("V")
            val releaseTitle = json.optString("name", "").ifBlank { "KasFlo $tagName" }
            val releaseNotes = json.optString("body", "").ifBlank { "Pembaruan performa dan perbaikan terbaru untuk KasFlo." }
            val htmlUrl = json.optString("html_url", "")

            val assets = json.optJSONArray("assets")
            var apkName = ""
            var apkUrl = ""
            var apkSize = 0L

            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkName = name
                        apkUrl = asset.optString("browser_download_url", "")
                        apkSize = asset.optLong("size", 0L)
                        // Prefer release APK over debug APK if both exist
                        if (!name.contains("debug", ignoreCase = true)) break
                    }
                }
            }

            if (compareVersions(latestCleanVersion, currentVersionName) > 0) {
                if (apkUrl.isBlank()) {
                    return@withContext UpdateCheckResult.Error(
                        "Versi $tagName tersedia, namun belum ada file .apk terlampir di GitHub Release."
                    )
                }
                UpdateCheckResult.UpdateAvailable(
                    ReleaseInfo(
                        tagName = tagName,
                        versionName = latestCleanVersion,
                        releaseTitle = releaseTitle,
                        releaseNotes = releaseNotes,
                        apkName = apkName,
                        apkDownloadUrl = apkUrl,
                        apkSizeBytes = apkSize,
                        htmlUrl = htmlUrl
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = currentVersionName,
                    latestVersion = latestCleanVersion
                )
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(
                "Tidak dapat memeriksa pembaruan: ${e.localizedMessage ?: "periksa koneksi internet"}"
            )
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadApk(
        release: ReleaseInfo,
        onProgress: (DownloadProgress) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        // Clear stale files before downloading new APK
        cleanupUpdateFilesStatic(context)

        val partFile = File(updatesDir, "KasFlo-${release.versionName}.apk.part")
        val finalFile = File(updatesDir, "KasFlo-${release.versionName}.apk")
        var conn: HttpURLConnection? = null

        try {
            val url = URL(release.apkDownloadUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "KasFlo-Android-Updater")
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(
                    IllegalStateException("Server unduhan mengembalikan kode HTTP $code.")
                )
            }

            val totalBytes = max(conn.contentLengthLong, release.apkSizeBytes)
            var downloaded = 0L
            var lastEmitTime = System.currentTimeMillis()
            var bytesSinceLastEmit = 0L
            var currentSpeed = 0L

            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        bytesSinceLastEmit += read

                        val now = System.currentTimeMillis()
                        val elapsedMs = now - lastEmitTime
                        if (elapsedMs >= 120L || (totalBytes > 0L && downloaded >= totalBytes)) {
                            currentSpeed = if (elapsedMs > 0L) {
                                (bytesSinceLastEmit * 1000L) / elapsedMs
                            } else {
                                currentSpeed
                            }
                            val pct = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            onProgress(
                                DownloadProgress(
                                    bytesDownloaded = downloaded,
                                    totalBytes = totalBytes,
                                    progress = pct,
                                    speedBytesPerSec = currentSpeed
                                )
                            )
                            lastEmitTime = now
                            bytesSinceLastEmit = 0L
                        }
                    }
                    output.flush()
                }
            }

            if (!isValidApkArchive(partFile)) {
                partFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("File unduhan bukan paket APK yang valid.")
                )
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            onProgress(
                DownloadProgress(
                    bytesDownloaded = finalFile.length(),
                    totalBytes = finalFile.length(),
                    progress = 1f,
                    speedBytesPerSec = currentSpeed
                )
            )
            Result.success(finalFile)
        } catch (e: Exception) {
            partFile.delete()
            finalFile.delete()
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Streams the downloaded APK into Android's PackageInstaller.Session with real-time progress,
     * commits with an explicit PendingIntent to UpdateInstallResultReceiver, and marks cleanup flag
     * so leftover APK bytes are deleted immediately after install OR on next app relaunch.
     */
    suspend fun installApkInApp(
        apkFile: File,
        onPrepareProgress: (Float) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!apkFile.exists()) {
            return@withContext Result.failure(IllegalStateException("File APK pembaruan tidak ditemukan."))
        }

        // Persist cleanup marker before install begins so process restart on self-update always cleans up
        markPendingCleanup(context, apkFile.name)

        var session: PackageInstaller.Session? = null
        try {
            val packageInstaller = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setSize(apkFile.length())
                setAppPackageName(context.packageName)
            }
            val sessionId = packageInstaller.createSession(params)
            session = packageInstaller.openSession(sessionId)

            val totalSize = max(1L, apkFile.length())
            var copied = 0L
            session.openWrite("kasflo_update_base.apk", 0L, apkFile.length()).use { out ->
                FileInputStream(apkFile).use { input ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                        copied += read
                        onPrepareProgress((copied.toFloat() / totalSize.toFloat()).coerceIn(0f, 0.96f))
                    }
                    session.fsync(out)
                }
            }

            val callbackIntent = Intent(context, UpdateInstallResultReceiver::class.java)
            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                callbackIntent,
                pendingFlags
            )

            onPrepareProgress(1f)
            session.commit(pendingIntent.intentSender)
            session.close()
            Result.success(Unit)
        } catch (e: Exception) {
            try {
                session?.abandon()
            } catch (_: Exception) {
            }
            // Fallback to FileProvider ACTION_VIEW installer if PackageInstaller session fails on restricted OEMs
            try {
                val apkUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )
                val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                UpdateInstallEventBus.emit(InstallSessionEvent.PendingUserConfirmation(fallbackIntent))
                Result.success(Unit)
            } catch (fallbackErr: Exception) {
                cleanupUpdateFilesStatic(context)
                clearPendingCleanupMarker(context)
                Result.failure(fallbackErr)
            }
        }
    }

    fun cleanupUpdateFiles(): Long = cleanupUpdateFilesStatic(context)

    /**
     * Runs on app launch: if the app was just updated (or had leftover installer APK files),
     * deletes all downloaded APK files in cacheDir/updates/ and returns a friendly message if cleaned.
     */
    fun cleanupAfterStartupIfNeeded(): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hadPendingUpdate = prefs.getBoolean(KEY_PENDING_CLEANUP, false)
        val freedBytes = cleanupUpdateFilesStatic(context)
        if (hadPendingUpdate) {
            prefs.edit().remove(KEY_PENDING_CLEANUP).remove(KEY_PENDING_FILE).apply()
            return if (freedBytes > 0L) {
                "Pembaruan selesai — file installer (${formatBytes(freedBytes)}) telah dihapus otomatis."
            } else {
                "KasFlo berhasil diperbarui dan file sementara sudah bersih."
            }
        }
        return null
    }

    private fun isValidApkArchive(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return try {
            FileInputStream(file).use { input ->
                val header = ByteArray(4)
                val read = input.read(header)
                read == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val DEFAULT_GITHUB_REPO = "pradiptasatwika/Kas"
        const val DEFAULT_GITHUB_REPO_URL = "https://github.com/pradiptasatwika/Kas"

        private const val UPDATES_DIR_NAME = "updates"
        private const val PREFS_NAME = "kasflo_update_state"
        private const val KEY_PENDING_CLEANUP = "pending_post_install_cleanup"
        private const val KEY_PENDING_FILE = "pending_apk_name"

        fun normalizeRepoSlug(raw: String): String {
            val trimmed = raw.trim()
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removePrefix("github.com/")
                .trim('/')
                .removeSuffix(".git")
            val parts = trimmed.split("/")
            return if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                "${parts[0]}/${parts[1]}"
            } else {
                ""
            }
        }

        fun compareVersions(latestVersion: String, currentVersion: String): Int {
            val latestParts = parseVersionParts(latestVersion)
            val currentParts = parseVersionParts(currentVersion)
            val maxLen = max(latestParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val l = latestParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (l != c) return l.compareTo(c)
            }
            return 0
        }

        private fun parseVersionParts(raw: String): List<Int> {
            val core = raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
            return core.split('.').map { segment ->
                segment.filter { it.isDigit() }.toIntOrNull() ?: 0
            }
        }

        fun cleanupUpdateFilesStatic(context: Context): Long {
            var freedBytes = 0L
            try {
                val dir = File(context.cacheDir, UPDATES_DIR_NAME)
                if (dir.exists()) {
                    dir.listFiles()?.forEach { file ->
                        val size = file.length()
                        if (file.delete()) {
                            freedBytes += size
                        }
                    }
                }
            } catch (_: Exception) {
                // Ignore cleanup failure
            }
            return freedBytes
        }

        fun markPendingCleanup(context: Context, fileName: String) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_PENDING_CLEANUP, true)
                .putString(KEY_PENDING_FILE, fileName)
                .apply()
        }

        fun clearPendingCleanupMarker(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_PENDING_CLEANUP)
                .remove(KEY_PENDING_FILE)
                .apply()
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val kb = 1024.0
            val mb = kb * 1024.0
            val idLocale = java.util.Locale.forLanguageTag("id-ID")
            return when {
                bytes >= mb -> String.format(idLocale, "%.1f MB", bytes / mb)
                bytes >= kb -> String.format(idLocale, "%.0f KB", bytes / kb)
                else -> "$bytes B"
            }
        }
    }
}
