package io.github.jeysi2405.metery.update

import android.app.PendingIntent
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.File
import java.io.FileInputStream

enum class InstallMode(val label: String) {
    DEVICE_OWNER("Silent · Device Owner"),
    SHIZUKU("Silent · Shizuku"),
    SHIZUKU_NEEDS_PERMISSION("Shizuku detected"),
    STANDARD("Standard Prompt")
}

object SilentInstaller {
    private const val SHIZUKU_REQ_CODE = 4201

    fun detectMode(context: Context): InstallMode {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        if (dpm?.isDeviceOwnerApp(context.packageName) == true) {
            return InstallMode.DEVICE_OWNER
        }
        return try {
            if (Shizuku.pingBinder()) {
                if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                    InstallMode.SHIZUKU
                } else {
                    InstallMode.SHIZUKU_NEEDS_PERMISSION
                }
            } else {
                InstallMode.STANDARD
            }
        } catch (_: Throwable) {
            InstallMode.STANDARD
        }
    }

    fun requestShizukuPermission() {
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(SHIZUKU_REQ_CODE)
            }
        } catch (_: Throwable) {
            // Shizuku not available
        }
    }

    /**
     * Installs [apkFile] silently using Device Owner privileges.
     * Android commits the update with zero user prompt and [SilentInstallReceiver]
     * handles completion / relaunch.
     */
    suspend fun installViaDeviceOwner(context: Context, apkFile: File): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val installer = context.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    setAppPackageName(context.packageName)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                    }
                }
                val sessionId = installer.createSession(params)
                val session = installer.openSession(sessionId)
                try {
                    session.openWrite("metery_update.apk", 0, apkFile.length()).use { out ->
                        FileInputStream(apkFile).use { input ->
                            input.copyTo(out, bufferSize = 64 * 1024)
                        }
                        session.fsync(out)
                    }

                    val intent = Intent(context, SilentInstallReceiver::class.java).apply {
                        action = SilentInstallReceiver.ACTION_INSTALL_RESULT
                    }
                    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                    } else {
                        PendingIntent.FLAG_UPDATE_CURRENT
                    }
                    val pendingIntent = PendingIntent.getBroadcast(context, sessionId, intent, flags)
                    session.commit(pendingIntent.intentSender)
                } finally {
                    session.close()
                }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(Exception("Silent install failed: ${e.message ?: "unknown error"}"))
            }
        }

    /**
     * Installs [apkFile] silently through Shizuku by streaming the APK straight into
     * `pm install -r -S <size>` stdin (no extra storage permissions needed) and then
     * relaunching Metery.
     */
    suspend fun installViaShizuku(context: Context, apkFile: File): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                    return@withContext Result.failure(Exception("Shizuku is not ready or permission was denied."))
                }
                val size = apkFile.length()
                val cmd = arrayOf(
                    "sh",
                    "-c",
                    "pm install -r -S $size && (sleep 1; am start -n ${context.packageName}/.MainActivity >/dev/null 2>&1) &"
                )
                val newProcess = Shizuku::class.java.getDeclaredMethod(
                    "newProcess",
                    Array<String>::class.java,
                    Array<String>::class.java,
                    String::class.java
                ).apply { isAccessible = true }

                val process = newProcess.invoke(null, cmd, null, null) as Process
                FileInputStream(apkFile).use { input ->
                    process.outputStream.use { out ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                        out.flush()
                    }
                }
                val errorText = process.errorStream.bufferedReader().use { it.readText().trim() }
                val outputText = process.inputStream.bufferedReader().use { it.readText().trim() }
                val exitCode = process.waitFor()
                if (exitCode == 0) {
                    Result.success(Unit)
                } else {
                    val detail = errorText.ifBlank { outputText }.ifBlank { "exit code $exitCode" }
                    Result.failure(Exception("Shizuku install failed: $detail"))
                }
            } catch (e: Exception) {
                Result.failure(Exception("Shizuku install failed: ${e.message ?: "unknown error"}"))
            }
        }
}

class MeteryDeviceAdminReceiver : DeviceAdminReceiver()

class SilentInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_SUCCESS -> {
                context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    context.startActivity(launch)
                }
            }
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirm != null) {
                    confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(confirm)
                }
            }
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "Update install failed."
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        const val ACTION_INSTALL_RESULT = "io.github.jeysi2405.metery.INSTALL_RESULT"
    }
}
