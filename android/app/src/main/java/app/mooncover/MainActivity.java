package app.mooncover;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG_COLOR = 0xFF070A14;
    private static final String APP_HOST = "moon.local";
    private static final String START_URL = "https://moon.local/index.html";
    private WebView webView;
    private UpdateChecker updateChecker;
    private boolean initialUpdateChecked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configureSystemBars();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG_COLOR);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets sys = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(sys.left, sys.top, sys.right, sys.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });

        webView = new WebView(this);
        updateChecker = new UpdateChecker(this);
        webView.setBackgroundColor(BG_COLOR);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        configureWebSettings(webView.getSettings());
        webView.addJavascriptInterface(new AppBridge(), "MoonNative");
        webView.setWebViewClient(new LocalAssetWebViewClient());
        root.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        if (savedInstanceState == null) webView.loadUrl(START_URL);
        else webView.restoreState(savedInstanceState);
    }

    @SuppressWarnings("deprecation")
    private void configureSystemBars() {
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(BG_COLOR);
        window.setNavigationBarColor(BG_COLOR);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                controller.setSystemBarsAppearance(0,
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            }
        } else {
            View decor = window.getDecorView();
            int flags = decor.getSystemUiVisibility() & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            decor.setSystemUiVisibility(flags);
        }
    }

    private static void configureWebSettings(WebSettings s) {
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setGeolocationEnabled(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webView != null) { webView.onPause(); webView.pauseTimers(); }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) { webView.onResume(); webView.resumeTimers(); }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("MoonNative");
            ViewGroup parent = (ViewGroup) webView.getParent();
            if (parent != null) parent.removeView(webView);
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) { webView.goBack(); return; }
        super.onBackPressed();
    }

    private final class AppBridge {
        @JavascriptInterface
        public void share(String title, String text) {
            if (text == null || text.trim().isEmpty()) return;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType("text/plain");
                if (title != null && !title.trim().isEmpty()) {
                    intent.putExtra(Intent.EXTRA_SUBJECT, title);
                }
                intent.putExtra(Intent.EXTRA_TEXT, text);
                Intent chooser = Intent.createChooser(intent,
                        title != null && !title.trim().isEmpty() ? title : null);
                try {
                    startActivity(chooser);
                } catch (ActivityNotFoundException ignored) {}
            });
        }

        @JavascriptInterface
        public String getUpdateConfig() {
            return updateChecker != null ? updateChecker.getConfigJson() : "{}";
        }

        @JavascriptInterface
        public void setAutoUpdateCheck(boolean enabled) {
            if (updateChecker != null) updateChecker.setAutoCheckEnabled(enabled);
        }

        @JavascriptInterface
        public void checkUpdatesNow() {
            if (updateChecker != null) updateChecker.checkAsync(true, MainActivity.this::pushUpdateState);
        }

        @JavascriptInterface
        public void openReleases() {
            runOnUiThread(() -> UpdateChecker.openReleases(MainActivity.this));
        }

        @JavascriptInterface
        public void openRepo() {
            runOnUiThread(() -> UpdateChecker.openRepo(MainActivity.this));
        }
    }

    private void pushUpdateState(String stateJson) {
        runOnUiThread(() -> {
            if (webView != null && !isFinishing() && !isDestroyed()) {
                webView.evaluateJavascript("window.MoonUpdates&&window.MoonUpdates.onState(" + stateJson + ")", null);
            }
        });
    }

    private final class LocalAssetWebViewClient extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            if (uri == null || !"https".equals(uri.getScheme()) || !APP_HOST.equals(uri.getHost())) {
                return emptyResponse(403, "Forbidden");
            }
            String path = uri.getPath();
            if (path == null) path = "";
            while (path.startsWith("/")) path = path.substring(1);
            if (path.isEmpty()) path = "index.html";
            if (path.contains("..") || path.contains("\\")) return emptyResponse(403, "Forbidden");
            try {
                InputStream stream = getAssets().open("www/" + path);
                String mime = mimeTypeFor(path);
                return new WebResourceResponse(mime, isTextMime(mime) ? "utf-8" : null, stream);
            } catch (IOException e) {
                return emptyResponse(404, "Not Found");
            }
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            return uri == null || !"https".equals(uri.getScheme()) || !APP_HOST.equals(uri.getHost());
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            if (!initialUpdateChecked && updateChecker != null) {
                initialUpdateChecked = true;
                updateChecker.checkAsync(false, MainActivity.this::pushUpdateState);
            }
        }
    }

    private static WebResourceResponse emptyResponse(int statusCode, String reason) {
        return new WebResourceResponse("text/plain", "utf-8", statusCode, reason,
                null, new ByteArrayInputStream(new byte[0]));
    }

    private static String mimeTypeFor(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".html") || lower.endsWith(".htm")) return "text/html";
        if (lower.endsWith(".css")) return "text/css";
        if (lower.endsWith(".js")) return "application/javascript";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".json")) return "application/json";
        return "application/octet-stream";
    }

    private static boolean isTextMime(String mime) {
        return mime.startsWith("text/") || "application/javascript".equals(mime)
                || "image/svg+xml".equals(mime) || "application/json".equals(mime);
    }
}
