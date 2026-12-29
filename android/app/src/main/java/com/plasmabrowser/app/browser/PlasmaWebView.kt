package com.plasmabrowser.app.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Message
import android.net.http.SslError
import android.util.Base64
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.graphics.Outline
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceError
import android.webkit.SslErrorHandler
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import java.util.UUID
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.plasmabrowser.app.ui.theme.PlasmaPalette
import com.plasmabrowser.app.ui.theme.PlasmaPalettes

class PlasmaWebView(
    context: Context,
    val tabId: String,
    private val callbacks: Callbacks,
) : FrameLayout(context) {

    interface Callbacks {
        fun onPageStarted(tabId: String, url: String)
        fun onPageFinished(tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean)
        fun onPageError(tabId: String, failure: NavigationFailure, canGoBack: Boolean, canGoForward: Boolean)
        fun onRendererGone(holder: PlasmaWebView, failure: NavigationFailure)
        fun onProgress(tabId: String, progress: Int)
        fun onTitle(tabId: String, title: String)
        fun onDownload(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?)
        fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback)
        fun onHideCustomView()
        fun onCreateWindow(resultMsg: Message?): Boolean
        fun onLongPressHit(tabId: String, type: Int, extra: String?)
    }

    val webView: WebView = WebView(context)
    private val navigation = MainFrameNavigation()
    private var webViewDestroyed = false
    private var privateCell = false
    private var interactiveCell = false
    private var readingToken: String? = null
    private var readingUrl: String? = null
    private val readingEntry by lazy { readAssetText("reading-flow-enter.js") }
    private val readingExit by lazy { readAssetText("reading-flow-exit.js") }
    private var customView: View? = null
    private var lensRound: Boolean? = null
    private var fontCss: String = FontFace.SANS.css
    private var textZoomPercent: Int = 100
    private var nerdType: Boolean = true
    private var circularRestyle: Boolean = false
    private var palette: PlasmaPalette = PlasmaPalettes.CHRONO
    private val orbitronDataUri: String = fontDataUri("fonts/orbitron.ttf")
    private val shareTechDataUri: String = fontDataUri("fonts/share_tech_mono.ttf")

    init {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        webView.layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        configure(webView)
        addView(webView)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configure(view: WebView) {
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, false)
        CookieManager.getInstance().flush()
        view.setLayerType(LAYER_TYPE_HARDWARE, null)
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(true)
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            allowFileAccess = false
            allowContentAccess = false
            userAgentString = UserAgents.mobile(userAgentString)
            textZoom = textZoomPercent
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_AUTHENTICATION)) {
            WebSettingsCompat.setWebAuthenticationSupport(
                view.settings,
                WebSettingsCompat.WEB_AUTHENTICATION_SUPPORT_FOR_APP,
            )
        }
        installFontScript(view)
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (webViewDestroyed) return true
                val url = request.url.toString()
                if (request.isForMainFrame && UrlResolver.isHome(url)) {
                    load(UrlResolver.HOME_URL)
                    return true
                }
                // Only the native home route may handle plasma://; do not send the
                // internal alias to DNS or permit subframes to navigate the app.
                if (UrlResolver.isHome(url)) return true
                return !(url.startsWith("http://") || url.startsWith("https://") || url.startsWith("about:") || url.startsWith("data:"))
            }

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                if (webViewDestroyed) return
                leaveReadingFlow()
                if (navigation.started(url)) callbacks.onPageStarted(tabId, UrlResolver.canonicalUrl(url))
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                if (!webViewDestroyed && readingToken != null && (isReload || url != readingUrl)) leaveReadingFlow()
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (webViewDestroyed) return
                navigation.fail(request.isForMainFrame, request.url.toString(),
                    FailureReason.fromWebViewCode(error.errorCode))?.let { publishFailure(view, it) }
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                // Never bypass WebView's TLS policy. Subresource TLS failures remain blocked
                // without replacing an otherwise successful main-frame document.
                handler.cancel()
                if (webViewDestroyed) return
                navigation.failTlsIfCurrent(error.url)?.let { publishFailure(view, it) }
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (webViewDestroyed || !navigation.mayFinish(url)) return
                applyLiveFont(view)
                view.evaluateJavascript(NerdType.overlayScript(nerdType), null)
                view.evaluateJavascript(CircularRestyle.scriptFor(circularRestyle), null)
                callbacks.onPageFinished(
                    tabId,
                    UrlResolver.canonicalUrl(url),
                    view.title.orEmpty(),
                    view.canGoBack(),
                    view.canGoForward(),
                )
            }
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                // Android can share a renderer among Cells; handle only the supplied holder.
                // Never call page APIs, reload, or evaluate JavaScript on a dead renderer.
                if (!webViewDestroyed) {
                    val failure = navigation.rendererGone()
                    destroyWebView(rendererGone = true)
                    callbacks.onRendererGone(this@PlasmaWebView, failure)
                }
                return true
            }
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                if (!webViewDestroyed && navigation.failure == null) callbacks.onProgress(tabId, newProgress)
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                if (!webViewDestroyed && navigation.failure == null) callbacks.onTitle(tabId, title.orEmpty())
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (webViewDestroyed || view == null || callback == null) return
                leaveReadingFlow()
                customView = view
                callbacks.onShowCustomView(view, callback)
            }

            override fun onHideCustomView() {
                if (webViewDestroyed) return
                customView = null
                callbacks.onHideCustomView()
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?,
            ): Boolean = !webViewDestroyed && isUserGesture && callbacks.onCreateWindow(resultMsg)
        }
        view.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            if (!webViewDestroyed) callbacks.onDownload(url, userAgent, contentDisposition, mimeType)
        }
        view.setOnLongClickListener {
            if (webViewDestroyed) return@setOnLongClickListener false
            val hit = view.hitTestResult
            callbacks.onLongPressHit(tabId, hit.type, hit.extra)
            false
        }
    }

    private fun publishFailure(view: WebView, failure: NavigationFailure) {
        leaveReadingFlow()
        callbacks.onPageError(tabId, failure, view.canGoBack(), view.canGoForward())
    }

    fun applyDesktopSite(enabled: Boolean, defaultUa: String) {
        if (webViewDestroyed) return
        webView.settings.userAgentString = if (enabled) UserAgents.DESKTOP else UserAgents.mobile(defaultUa)
    }

    /** Native clipping complements Compose clipping for AndroidView-backed pages. */
    fun setLensViewport(round: Boolean) {
        if (lensRound == round) return
        lensRound = round
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                if (view.width <= 0 || view.height <= 0) return
                if (round) outline.setOval(0, 0, view.width, view.height)
                else outline.setRoundRect(0, 0, view.width, view.height, minOf(view.width, view.height) * 0.075f)
            }
        }
        clipToOutline = true
        invalidateOutline()
    }

    fun applyPrivate(isPrivate: Boolean) {
        if (webViewDestroyed) return
        if (isPrivate) leaveReadingFlow()
        privateCell = isPrivate
        webView.settings.cacheMode = if (isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        webView.settings.saveFormData = !isPrivate
    }

    fun applyTypography(font: FontFace, zoomPercent: Int) {
        applyLook(font, zoomPercent, palette, nerdType)
    }

    fun applyLook(font: FontFace, zoomPercent: Int, theme: PlasmaPalette, nerd: Boolean, restyle: Boolean = circularRestyle) {
        if (webViewDestroyed) return
        fontCss = font.css
        textZoomPercent = zoomPercent.coerceIn(50, 300)
        palette = theme
        nerdType = nerd
        circularRestyle = restyle
        webView.settings.textZoom = textZoomPercent
        installFontScript(webView)
        applyLiveFont(webView)
        webView.evaluateJavascript(CircularRestyle.scriptFor(circularRestyle), null)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.pointerCount >= 2) {
            parent?.requestDisallowInterceptTouchEvent(false)
            return false
        }
        return super.dispatchTouchEvent(ev)
    }

    fun setInteractive(enabled: Boolean) {
        if (webViewDestroyed) return
        interactiveCell = enabled
        if (!enabled) leaveReadingFlow()
        webView.isEnabled = enabled
        webView.isClickable = enabled
        webView.isFocusable = enabled
        webView.isFocusableInTouchMode = enabled
        isClickable = enabled
    }

    fun load(url: String) {
        if (webViewDestroyed) return
        leaveReadingFlow()
        navigation.begin(url)
        if (UrlResolver.isHome(url)) {
            webView.loadDataWithBaseURL(UrlResolver.HOME_BASE_URL, HomePage.html, "text/html", "utf-8", UrlResolver.HOME_URL)
        } else {
            webView.loadUrl(url)
        }
    }

    fun loadHtml(html: String, baseUrl: String = "https://plasma.browser/engine") {
        if (webViewDestroyed) return
        leaveReadingFlow()
        navigation.begin(baseUrl)
        webView.loadDataWithBaseURL(baseUrl, html, "text/html", "utf-8", null)
    }

    fun reload() {
        if (webViewDestroyed) return
        leaveReadingFlow()
        val failure = navigation.failure
        if (failure != null) {
            if (failure.canRetry) load(failure.url)
        } else if (UrlResolver.isHome(navigation.currentUrl)) {
            load(UrlResolver.HOME_URL)
        } else {
            webView.reload()
        }
    }

    /** Only a user's explicit native command on a focused, ordinary Cell reaches this method. */
    fun enterReadingFlow(expectedUrl: String, callback: (Boolean) -> Unit) {
        if (webViewDestroyed || privateCell || !interactiveCell || !isAttachedToWindow || !webView.isShown ||
            customView != null || navigation.failure != null ||
            webView.url != expectedUrl || !ReadingFlow.allowsUrl(expectedUrl) ||
            readingEntry.isBlank() || readingExit.isBlank()) {
            callback(false)
            return
        }
        leaveReadingFlow()
        val token = UUID.randomUUID().toString().replace("-", "")
        readingToken = token
        readingUrl = expectedUrl
        webView.evaluateJavascript(ReadingFlow.enterScript(readingEntry, token, expectedUrl)) { result ->
            val valid = !webViewDestroyed && readingToken == token && !privateCell && interactiveCell &&
                isAttachedToWindow && webView.isShown &&
                webView.url == expectedUrl && ReadingFlow.wasApplied(result)
            if (!valid) {
                // A pending enter may complete just after native navigation/focus changed.
                // Cleanup uses only this instance's random markers, never page-owned IDs.
                if (readingToken == token) leaveReadingFlow()
                else if (!webViewDestroyed && !privateCell && webView.url == expectedUrl) {
                    webView.evaluateJavascript(ReadingFlow.exitScript(readingExit, token), null)
                }
            }
            callback(valid)
        }
    }

    fun leaveReadingFlow() {
        val token = readingToken ?: return
        readingToken = null
        readingUrl = null
        if (!webViewDestroyed && !privateCell) webView.evaluateJavascript(ReadingFlow.exitScript(readingExit, token), null)
    }

    override fun onDetachedFromWindow() {
        leaveReadingFlow()
        super.onDetachedFromWindow()
    }

    private fun readAssetText(path: String): String =
        runCatching { context.assets.open(path).bufferedReader().use { it.readText() } }.getOrDefault("")

    fun captureText(callback: (String?) -> Unit) {
        if (webViewDestroyed || navigation.failure != null) { callback(null); return }
        webView.evaluateJavascript(
            "(function(){return document.body ? document.body.innerText : '';})();",
        ) { value ->
            callback(if (webViewDestroyed) null else unescapeJs(value))
        }
    }

    fun captureSnapshot(): Bitmap? {
        if (webViewDestroyed || navigation.failure != null) return null
        val width = webView.width
        val height = webView.height
        if (width <= 0 || height <= 0) return null
        return try {
            // Bounded thumbnails, not full screen-sized copies of every Cell.
            val scale = minOf(1f, 720f / maxOf(width, height))
            val bitmap = Bitmap.createBitmap((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.scale(scale, scale)
            webView.draw(canvas)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    fun highlightSentence(sentence: String) {
        if (webViewDestroyed || navigation.failure != null) return
        val escaped = sentence.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")
        webView.evaluateJavascript(
            """
            (function(){
              var mark = document.getElementById('plasma-tts-mark');
              if (mark) { var p = mark.parentNode; p.replaceChild(document.createTextNode(mark.textContent), mark); p.normalize(); }
              var needle = '$escaped';
              if (!needle) return;
              var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT);
              var node;
              while ((node = walker.nextNode())) {
                var idx = node.nodeValue.indexOf(needle);
                if (idx >= 0) {
                  var range = document.createRange();
                  range.setStart(node, idx);
                  range.setEnd(node, idx + needle.length);
                  var span = document.createElement('mark');
                  span.id = 'plasma-tts-mark';
                  span.style.background = '${palette.cssHex(palette.accentAltHex)}';
                  span.style.color = '${palette.cssHex(palette.cytoplasmHex)}';
                  range.surroundContents(span);
                  span.scrollIntoView({block:'center', behavior:'smooth'});
                  break;
                }
              }
            })();
            """.trimIndent(),
            null,
        )
    }

    fun destroyWebView(rendererGone: Boolean = false) {
        if (webViewDestroyed) return
        // Mark dead before detach: onDetachedFromWindow and queued callbacks must not
        // execute against this instance. There is nothing to restore in a destroyed DOM.
        webViewDestroyed = true
        readingToken = null
        readingUrl = null
        customView = null
        if (!rendererGone) webView.stopLoading()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }

    private fun installFontScript(view: WebView) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        val script = fontInjectionScript(fontCss)
        try {
            WebViewCompat.addDocumentStartJavaScript(view, script, setOf("*"))
        } catch (_: Exception) {
            // Older WebView builds reject wildcard origin rules.
        }
    }

    private fun applyLiveFont(view: WebView) {
        view.evaluateJavascript(fontInjectionScript(fontCss), null)
        view.evaluateJavascript(NerdType.overlayScript(nerdType), null)
        view.evaluateJavascript(CircularRestyle.scriptFor(circularRestyle), null)
    }

    private fun fontInjectionScript(cssFamily: String): String {
        val family = cssFamily.replace("'", "\\'")
        val faces = """
            @font-face{font-family:'Orbitron';src:url('$orbitronDataUri') format('truetype');font-weight:700;}
            @font-face{font-family:'Share Tech Mono';src:url('$shareTechDataUri') format('truetype');font-weight:400;}
        """.trimIndent().replace("\n", "")
        val css = faces + NerdType.css(
            accentHex = palette.cssHex(palette.accentHex),
            accentAltHex = palette.cssHex(palette.accentAltHex),
            inkHex = palette.cssHex(palette.inkHex),
            cytoplasmHex = palette.cssHex(palette.cytoplasmHex),
            fontFamily = family,
            enabled = nerdType,
        )
        val escaped = css.replace("\\", "\\\\").replace("'", "\\'")
        return """
            (function(){
              var id = 'plasma-font-style';
              var style = document.getElementById(id);
              if (!style) {
                style = document.createElement('style');
                style.id = id;
                (document.documentElement || document.head).appendChild(style);
              }
              style.textContent = '$escaped';
            })();
        """.trimIndent()
    }

    private fun fontDataUri(assetPath: String): String {
        return try {
            val bytes = context.assets.open(assetPath).use { it.readBytes() }
            "data:font/ttf;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            ""
        }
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
