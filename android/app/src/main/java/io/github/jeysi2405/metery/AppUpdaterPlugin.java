package io.github.jeysi2405.metery;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import androidx.core.content.FileProvider;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@CapacitorPlugin(name = "AppUpdater")
public class AppUpdaterPlugin extends Plugin {
    public static final String PREFS_NAME = "metery_ota";
    public static final String KEY_OTA_PATH = "ota_path";
    public static final String KEY_OTA_VERSION = "ota_version";
    public static final String KEY_BASE_VERSION_CODE = "base_version_code";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private volatile boolean cancelled = false;

    @PluginMethod
    public void getOtaVersion(PluginCall call) {
        SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSObject ret = new JSObject();
        ret.put("version", prefs.getString(KEY_OTA_VERSION, null));
        ret.put("path", prefs.getString(KEY_OTA_PATH, null));
        call.resolve(ret);
    }

    @PluginMethod
    public void resetOta(PluginCall call) {
        SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
        deleteRecursive(new File(getContext().getFilesDir(), "ota"));
        getActivity().runOnUiThread(() -> {
            getBridge().setServerBasePath("public");
            call.resolve();
        });
    }

    @PluginMethod
    public void canInstallPackages(PluginCall call) {
        JSObject ret = new JSObject();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ret.put("allowed", getContext().getPackageManager().canRequestPackageInstalls());
        } else {
            ret.put("allowed", true);
        }
        call.resolve(ret);
    }

    @PluginMethod
    public void openInstallPermissionSettings(PluginCall call) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent intent = new Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + getContext().getPackageName())
            );
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
        }
        call.resolve();
    }

    @PluginMethod
    public void cancelDownload(PluginCall call) {
        cancelled = true;
        call.resolve();
    }

    private HttpURLConnection openWithRedirects(String urlStr) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setInstanceFollowRedirects(true);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(30000);
        conn.setRequestProperty("Accept", "application/octet-stream");
        conn.connect();

        int code = conn.getResponseCode();
        if (code == HttpURLConnection.HTTP_MOVED_TEMP ||
            code == HttpURLConnection.HTTP_MOVED_PERM ||
            code == 307 || code == 308) {
            String nextUrl = conn.getHeaderField("Location");
            conn.disconnect();
            conn = (HttpURLConnection) new URL(nextUrl).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.connect();
        }
        return conn;
    }

    private void deleteRecursive(File file) {
        if (file == null || !file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        file.delete();
    }

    private long getAppVersionCode() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return getContext().getPackageManager()
                    .getPackageInfo(getContext().getPackageName(), 0)
                    .getLongVersionCode();
            } else {
                return getContext().getPackageManager()
                    .getPackageInfo(getContext().getPackageName(), 0)
                    .versionCode;
            }
        } catch (Exception e) {
            return 0;
        }
    }

    @PluginMethod
    public void downloadAndApplyOta(PluginCall call) {
        String urlStr = call.getString("url");
        String version = call.getString("version", "latest");
        if (urlStr == null || urlStr.isEmpty()) {
            call.reject("Missing OTA bundle URL.");
            return;
        }
        String safeVersion = version.replaceAll("[^a-zA-Z0-9._-]", "_");
        cancelled = false;

        executor.execute(() -> {
            HttpURLConnection conn = null;
            File zipFile = new File(getContext().getCacheDir(), "metery-ota-" + safeVersion + ".zip");
            File targetDir = new File(getContext().getFilesDir(), "ota/v" + safeVersion);
            try {
                conn = openWithRedirects(urlStr);
                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    call.reject("OTA download failed (HTTP " + code + ").");
                    return;
                }

                long totalBytes = conn.getContentLengthLong();
                long downloaded = 0;
                int lastPct = -1;

                try (InputStream in = new BufferedInputStream(conn.getInputStream());
                     FileOutputStream out = new FileOutputStream(zipFile)) {
                    byte[] buffer = new byte[16384];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        if (cancelled) {
                            zipFile.delete();
                            call.reject("Download cancelled.");
                            return;
                        }
                        out.write(buffer, 0, read);
                        downloaded += read;
                        if (totalBytes > 0) {
                            int pct = (int) Math.min(95, (downloaded * 95) / totalBytes);
                            if (pct != lastPct) {
                                lastPct = pct;
                                JSObject prog = new JSObject();
                                prog.put("progress", pct);
                                prog.put("downloadedBytes", downloaded);
                                prog.put("totalBytes", totalBytes);
                                notifyListeners("downloadProgress", prog);
                            }
                        }
                    }
                    out.flush();
                }

                // Clean target directory and unzip safely (zip-slip guarded)
                deleteRecursive(targetDir);
                targetDir.mkdirs();
                String canonicalTarget = targetDir.getCanonicalPath() + File.separator;

                try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(new FileInputStream(zipFile)))) {
                    ZipEntry entry;
                    byte[] buffer = new byte[16384];
                    while ((entry = zis.getNextEntry()) != null) {
                        File outFile = new File(targetDir, entry.getName());
                        if (!outFile.getCanonicalPath().startsWith(canonicalTarget) &&
                            !outFile.getCanonicalPath().equals(targetDir.getCanonicalPath())) {
                            throw new SecurityException("Invalid zip entry path.");
                        }
                        if (entry.isDirectory()) {
                            outFile.mkdirs();
                        } else {
                            File parent = outFile.getParentFile();
                            if (parent != null && !parent.exists()) parent.mkdirs();
                            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                                int len;
                                while ((len = zis.read(buffer)) > 0) {
                                    fos.write(buffer, 0, len);
                                }
                            }
                        }
                        zis.closeEntry();
                    }
                } finally {
                    zipFile.delete();
                }

                File indexFile = new File(targetDir, "index.html");
                if (!indexFile.exists()) {
                    deleteRecursive(targetDir);
                    call.reject("OTA bundle missing index.html.");
                    return;
                }

                // Clean up older OTA directories
                File otaRoot = new File(getContext().getFilesDir(), "ota");
                File[] dirs = otaRoot.listFiles();
                if (dirs != null) {
                    for (File d : dirs) {
                        if (!d.getAbsolutePath().equals(targetDir.getAbsolutePath())) {
                            deleteRecursive(d);
                        }
                    }
                }

                // Persist active OTA metadata
                SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                prefs.edit()
                    .putString(KEY_OTA_PATH, targetDir.getAbsolutePath())
                    .putString(KEY_OTA_VERSION, version)
                    .putLong(KEY_BASE_VERSION_CODE, getAppVersionCode())
                    .apply();

                JSObject doneProg = new JSObject();
                doneProg.put("progress", 100);
                doneProg.put("downloadedBytes", downloaded);
                doneProg.put("totalBytes", totalBytes > 0 ? totalBytes : downloaded);
                notifyListeners("downloadProgress", doneProg);

                // Immediately switch Capacitor WebView to the new OTA bundle — zero install prompt!
                getActivity().runOnUiThread(() -> {
                    getBridge().setServerBasePath(targetDir.getAbsolutePath());
                    JSObject ret = new JSObject();
                    ret.put("applied", true);
                    ret.put("version", version);
                    call.resolve(ret);
                });
            } catch (Exception e) {
                zipFile.delete();
                call.reject("OTA update failed: " + e.getMessage());
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    @PluginMethod
    public void downloadAndInstall(PluginCall call) {
        String urlStr = call.getString("url");
        String fileName = call.getString("fileName", "metery-update.apk");
        if (urlStr == null || urlStr.isEmpty()) {
            call.reject("Missing APK download URL.");
            return;
        }

        fileName = fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (!fileName.toLowerCase().endsWith(".apk")) {
            fileName += ".apk";
        }
        final String safeFileName = fileName;
        cancelled = false;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !getContext().getPackageManager().canRequestPackageInstalls()) {
            JSObject ret = new JSObject();
            ret.put("needsPermission", true);
            call.resolve(ret);
            return;
        }

        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                File updatesDir = new File(getContext().getCacheDir(), "updates");
                if (!updatesDir.exists()) {
                    updatesDir.mkdirs();
                } else {
                    File[] oldFiles = updatesDir.listFiles();
                    if (oldFiles != null) {
                        for (File old : oldFiles) {
                            old.delete();
                        }
                    }
                }

                File apkFile = new File(updatesDir, safeFileName);
                conn = openWithRedirects(urlStr);
                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    call.reject("Download failed (HTTP " + code + ").");
                    return;
                }

                long totalBytes = conn.getContentLengthLong();
                long downloaded = 0;
                int lastPct = -1;

                try (InputStream in = new BufferedInputStream(conn.getInputStream());
                     FileOutputStream out = new FileOutputStream(apkFile)) {
                    byte[] buffer = new byte[16384];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        if (cancelled) {
                            apkFile.delete();
                            call.reject("Download cancelled.");
                            return;
                        }
                        out.write(buffer, 0, read);
                        downloaded += read;
                        if (totalBytes > 0) {
                            int pct = (int) Math.min(100, (downloaded * 100) / totalBytes);
                            if (pct != lastPct) {
                                lastPct = pct;
                                JSObject prog = new JSObject();
                                prog.put("progress", pct);
                                prog.put("downloadedBytes", downloaded);
                                prog.put("totalBytes", totalBytes);
                                notifyListeners("downloadProgress", prog);
                            }
                        }
                    }
                    out.flush();
                }

                JSObject doneProg = new JSObject();
                doneProg.put("progress", 100);
                doneProg.put("downloadedBytes", downloaded);
                doneProg.put("totalBytes", totalBytes > 0 ? totalBytes : downloaded);
                notifyListeners("downloadProgress", doneProg);

                Uri contentUri = FileProvider.getUriForFile(
                    getContext(),
                    getContext().getPackageName() + ".fileprovider",
                    apkFile
                );

                Intent installIntent = new Intent(Intent.ACTION_VIEW);
                installIntent.setDataAndType(contentUri, "application/vnd.android.package-archive");
                installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

                getActivity().runOnUiThread(() -> {
                    try {
                        getContext().startActivity(installIntent);
                        JSObject ret = new JSObject();
                        ret.put("started", true);
                        ret.put("filePath", apkFile.getAbsolutePath());
                        call.resolve(ret);
                    } catch (Exception ex) {
                        call.reject("Could not launch installer: " + ex.getMessage());
                    }
                });
            } catch (Exception e) {
                call.reject("Download error: " + e.getMessage());
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }
}
