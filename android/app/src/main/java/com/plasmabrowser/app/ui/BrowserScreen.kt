package com.plasmabrowser.app.ui

import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plasmabrowser.app.browser.BrowserTab
import com.plasmabrowser.app.browser.BrowserViewModel
import com.plasmabrowser.app.browser.CanvasMode
import com.plasmabrowser.app.browser.LibraryPane
import com.plasmabrowser.app.browser.PlasmaWebView
import com.plasmabrowser.app.browser.SidePanel
import com.plasmabrowser.app.browser.UrlResolver
import com.plasmabrowser.app.ui.components.CanvasPucks
import com.plasmabrowser.app.ui.components.EnginePanel
import com.plasmabrowser.app.ui.components.LibraryDrawer
import com.plasmabrowser.app.ui.components.SettingsPanel
import com.plasmabrowser.app.ui.theme.DeepNavy
import com.plasmabrowser.app.ui.theme.Navy
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    addressFocusRequester: FocusRequester,
    fullscreenContainer: FrameLayout?,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val webViews = remember { mutableStateMapOf<String, PlasmaWebView>() }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var toolsOpen by remember { mutableStateOf(false) }
    val defaultUa = remember {
        WebView(context).let { probe ->
            val ua = probe.settings.userAgentString
            probe.destroy()
            ua
        }
    }

    fun holderFor(tab: BrowserTab): PlasmaWebView {
        return webViews.getOrPut(tab.id) {
            PlasmaWebView(context, tab.id, object : PlasmaWebView.Callbacks {
                override fun onPageStarted(tabId: String, url: String) {
                    viewModel.onPageStarted(tabId, url)
                }

                override fun onPageFinished(
                    tabId: String,
                    url: String,
                    title: String,
                    canGoBack: Boolean,
                    canGoForward: Boolean,
                ) {
                    viewModel.onPageFinished(tabId, url, title, canGoBack, canGoForward)
                }

                override fun onProgress(tabId: String, progress: Int) {
                    viewModel.onProgress(tabId, progress)
                }

                override fun onTitle(tabId: String, title: String) {
                    viewModel.onTitle(tabId, title)
                }

                override fun onDownload(
                    url: String,
                    userAgent: String?,
                    contentDisposition: String?,
                    mimeType: String?,
                ) {
                    viewModel.enqueueDownload(url, userAgent, contentDisposition, mimeType)
                }

                override fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
                    customViewCallback = callback
                    fullscreenContainer?.let { container ->
                        container.visibility = View.VISIBLE
                        container.removeAllViews()
                        container.addView(
                            view,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            ),
                        )
                    }
                }

                override fun onHideCustomView() {
                    fullscreenContainer?.removeAllViews()
                    fullscreenContainer?.visibility = View.GONE
                    customViewCallback?.onCustomViewHidden()
                    customViewCallback = null
                }

                override fun onCreateWindow(resultMsg: Message?): Boolean {
                    viewModel.openTab()
                    val transport = resultMsg?.obj as? WebView.WebViewTransport
                    val newId = viewModel.uiState.value.selectedTabId
                    val createdTab = viewModel.uiState.value.tabs.firstOrNull { it.id == newId } ?: return false
                    val created = holderFor(createdTab).webView
                    return if (transport != null) {
                        transport.webView = created
                        resultMsg.sendToTarget()
                        true
                    } else {
                        false
                    }
                }
            }).also { created ->
                created.applyPrivate(tab.isPrivate)
                created.applyDesktopSite(tab.desktopSite, defaultUa)
                created.load(tab.url)
            }
        }
    }

    DisposableEffect(Unit) {
        viewModel.loadUrlHandler = { tabId, url ->
            val tab = viewModel.uiState.value.tabs.firstOrNull { it.id == tabId }
            if (tab != null) {
                val holder = holderFor(tab)
                holder.applyPrivate(tab.isPrivate)
                holder.applyDesktopSite(tab.desktopSite, defaultUa)
                holder.load(url)
            }
        }
        viewModel.evaluateJs = { tabId, script, callback ->
            webViews[tabId]?.webView?.evaluateJavascript(script, callback) ?: callback(null)
        }
        viewModel.pageHtmlProvider = { tabId ->
            suspendCancellableCoroutine { cont ->
                val holder = webViews[tabId]
                if (holder == null) {
                    cont.resume(null)
                } else {
                    holder.captureHtml { html ->
                        if (cont.isActive) cont.resume(html)
                    }
                }
            }
        }
        onDispose {
            viewModel.loadUrlHandler = null
            viewModel.evaluateJs = null
            viewModel.pageHtmlProvider = null
        }
    }

    LaunchedEffect(state.tabs.map { it.id }) {
        val live = state.tabs.map { it.id }.toSet()
        webViews.keys.filterNot { it in live }.forEach { id ->
            webViews.remove(id)?.destroyWebView()
        }
        state.tabs.forEach { holderFor(it) }
    }

    LaunchedEffect(state.addressOpen) {
        if (state.addressOpen) {
            addressFocusRequester.requestFocus()
        }
    }

    val selected = state.selectedTab
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepNavy),
    ) {
        LaunchedEffect(maxWidth, maxHeight) {
            viewModel.setViewport(maxWidth.value, maxHeight.value)
        }
        InfiniteCanvas(
            tabs = state.tabs,
            frames = state.frames,
            selectedTabId = state.selectedTabId,
            camera = state.camera,
            canvasMode = state.canvasMode,
            holderFor = { tab ->
                val holder = holderFor(tab)
                (holder.parent as? ViewGroup)?.removeView(holder)
                holder
            },
            onSelectTab = viewModel::selectTab,
            onFocusTab = viewModel::focusTab,
            onCloseTab = viewModel::closeTab,
            onMoveTab = viewModel::moveTab,
            onResizeTab = viewModel::resizeTab,
            onPan = viewModel::panCamera,
            onZoom = viewModel::zoomCamera,
        )
        CanvasPucks(
            tab = selected,
            tabCount = state.tabs.size,
            canvasMode = state.canvasMode,
            addressOpen = state.addressOpen,
            addressText = state.addressText,
            bookmarked = viewModel.isBookmarked(),
            toolsOpen = toolsOpen,
            focusRequester = addressFocusRequester,
            onAddressChange = viewModel::onAddressChange,
            onSubmitAddress = viewModel::submitAddress,
            onToggleAddress = { viewModel.setAddressOpen(!state.addressOpen) },
            onBack = { webViews[state.selectedTabId]?.webView?.goBack() },
            onForward = { webViews[state.selectedTabId]?.webView?.goForward() },
            onReloadOrStop = {
                val holder = webViews[state.selectedTabId]
                if (selected?.isLoading == true) holder?.webView?.stopLoading() else holder?.webView?.reload()
            },
            onNewTab = { viewModel.openTab() },
            onNewPrivateTab = { viewModel.openTab(privateTab = true) },
            onToggleOverview = {
                if (state.canvasMode == CanvasMode.Overview) viewModel.focusSelected() else viewModel.showOverview()
            },
            onToggleTools = { toolsOpen = !toolsOpen },
            onToggleBookmark = viewModel::toggleBookmark,
            onOpenHistory = { viewModel.openLibrary(LibraryPane.History) },
            onOpenBookmarks = { viewModel.openLibrary(LibraryPane.Bookmarks) },
            onOpenDownloads = { viewModel.openLibrary(LibraryPane.Downloads) },
            onOpenEngine = { viewModel.openSidePanel(SidePanel.Engine) },
            onOpenSettings = { viewModel.openSidePanel(SidePanel.Settings) },
        )
        when (state.sidePanel) {
            SidePanel.Engine -> Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxHeight(0.82f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Navy),
            ) {
                EnginePanel(
                    settings = state.engineSettings,
                    extractSpec = state.extractSpec,
                    busy = state.engineBusy,
                    result = state.engineResult,
                    onSettingsChange = viewModel::updateEngineSettings,
                    onExtractSpecChange = viewModel::updateExtractSpec,
                    onRun = viewModel::runEngine,
                    onClose = viewModel::closeSidePanel,
                )
            }
            SidePanel.Settings -> Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxHeight(0.72f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Navy),
            ) {
                SettingsPanel(
                    modules = viewModel.registry.modules(),
                    onClose = viewModel::closeSidePanel,
                )
            }
            SidePanel.None -> Unit
        }
    }

    state.libraryPane?.let { pane ->
        ModalBottomSheet(
            onDismissRequest = viewModel::closeLibrary,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            LibraryDrawer(
                pane = pane,
                bookmarks = state.bookmarks,
                history = state.history,
                downloads = state.downloads,
                onOpenUrl = { url ->
                    viewModel.closeLibrary()
                    viewModel.navigate(state.selectedTabId, UrlResolver.resolve(url))
                },
                onClearHistory = viewModel::clearHistory,
                onClose = viewModel::closeLibrary,
            )
        }
    }
}
