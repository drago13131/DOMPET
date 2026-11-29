package com.example.fullbrowser

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

class MainActivity : Activity() {

    // Change this to the website you want to open
    private val home = "https://siswa.pijarsekolah.id/sman11tangerangselatan/login"

    private lateinit var root: FrameLayout
    private lateinit var web: WebView
    private var customView: View? = null
    private var customCallback: WebChromeClient.CustomViewCallback? = null

    private val spoofJs = """
(function () {
  if (window.__spoofed) return;
  window.__spoofed = true;

  var types = ['visibilitychange','webkitvisibilitychange','mozvisibilitychange',
    'msvisibilitychange','pagehide','mouseleave','mouseenter','focusin','focusout','blur'];

  function isRoot(t) {
    return t === window || t === document ||
           t === document.documentElement || t === document.body;
  }

  // 1. Stop these events before any page script sees them
  types.forEach(function (type) {
    window.addEventListener(type, function (e) {
      if (isRoot(e.target)) e.stopImmediatePropagation();
    }, true);
  });

  // 2. Ignore listeners registered for these events on window/document/html/body
  var nativeAdd = EventTarget.prototype.addEventListener;
  EventTarget.prototype.addEventListener = function (type, fn, opts) {
    if (types.indexOf(type) !== -1 && isRoot(this)) return;
    return nativeAdd.call(this, type, fn, opts);
  };

  // 3. Ignore on* handler properties
  ['onblur','onpagehide','onvisibilitychange','onmouseleave','onmouseenter',
   'onfocusin','onfocusout'].forEach(function (p) {
    [window, document].forEach(function (o) {
      try {
        Object.defineProperty(o, p, {
          get: function () { return null; },
          set: function () {},
          configurable: true
        });
      } catch (e) {}
    });
  });

  // 4. Always report visible + focused
  function def(o, p, v) {
    try { Object.defineProperty(o, p, { get: function () { return v; }, configurable: true }); }
    catch (e) {}
  }
  def(document, 'hidden', false);
  def(document, 'webkitHidden', false);
  def(document, 'mozHidden', false);
  def(document, 'visibilityState', 'visible');
  def(document, 'webkitVisibilityState', 'visible');
  document.hasFocus = function () { return true; };
})();
"""

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }

        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView, request: WebResourceRequest
                ): Boolean = false

                // Fallback if document-start scripts are not supported
                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                    view.evaluateJavascript(spoofJs, null)
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    customView = view
                    customCallback = callback
                    web.visibility = View.GONE
                    root.addView(view, FrameLayout.LayoutParams(-1, -1))
                }

                override fun onHideCustomView() {
                    customView?.let { root.removeView(it) }
                    customView = null
                    customCallback?.onCustomViewHidden()
                    customCallback = null
                    web.visibility = View.VISIBLE
                }
            }
        }

        // Inject the spoofer before any page script runs
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(web, spoofJs, setOf("*"))
        }

        root.addView(web, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)

        hideSystemBars()

        web.loadUrl(intent?.data?.toString() ?: home)
    }

    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let {
                it.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                it.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            customView != null -> web.webChromeClient?.onHideCustomView()
            web.canGoBack() -> web.goBack()
            else -> @Suppress("DEPRECATION") super.onBackPressed()
        }
    }

    override fun onPause() { super.onPause(); web.onPause() }
    override fun onResume() { super.onResume(); web.onResume() }

    override fun onDestroy() {
        root.removeAllViews()
        web.destroy()
        super.onDestroy()
    }
}
