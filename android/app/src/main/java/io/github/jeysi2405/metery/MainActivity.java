package io.github.jeysi2405.metery;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.getcapacitor.BridgeActivity;
import java.io.File;

public class MainActivity extends BridgeActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        registerPlugin(AppUpdaterPlugin.class);
        super.onCreate(savedInstanceState);

        applySavedOtaIfValid();

        Window window = getWindow();
        int bgColor = Color.parseColor("#09090b");
        window.getDecorView().setBackgroundColor(bgColor);

        WindowInsetsControllerCompat controller =
            WindowCompat.getInsetsController(window, window.getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(false);
        }

        View contentView = findViewById(android.R.id.content);
        if (contentView != null) {
            contentView.setBackgroundColor(bgColor);
            ViewCompat.setOnApplyWindowInsetsListener(contentView, (v, windowInsets) -> {
                Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                        | WindowInsetsCompat.Type.displayCutout()
                        | WindowInsetsCompat.Type.ime()
                );
                v.setPadding(insets.left, insets.top, insets.right, insets.bottom);
                return WindowInsetsCompat.CONSUMED;
            });
            ViewCompat.requestApplyInsets(contentView);
        }
    }

    private void applySavedOtaIfValid() {
        try {
            SharedPreferences prefs = getSharedPreferences(AppUpdaterPlugin.PREFS_NAME, Context.MODE_PRIVATE);
            String savedPath = prefs.getString(AppUpdaterPlugin.KEY_OTA_PATH, null);
            long savedBaseCode = prefs.getLong(AppUpdaterPlugin.KEY_BASE_VERSION_CODE, -1);
            if (savedPath == null || savedBaseCode < 0) return;

            long currentCode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                ? getPackageManager().getPackageInfo(getPackageName(), 0).getLongVersionCode()
                : getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;

            // If a newer full APK was installed, drop the older OTA bundle
            if (currentCode != savedBaseCode) {
                prefs.edit().clear().apply();
                return;
            }

            File indexFile = new File(savedPath, "index.html");
            if (indexFile.exists() && bridge != null) {
                bridge.setServerBasePath(savedPath);
            } else {
                prefs.edit().clear().apply();
            }
        } catch (Exception ignored) {
            // Fall back safely to embedded assets
        }
    }
}
