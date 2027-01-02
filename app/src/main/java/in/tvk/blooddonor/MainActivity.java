package in.tvk.blooddonor;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.firebase.messaging.FirebaseMessaging;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final String HOME_URL =
        "https://tvkitwingtiruchengode-glitch.github.io/tvk-blood-donor-app/";
    private static final int COLOR_STATUS_BAR = Color.parseColor("#5E0014");
    private static final int COLOR_MAROON = Color.parseColor("#8A0420");
    private static final int COLOR_BG = Color.parseColor("#F4F5F7");
    private static final int REQ_POST_NOTIFICATIONS = 1001;

    private LinearLayout root;
    private View statusBarSpacer;
    private View navBarSpacer;
    private FrameLayout contentFrame;
    private WebView webView;
    private View errorView;
    private String cachedFcmToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        TvkMessagingService.ensureNotificationChannel(this);
        requestNotificationPermissionIfNeeded();
        fetchAndSyncFcmToken();

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_STATUS_BAR);

        statusBarSpacer = new View(this);
        statusBarSpacer.setBackgroundColor(COLOR_STATUS_BAR);
        root.addView(statusBarSpacer, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0
        ));

        contentFrame = new FrameLayout(this);
        contentFrame.setBackgroundColor(COLOR_BG);
        LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        );
        root.addView(contentFrame, contentParams);

        webView = new WebView(this);
        webView.setBackgroundColor(COLOR_BG);
        contentFrame.addView(webView, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ));

        navBarSpacer = new View(this);
        navBarSpacer.setBackgroundColor(Color.WHITE);
        root.addView(navBarSpacer, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0
        ));

        configureWebView();
        setContentView(root);
        configureSystemBars();
        applyWindowInsets();

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            // Clear stale cached web UI on fresh app launch so website updates appear right away.
            webView.clearCache(true);
            loadHome();
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                    new String[]{ Manifest.permission.POST_NOTIFICATIONS },
                    REQ_POST_NOTIFICATIONS
                );
            }
        }
    }

    private void fetchAndSyncFcmToken() {
        try {
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                if (!task.isSuccessful() || task.getResult() == null) return;
                cachedFcmToken = task.getResult();
                TvkMessagingService.saveTokenToSupabase(cachedFcmToken);
                forwardTokenToWebView();
            });
        } catch (Exception ignored) {
            // Keep app usable even if Play Services is unavailable.
        }
    }

    private void forwardTokenToWebView() {
        if (webView == null || cachedFcmToken == null || cachedFcmToken.isEmpty()) return;
        String jsArg = JSONObject.quote(cachedFcmToken);
        runOnUiThread(() -> {
            if (webView != null) {
                webView.evaluateJavascript(
                    "if (window.registerAndroidPushToken) window.registerAndroidPushToken(" + jsArg + ");",
                    null
                );
            }
        });
    }

    private void configureSystemBars() {
        getWindow().setStatusBarColor(COLOR_STATUS_BAR);
        getWindow().setNavigationBarColor(Color.WHITE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.setSystemBarsAppearance(
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS |
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                );
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            View decor = getWindow().getDecorView();
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
    }

    private void applyWindowInsets() {
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int top;
            int bottom;
            int left;
            int right;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() |
                        WindowInsets.Type.displayCutout() |
                        WindowInsets.Type.ime()
                );
                top = bars.top;
                bottom = bars.bottom;
                left = bars.left;
                right = bars.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }

            LinearLayout.LayoutParams topParams =
                (LinearLayout.LayoutParams) statusBarSpacer.getLayoutParams();
            if (topParams.height != top) {
                topParams.height = top;
                statusBarSpacer.setLayoutParams(topParams);
            }

            LinearLayout.LayoutParams bottomParams =
                (LinearLayout.LayoutParams) navBarSpacer.getLayoutParams();
            if (bottomParams.height != bottom) {
                bottomParams.height = bottom;
                navBarSpacer.setLayoutParams(bottomParams);
            }

            contentFrame.setPadding(left, 0, right, 0);
            return insets;
        });
        root.requestApplyInsets();
    }

    private void configureWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return routeUrl(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return routeUrl(Uri.parse(url));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                hideError();
                forwardTokenToWebView();
            }

            @Override
            public void onReceivedError(WebView view,
                    WebResourceRequest request,
                    android.webkit.WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request.isForMainFrame()) showError();
            }
        });
    }

    private boolean routeUrl(Uri uri) {
        String scheme = uri.getScheme() == null ? "" : uri.getScheme();
        String host = uri.getHost() == null ? "" : uri.getHost();

        if ("https".equalsIgnoreCase(scheme) &&
            ("tvkitwingtiruchengode-glitch.github.io".equalsIgnoreCase(host) ||
             "macwpgvdqjqvfrchefqw.supabase.co".equalsIgnoreCase(host))) {
            return false;
        }

        if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme) ||
            "whatsapp".equalsIgnoreCase(scheme) || "tel".equalsIgnoreCase(scheme) ||
            "mailto".equalsIgnoreCase(scheme)) {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                startActivity(intent);
            } catch (Exception ignored) {
                // No compatible app installed.
            }
            return true;
        }
        return true;
    }

    private void loadHome() {
        hideError();
        if (!hasInternet()) {
            showError();
            return;
        }
        Map<String, String> headers = new HashMap<>();
        headers.put("Cache-Control", "no-cache");
        headers.put("Pragma", "no-cache");
        webView.loadUrl(HOME_URL, headers);
    }

    private boolean hasInternet() {
        try {
            ConnectivityManager cm =
                (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            Network network = cm.getActiveNetwork();
            if (network == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(network);
            return caps != null &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Exception e) {
            return true;
        }
    }

    private void showError() {
        if (errorView != null) return;

        FrameLayout panel = new FrameLayout(this);
        panel.setBackgroundColor(Color.WHITE);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        content.setPadding(48, 48, 48, 48);

        TextView title = new TextView(this);
        title.setText("Unable to connect");
        title.setTextColor(Color.rgb(29, 35, 48));
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER);

        TextView message = new TextView(this);
        message.setText("Please check your internet connection and try again.");
        message.setTextColor(Color.rgb(102, 112, 133));
        message.setTextSize(15);
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, 16, 0, 28);

        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(COLOR_MAROON);
        btnBg.setCornerRadius(24f);

        Button retry = new Button(this);
        retry.setText("Retry");
        retry.setTextColor(Color.WHITE);
        retry.setAllCaps(false);
        retry.setBackground(btnBg);
        retry.setPadding(64, 24, 64, 24);
        retry.setOnClickListener(v -> {
            if (webView != null) webView.clearCache(true);
            loadHome();
        });

        content.addView(title);
        content.addView(message);
        content.addView(retry);

        panel.addView(content, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ));
        errorView = panel;
        contentFrame.addView(errorView);
    }

    private void hideError() {
        if (errorView != null) {
            contentFrame.removeView(errorView);
            errorView = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (webView != null) webView.saveState(outState);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
