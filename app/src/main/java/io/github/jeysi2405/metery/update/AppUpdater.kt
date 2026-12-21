package io.github.jeysi2405.metery.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

const val GITHUB_RELEASES_API = "https://api.github.com/repos/Jeysi2405/metery/releases/latest"

sealed class UpdateStatus {
    data object Idle : UpdateStatus()
    data object Checking : UpdateStatus()
    data class UpToDate(val currentVersion: String) : UpdateStatus()
    data class Available(
        val currentVersion: String,
        val latestVersion: String,
        val notes: String,
        val apkUrl: String,
        val apkName: String,
        val apkSizeBytes: Long
    ) : UpdateStatus()
    data class Downloading(val progress: Int, val downloaded: Long, val total: Long) : UpdateStatus()
    data class Installing(val modeLabel: String) : UpdateStatus()
    data object NeedsPermission : UpdateStatus()
    data class Error(val message: String) : UpdateStatus()
}

object AppUpdater {
    private fun normalize(v: String): String = v.trim().removePrefix("v").removePrefix("V").removePrefix("ota-v")

    private fun compareSemver(a: String, b: String): Int {
        val pa = normalize(a).substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val pb = normalize(b).substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(pa.size, pb.size, 3)) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va - vb
        }
        return 0
    }

    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else true

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    suspend fun checkLatestRelease(currentVersion: String): UpdateStatus = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(GITHUB_RELEASES_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            val code = conn.responseCode
            if (code == 404) return@withContext UpdateStatus.UpToDate(normalize(currentVersion))
            if (code == 403) return@withContext UpdateStatus.Error("GitHub rate limit reached. Try again shortly.")
            if (code !in 200..299) return@withContext UpdateStatus.Error("Update check failed (HTTP $code).")

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val latest = normalize(json.optString("tag_name", ""))
            val current = normalize(currentVersion)

            if (latest.isBlank() || compareSemver(latest, current) <= 0) {
                return@withContext UpdateStatus.UpToDate(current)
            }

            val assets = json.optJSONArray("assets")
            var apkUrl: String? = null
            var apkName = "metery-v$latest.apk"
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.getString("browser_download_url")
                        apkName = name
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            if (apkUrl == null) {
                return@withContext UpdateStatus.Error("Release v$latest has no APK attached yet.")
            }

            UpdateStatus.Available(
                currentVersion = current,
                latestVersion = latest,
                notes = json.optString("body", "").trim(),
                apkUrl = apkUrl,
                apkName = apkName,
                apkSizeBytes = apkSize
            )
        } catch (_: Exception) {
            UpdateStatus.Error("Offline or unable to reach GitHub.")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        apkUrl: String,
        fileName: String,
        onProgress: (progress: Int, downloaded: Long, total: Long) -> Unit,
        onInstalling: (modeLabel: String) -> Unit = {}
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val updatesDir = File(context.cacheDir, "updates").apply {
                if (!exists()) mkdirs() else listFiles()?.forEach { it.delete() }
            }
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val apkFile = File(updatesDir, safeName)

            conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("Accept", "application/octet-stream")
            }
            conn.connect()
            var code = conn.responseCode
            if (code == 301 || code == 302 || code == 307 || code == 308) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                conn = (URL(next).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                }
                conn.connect()
                code = conn.responseCode
            }
            if (code !in 200..299) {
                return@withContext Result.failure(Exception("Download failed (HTTP $code)."))
            }

            val total = conn.contentLengthLong
            var downloaded = 0L
            var lastPct = -1
            BufferedInputStream(conn.inputStream).use { input ->
                FileOutputStream(apkFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val pct = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                            if (pct != lastPct) {
                                lastPct = pct
                                withContext(Dispatchers.Main) { onProgress(pct, downloaded, total) }
                            }
                        }
                    }
                    output.flush()
                }
            }

            val mode = SilentInstaller.detectMode(context)
            when (mode) {
                InstallMode.DEVICE_OWNER -> {
                    withContext(Dispatchers.Main) { onInstalling(mode.label) }
                    val res = SilentInstaller.installViaDeviceOwner(context, apkFile)
                    if (res.isSuccess) return@withContext res
                }
                InstallMode.SHIZUKU -> {
                    withContext(Dispatchers.Main) { onInstalling(mode.label) }
                    val res = SilentInstaller.installViaShizuku(context, apkFile)
                    if (res.isSuccess) return@withContext res
                }
                else -> Unit
            }

            // Fallback: standard Android PackageInstaller prompt
            if (!canInstallPackages(context)) {
                return@withContext Result.failure(Exception("Allow unknown apps permission or enable Shizuku/Device Owner."))
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(intent)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${"%.1f".format(bytes / 1024.0)} KB"
        else -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
    }
}
