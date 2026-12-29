package io.github.zenithforge01.cadence;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Shows the Cadence page that is packed inside the app.
 * The page is served from a private https address that never leaves the phone. The only
 * outside host it can reach is the Cadence database; every other request is refused.
 */
public class MainActivity extends Activity {
    // Reserved by Android for app content, so no real website can ever answer on it.
    private static final String APP_HOST = "appassets.androidplatform.net";
    private static final String START = "https://" + APP_HOST + "/index.html";
    private static final Map<String, String> FILES = new HashMap<String, String>();
    static {
        FILES.put("/index.html", "text/html");
        FILES.put("/app.js", "text/javascript");
        FILES.put("/supabase.js", "text/javascript");
        FILES.put("/archivo.woff2", "font/woff2");
    }

    private WebView web;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        WebView.setWebContentsDebuggingEnabled(false);
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.latte));

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true); // keeps you logged in; stored in the app's private folder
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setGeolocationEnabled(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setSafeBrowsingEnabled(true);
        CookieManager.getInstance().setAcceptCookie(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);

        final String databaseHost = getString(R.string.database_host);
        final String csp = getString(R.string.content_policy);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                boolean https = "https".equals(u.getScheme());
                if (https && APP_HOST.equals(u.getHost())) return packed(u.getPath(), csp);
                if (https && databaseHost.equals(u.getHost()) && !r.isForMainFrame()) return null; // normal network
                if ("data".equals(u.getScheme()) && !r.isForMainFrame()) return null; // icons in the stylesheet
                return refuse(403, "Blocked");
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                return !("https".equals(u.getScheme()) && APP_HOST.equals(u.getHost())); // true = do not open
            }
            // onReceivedSslError is left alone on purpose: the default refuses bad certificates.
        });
        setContentView(web);
        web.loadUrl(START);
    }

    private WebResourceResponse packed(String path, String csp) {
        String type = FILES.get(path);
        if (type == null) return refuse(404, "Not found");
        Map<String, String> h = new HashMap<String, String>();
        h.put("Content-Security-Policy", csp);
        h.put("X-Content-Type-Options", "nosniff");
        h.put("Referrer-Policy", "no-referrer");
        h.put("Cache-Control", "no-store");
        try {
            return new WebResourceResponse(type, type.startsWith("font") ? null : "utf-8", 200, "OK", h, getAssets().open("web" + path));
        } catch (IOException e) {
            return refuse(404, "Not found");
        }
    }

    private static WebResourceResponse refuse(int code, String why) {
        return new WebResourceResponse("text/plain", "utf-8", code, why, new HashMap<String, String>(), new ByteArrayInputStream(new byte[0]));
    }

    /** Back closes a dialog, then returns to the calendar, then leaves the app. */
    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.cadenceBack ? cadenceBack() : false", new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String handled) {
                if (!"true".equals(handled)) moveTaskToBack(true);
            }
        });
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }
}
