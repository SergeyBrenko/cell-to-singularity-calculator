package io.github.sergeybrenko.ctstimer;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONObject;

/**
 * Окно приложения: внутри тот же сайт с GitHub Pages, поэтому интерфейс
 * обновляется сам. Android добавляет только уведомления через будильники
 * (см. Bridge и Alarms).
 */
public class MainActivity extends Activity {
    static final String SITE = "https://sergeybrenko.github.io/cell-to-singularity-calculator/";
    private static final int REQ_NOTIFY = 1;
    private static final int BG = 0xFF0C0E11;

    private WebView web;
    private boolean pageReady = false;
    private String pendingTab = null;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        web = new WebView(this);
        web.setBackgroundColor(BG);
        root.addView(web, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);

        // Контент под строкой состояния и клавиатурой не прячем
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout()
                        | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return WindowInsets.CONSUMED;
            });
        }

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(this), "CtsAndroid");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                if (u.toString().startsWith(SITE)) return false;
                startActivity(new Intent(Intent.ACTION_VIEW, u));
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pageReady = true;
                if (pendingTab != null) {
                    openTab(pendingTab);
                    pendingTab = null;
                }
            }
        });

        if (state != null) web.restoreState(state);
        else web.loadUrl(SITE);
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    // Тап по уведомлению открывает вкладку, которая досчитала
    private void handleIntent(Intent intent) {
        String tab = intent == null ? null : intent.getStringExtra("tab");
        if (tab == null) return;
        if (pageReady) openTab(tab);
        else pendingTab = tab;
    }

    private void openTab(String tab) {
        web.evaluateJavascript("window.ctsOpenTab && window.ctsOpenTab(" + JSONObject.quote(tab) + ")", null);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onPause() {
        web.onPause();
        super.onPause();
    }

    boolean notificationsEnabled() {
        return getSystemService(NotificationManager.class).areNotificationsEnabled();
    }

    void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
        } else {
            sendPermission();
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        if (code == REQ_NOTIFY) sendPermission();
    }

    private void sendPermission() {
        web.evaluateJavascript("window.ctsNativePermission && window.ctsNativePermission("
                + notificationsEnabled() + ")", null);
    }

    void openNotificationSettings() {
        Intent i = new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
        startActivity(i);
    }
}
