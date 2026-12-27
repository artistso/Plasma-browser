package com.plasmabrowser.app.ui

import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plasmabrowser.app.browser.BrowserTab
import com.plasmabrowser.app.browser.BrowserViewModel
import com.plasmabrowser.app.browser.LibraryPane
import com.plasmabrowser.app.browser.PlasmaWebView
import com.plasmabrowser.app.browser.SidePanel
import com.plasmabrowser.app.browser.UrlResolver
import com.plasmabrowser.app.ui.components.AddressBar
import com.plasmabrowser.app.ui.components.EnginePanel
import com.plasmabrowser.app.ui.components.LibraryDrawer
import com.plasmabrowser.app.ui.components.SettingsPanel
import com.plasmabrowser.app.ui.components.TabStrip
import com.plasmabrowser.app.ui.theme.Obsidian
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

    val selected = state.selectedTab
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian),
    ) {
        TabStrip(
            tabs = state.tabs,
            selectedTabId = state.selectedTabId,
            onSelect = viewModel::selectTab,
            onClose = viewModel::closeTab,
            onNewTab = { viewModel.openTab() },
            onNewPrivateTab = { viewModel.openTab(privateTab = true) },
        )
        AddressBar(
            tab = selected,
            addressText = state.addressText,
            bookmarked = viewModel.isBookmarked(),
            focusRequester = addressFocusRequester,
            onAddressChange = viewModel::onAddressChange,
            onSubmit = viewModel::submitAddress,
            onBack = { webViews[state.selectedTabId]?.webView?.goBack() },
            onForward = { webViews[state.selectedTabId]?.webView?.goForward() },
            onReloadOrStop = {
                val holder = webViews[state.selectedTabId]
                if (selected?.isLoading == true) holder?.webView?.stopLoading() else holder?.webView?.reload()
            },
            onToggleDesktop = viewModel::toggleDesktopSite,
            onToggleBookmark = viewModel::toggleBookmark,
            onOpenHistory = { viewModel.openLibrary(LibraryPane.History) },
            onOpenBookmarks = { viewModel.openLibrary(LibraryPane.Bookmarks) },
            onOpenDownloads = { viewModel.openLibrary(LibraryPane.Downloads) },
            onOpenEngine = { viewModel.openSidePanel(SidePanel.Engine) },
            onOpenSettings = { viewModel.openSidePanel(SidePanel.Settings) },
        )
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { FrameLayout(it) },
                    update = { container ->
                        val tab = state.selectedTab ?: return@AndroidView
                        val holder = holderFor(tab)
                        holder.applyDesktopSite(tab.desktopSite, defaultUa)
                        if (holder.parent !== container) {
                            (holder.parent as? ViewGroup)?.removeView(holder)
                            container.removeAllViews()
                            container.addView(
                                holder,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    },
                )
            }
            when (state.sidePanel) {
                SidePanel.Engine -> EnginePanel(
                    settings = state.engineSettings,
                    extractSpec = state.extractSpec,
                    busy = state.engineBusy,
                    result = state.engineResult,
                    onSettingsChange = viewModel::updateEngineSettings,
                    onExtractSpecChange = viewModel::updateExtractSpec,
                    onRun = viewModel::runEngine,
                    onClose = viewModel::closeSidePanel,
                )
                SidePanel.Settings -> SettingsPanel(
                    modules = viewModel.registry.modules(),
                    onClose = viewModel::closeSidePanel,
                )
                SidePanel.None -> Unit
            }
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
