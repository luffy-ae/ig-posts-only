package com.example.igposts;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayInputStream;
import java.util.Locale;

public class MainActivity extends Activity {

    private WebView webView;
    private static final String IG_HOME = "https://www.instagram.com/";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {

            // Block video files at the network level before they download
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString().toLowerCase(Locale.ROOT);
                if (isVideoRequest(url)) {
                    return new WebResourceResponse(
                            "text/plain",
                            "UTF-8",
                            new ByteArrayInputStream(new byte[0])
                    );
                }
                return super.shouldInterceptRequest(view, request);
            }

            // Redirect Reels and Explore back to the main posts feed
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString().toLowerCase(Locale.ROOT);
                if (url.contains("/reels") || url.contains("/reel/") || url.contains("/explore")) {
                    view.loadUrl(IG_HOME);
                    return true;
                }
                return false;
            }

            // Hide Reels/Explore links and strip video playback
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                injectBlocker(view);
            }
        });

        webView.loadUrl(IG_HOME);
    }

    private boolean isVideoRequest(String url) {
        return url.contains(".mp4")
                || url.contains(".m4v")
                || url.contains(".m3u8")
                || url.contains(".mpd")
                || url.contains(".webm")
                || url.contains("bytestart=")
                || url.contains("byteend=")
                || url.contains("/o1/v/t16/")
                || url.contains("video_dashinit");
    }

    private void injectBlocker(WebView view) {
        String js = "(function() {"
                + "var style = document.getElementById('ig-posts-only-style');"
                + "if (!style) {"
                + "  style = document.createElement('style');"
                + "  style.id = 'ig-posts-only-style';"
                + "  style.innerHTML = 'video { display: none !important; } "
                + "    a[href*=\"/reels/\"], a[href*=\"/explore/\"] { display: none !important; }';"
                + "  document.head.appendChild(style);"
                + "}"
                + "function killVideos() {"
                + "  var videos = document.querySelectorAll('video');"
                + "  for (var i = 0; i < videos.length; i++) {"
                + "    videos[i].pause();"
                + "    videos[i].removeAttribute('src');"
                + "    videos[i].load();"
                + "    videos[i].style.display = 'none';"
                + "  }"
                + "}"
                + "killVideos();"
                + "if (!window._igVideoObserver) {"
                + "  window._igVideoObserver = new MutationObserver(killVideos);"
                + "  window._igVideoObserver.observe(document.body, { childList: true, subtree: true });"
                + "}"
                + "})();";
        view.evaluateJavascript(js, null);
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
