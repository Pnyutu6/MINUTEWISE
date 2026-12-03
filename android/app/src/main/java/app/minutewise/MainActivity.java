package app.minutewise;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Hosts the Minutewise web app (assets/www) and gives it native notifications and alarms. */
public class MainActivity extends Activity {
    private WebView web;
    private boolean pageReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Notifier.ensureChannel(this);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("file".equals(u.getScheme())) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (Exception ignored) {
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pageReady = true;
                handleOpen(getIntent());
            }
        });
        web.addJavascriptInterface(new Bridge(this), "AndroidBridge");
        setContentView(web);
        web.loadUrl("file:///android_asset/www/index.html");

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (pageReady) handleOpen(intent);
    }

    private void handleOpen(Intent intent) {
        if (intent == null) return;
        String what = intent.getStringExtra("open");
        if (what == null) return;
        intent.removeExtra("open");
        String safe = what.replaceAll("[^a-z]", "");
        web.evaluateJavascript(
                "window.minutewiseFromNotification&&window.minutewiseFromNotification('" + safe + "')", null);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    /** Methods the web app calls as window.AndroidBridge.* */
    public static class Bridge {
        private final Activity activity;

        Bridge(Activity activity) {
            this.activity = activity;
        }

        @JavascriptInterface
        public void notify(String title, String body) {
            Notifier.show(activity, title, body, "app", 3000);
        }

        @JavascriptInterface
        public void schedule(String id, String atMillis, String title, String body) {
            try {
                Notifier.schedule(activity, id, Long.parseLong(atMillis), title, body);
            } catch (NumberFormatException ignored) {
            }
        }

        @JavascriptInterface
        public void cancel(String id) {
            Notifier.cancel(activity, id);
        }

        @JavascriptInterface
        public void setHourly(boolean on) {
            Notifier.setHourly(activity, on);
        }

        @JavascriptInterface
        public void setQuiet(String sleep, String wake) {
            activity.getSharedPreferences(Notifier.PREFS, 0).edit()
                    .putString("sleep", sleep).putString("wake", wake).apply();
        }

        @JavascriptInterface
        public void requestPermission() {
            if (Build.VERSION.SDK_INT >= 33) {
                activity.runOnUiThread(() ->
                        activity.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1));
            }
        }
    }
}
