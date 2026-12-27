package com.plasmabrowser.app.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Message
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout

class PlasmaWebView(
    context: Context,
    val tabId: String,
    private val callbacks: Callbacks,
) : FrameLayout(context) {

    interface Callbacks {
        fun onPageStarted(tabId: String, url: String)
        fun onPageFinished(tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean)
        fun onProgress(tabId: String, progress: Int)
        fun onTitle(tabId: String, title: String)
        fun onDownload(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?)
        fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback)
        fun onHideCustomView()
        fun onCreateWindow(resultMsg: Message?): Boolean
    }

    val webView: WebView = WebView(context)
    private var customView: View? = null

    init {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        webView.layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        configure(webView)
        addView(webView)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configure(view: WebView) {
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, true)
        view.setLayerType(LAYER_TYPE_HARDWARE, null)
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(true)
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            allowFileAccess = false
            allowContentAccess = true
            userAgentString = UserAgents.mobile(userAgentString)
        }
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url.toString()
                return !(url.startsWith("http://") || url.startsWith("https://") || url.startsWith("plasma://") || url.startsWith("about:"))
            }

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                callbacks.onPageStarted(tabId, url)
            }

            override fun onPageFinished(view: WebView, url: String) {
                callbacks.onPageFinished(
                    tabId,
                    url,
                    view.title.orEmpty(),
                    view.canGoBack(),
                    view.canGoForward(),
                )
            }
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                callbacks.onProgress(tabId, newProgress)
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                callbacks.onTitle(tabId, title.orEmpty())
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view == null || callback == null) return
                customView = view
                callbacks.onShowCustomView(view, callback)
            }

            override fun onHideCustomView() {
                customView = null
                callbacks.onHideCustomView()
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?,
            ): Boolean = callbacks.onCreateWindow(resultMsg)
        }
        view.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            callbacks.onDownload(url, userAgent, contentDisposition, mimeType)
        }
    }

    fun applyDesktopSite(enabled: Boolean, defaultUa: String) {
        webView.settings.userAgentString = if (enabled) UserAgents.DESKTOP else UserAgents.mobile(defaultUa)
    }

    fun applyPrivate(isPrivate: Boolean) {
        webView.settings.cacheMode = if (isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        webView.settings.saveFormData = !isPrivate
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.pointerCount >= 2) {
            parent?.requestDisallowInterceptTouchEvent(false)
            return false
        }
        return super.dispatchTouchEvent(ev)
    }

    fun setInteractive(enabled: Boolean) {
        webView.isEnabled = enabled
        webView.isClickable = enabled
        webView.isFocusable = enabled
        webView.isFocusableInTouchMode = enabled
        isClickable = enabled
    }

    fun load(url: String) {
        if (UrlResolver.isHome(url)) {
            webView.loadDataWithBaseURL("https://plasma.browser/home", HomePage.html, "text/html", "utf-8", UrlResolver.HOME_URL)
        } else {
            webView.loadUrl(url)
        }
    }

    fun captureHtml(callback: (String?) -> Unit) {
        webView.evaluateJavascript(
            "(function(){return document.documentElement ? document.documentElement.outerHTML : '';})();",
        ) { value ->
            callback(unescapeJs(value))
        }
    }

    fun destroyWebView() {
        webView.stopLoading()
        webView.loadUrl("about:blank")
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }

    private fun unescapeJs(value: String?): String? {
        if (value == null || value == "null") return null
        return try {
            org.json.JSONTokener(value).nextValue()?.toString()
        } catch (_: Exception) {
            value.trim('"')
        }
    }
}
