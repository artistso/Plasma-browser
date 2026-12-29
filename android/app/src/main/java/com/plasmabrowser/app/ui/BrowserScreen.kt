package com.plasmabrowser.app.ui

import android.app.Activity
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebSettings
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plasmabrowser.app.browser.BrowserTab
import com.plasmabrowser.app.browser.BrowserViewModel
import com.plasmabrowser.app.browser.CanvasMode
import com.plasmabrowser.app.browser.LibraryPane
import com.plasmabrowser.app.browser.NavigationFailure
import com.plasmabrowser.app.browser.PlasmaWebView
import com.plasmabrowser.app.browser.ReadingFlow
import com.plasmabrowser.app.browser.SidePanel
import com.plasmabrowser.app.browser.UrlResolver
import com.plasmabrowser.app.google.GoogleHub
import com.plasmabrowser.app.ui.components.CanvasPucks
import com.plasmabrowser.app.ui.components.EnginePanel
import com.plasmabrowser.app.ui.components.FontPanel
import com.plasmabrowser.app.ui.components.ForgePanel
import com.plasmabrowser.app.ui.components.GooglePanel
import com.plasmabrowser.app.ui.components.LibraryDrawer
import com.plasmabrowser.app.ui.components.ReadAloudPanel
import com.plasmabrowser.app.ui.components.SettingsPanel
import com.plasmabrowser.app.ui.components.StudioPanel
import com.plasmabrowser.app.ui.components.ThemePanel
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette
import com.plasmabrowser.app.ui.theme.PlasmaPalettes
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    addressFocusRequester: FocusRequester,
    fullscreenContainer: FrameLayout?,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    state.engineConfirmation?.let { pending ->
        AlertDialog(
            onDismissRequest = viewModel::cancelEngineConfirmation,
            title = { Text("Send public page URL to engine?") },
            text = { Text("Action: ${pending.action.name}\n\nPage: ${pending.sourceUrl}\n\nEngine: ${pending.endpoint}\n\nOnly this URL will be sent, not the live page HTML, cookies or passwords. Blood Browser is experimental and unaudited. Continue only for public, non-sensitive pages.") },
            confirmButton = { TextButton(onClick = viewModel::confirmEngine) { Text("Send URL") } },
            dismissButton = { TextButton(onClick = viewModel::cancelEngineConfirmation) { Text("Cancel") } },
        )
    }
    val palette = LocalPlasmaPalette.current
    val context = LocalContext.current
    val webViews = remember { mutableStateMapOf<String, PlasmaWebView>() }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var toolsOpen by remember { mutableStateOf(false) }
    var fullscreenOwner by remember { mutableStateOf<String?>(null) }
    val defaultUa = remember(context) { WebSettings.getDefaultUserAgent(context) }

    fun releaseFullscreen(owner: String, notify: Boolean = false) {
        if (fullscreenOwner != owner) return
        val callback = customViewCallback
        customViewCallback = null
        fullscreenOwner = null
        fullscreenContainer?.removeAllViews()
        fullscreenContainer?.visibility = View.GONE
        if (notify) callback?.onCustomViewHidden()
    }

    fun holderFor(tab: BrowserTab, initialLoad: Boolean = true): PlasmaWebView {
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

                override fun onPageError(tabId: String, failure: NavigationFailure, canGoBack: Boolean, canGoForward: Boolean) {
                    viewModel.onPageError(tabId, failure, canGoBack, canGoForward)
                }

                override fun onRendererGone(holder: PlasmaWebView, failure: NavigationFailure) {
                    val id = holder.tabId
                    if (webViews[id] !== holder) return
                    webViews.remove(id)
                    releaseFullscreen(id)
                    viewModel.onPageError(id, failure, canGoBack = false, canGoForward = false)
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
                    viewModel.enqueueDownload(tab.id, url, userAgent, contentDisposition, mimeType)
                }

                override fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
                    fullscreenOwner?.let { releaseFullscreen(it, notify = true) }
                    fullscreenOwner = tab.id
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
                    releaseFullscreen(tab.id, notify = true)
                }

                override fun onCreateWindow(resultMsg: Message?): Boolean {
                    val message = resultMsg ?: return false
                    val transport = message.obj as? WebView.WebViewTransport ?: return false
                    val oldId = viewModel.uiState.value.selectedTabId
                    viewModel.openTab()
                    val newId = viewModel.uiState.value.selectedTabId
                    if (oldId == newId) return false
                    val createdTab = viewModel.uiState.value.tabs.firstOrNull { it.id == newId } ?: return false
                    val created = holderFor(createdTab).webView
                    transport.webView = created
                    message.sendToTarget()
                    return true
                }

                override fun onLongPressHit(tabId: String, type: Int, extra: String?) {
                    viewModel.onLongPressHit(tabId, type, extra)
                }
            }).also { created ->
                created.applyPrivate(tab.isPrivate)
                created.applyDesktopSite(tab.desktopSite, defaultUa)
                val look = viewModel.uiState.value
                created.applyLook(look.fontFace, look.fontZoom, PlasmaPalettes.byId(look.themeId), look.nerdType, look.circularRestyle)
                if (initialLoad) created.load(tab.url)
            }
        }
    }

    DisposableEffect(Unit) {
        viewModel.loadUrlHandler = { tabId, url ->
            val tab = viewModel.uiState.value.tabs.firstOrNull { it.id == tabId }
            if (tab != null) {
                val holder = holderFor(tab, initialLoad = false)
                holder.applyPrivate(tab.isPrivate)
                holder.applyDesktopSite(tab.desktopSite, defaultUa)
                val look = viewModel.uiState.value
                holder.applyLook(look.fontFace, look.fontZoom, PlasmaPalettes.byId(look.themeId), look.nerdType, look.circularRestyle)
                holder.load(url)
            }
        }
        viewModel.loadHtmlHandler = { tabId, html, base ->
            val tab = viewModel.uiState.value.tabs.firstOrNull { it.id == tabId }
            if (tab != null) holderFor(tab, initialLoad = false).loadHtml(html, base)
        }
        viewModel.evaluateJs = { tabId, script, callback ->
            webViews[tabId]?.webView?.evaluateJavascript(script, callback) ?: callback(null)
        }
        viewModel.pageTextProvider = { tabId ->
            suspendCancellableCoroutine { cont ->
                val holder = webViews[tabId]
                if (holder == null) {
                    cont.resume(null)
                } else {
                    holder.captureText { text ->
                        if (cont.isActive) cont.resume(text)
                    }
                }
            }
        }
        viewModel.snapshotProvider = { tabId -> webViews[tabId]?.captureSnapshot() }
        viewModel.highlightSentence = { tabId, sentence -> webViews[tabId]?.highlightSentence(sentence) }
        onDispose {
            viewModel.loadUrlHandler = null
            viewModel.loadHtmlHandler = null
            viewModel.evaluateJs = null
            viewModel.pageTextProvider = null
            viewModel.snapshotProvider = null
            viewModel.highlightSentence = null
            fullscreenOwner?.let { releaseFullscreen(it) }
            // The composition owns each native holder; it cannot outlive Activity recreation.
            val holders = webViews.values.toList()
            webViews.clear()
            holders.forEach { it.destroyWebView() }
            viewModel.persistWorkspace()
        }
    }

    LaunchedEffect(state.tabs.map { it.id }) {
        val liveTabs = viewModel.uiState.value.tabs
        val live = liveTabs.map { it.id }.toSet()
        webViews.keys.filterNot { it in live }.forEach { id ->
            releaseFullscreen(id)
            webViews.remove(id)?.destroyWebView()
        }
        // A failed renderer is not recreated by an unrelated Cell being opened or closed.
        liveTabs.filter { it.navigationFailure == null }.forEach { holderFor(it) }
    }

    // Only one focused document can have an opt-in preview. A hidden holder's
    // inactive token is a no-op: never inject into other (including private) tabs.
    LaunchedEffect(state.selectedTabId, state.canvasMode, state.studioActive) {
        webViews.forEach { (id, holder) ->
            if (id != state.selectedTabId || state.canvasMode != CanvasMode.Focus || state.studioActive) {
                holder.leaveReadingFlow()
            }
        }
    }

    LaunchedEffect(state.fontFace, state.fontZoom, state.themeId, state.nerdType, state.circularRestyle, state.tabs.map { it.id }) {
        val theme = PlasmaPalettes.byId(state.themeId)
        webViews.values.forEach { it.applyLook(state.fontFace, state.fontZoom, theme, state.nerdType, state.circularRestyle) }
    }

    LaunchedEffect(state.statusMessage) {
        if (state.statusMessage != null) {
            delay(2400)
            viewModel.consumeStatus()
        }
    }

    LaunchedEffect(state.addressOpen) {
        if (state.addressOpen) {
            addressFocusRequester.requestFocus()
        }
    }

    val selected = state.selectedTab
    val dropTarget = remember {
        object : DragAndDropTarget {
            override fun onDrop(event: DragAndDropEvent): Boolean {
                val clip = event.toAndroidDragEvent().clipData ?: return false
                val text = clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                viewModel.dropExternal(text)
                return text.isNotBlank()
            }
        }
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.cytoplasm)
            .dragAndDropTarget(
                shouldStartDragAndDrop = { true },
                target = dropTarget,
            ),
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
            edges = state.edges,
            stickies = state.stickies,
            strokes = state.strokes,
            snapshots = state.snapshots,
            studioActive = state.studioActive,
            fingerDraw = state.fingerDraw,
            annotateCells = state.annotateCells,
            studioBrush = state.studioBrush,
            brushColor = Color(state.brushColor),
            brushSize = state.brushSize,
            connectingFromId = state.connectingFromId,
            viewportWidth = state.viewportWidth,
            viewportHeight = state.viewportHeight,
            holderFor = { tab ->
                val holder = holderFor(tab)
                (holder.parent as? ViewGroup)?.removeView(holder)
                holder
            },
            onSelectTab = viewModel::selectTab,
            onFocusTab = viewModel::focusTab,
            onCloseTab = viewModel::closeTab,
            onRetryTab = viewModel::retryPage,
            onMoveTab = viewModel::moveTab,
            onResizeTab = viewModel::resizeTab,
            onToggleMembrane = viewModel::toggleMembrane,
            onCycleCategory = viewModel::cycleCategory,
            onBeginConnect = viewModel::beginConnect,
            onCompleteConnect = viewModel::completeConnect,
            onToggleTabPin = viewModel::toggleTabPin,
            onSettleTabDrag = viewModel::settleTabDrag,
            layers = state.layers,
            onionSkin = state.onionSkin,
            timelines = state.timelines,
            onPan = viewModel::panCamera,
            onZoom = viewModel::zoomCamera,
            onRotate = viewModel::rotateCamera,
            onGestureSettled = viewModel::onGestureSettled,
            onStroke = viewModel::addStroke,
            onEraseAt = viewModel::eraseAt,
            onUndo = viewModel::undoStroke,
            onRedo = viewModel::redoStroke,
        )
        CanvasPucks(
            tab = selected,
            tabCount = state.tabs.size,
            canvasMode = state.canvasMode,
            addressOpen = state.addressOpen,
            addressText = state.addressText,
            bookmarked = viewModel.isBookmarked(),
            toolsOpen = toolsOpen,
            studioActive = state.studioActive,
            fingerDraw = state.fingerDraw,
            fontZoom = state.fontZoom,
            drawingSwatches = palette.copic,
            brushColor = Color(state.brushColor),
            statusMessage = state.statusMessage,
            customPucks = state.customPucks,
            frames = state.frames,
            tabs = state.tabs,
            camera = state.camera,
            viewportWidth = state.viewportWidth,
            viewportHeight = state.viewportHeight,
            focusRequester = addressFocusRequester,
            onAddressChange = viewModel::onAddressChange,
            onSubmitAddress = viewModel::submitAddress,
            onToggleAddress = { viewModel.setAddressOpen(!state.addressOpen) },
            onBack = { webViews[state.selectedTabId]?.webView?.goBack() },
            onForward = { webViews[state.selectedTabId]?.webView?.goForward() },
            onReloadOrStop = {
                val holder = webViews[state.selectedTabId]
                if (selected?.isLoading == true) holder?.webView?.stopLoading() else if (selected?.navigationFailure != null) viewModel.retryPage(state.selectedTabId)
                else holder?.reload()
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
            onOpenStudio = {
                viewModel.setStudioActive(true)
                viewModel.openSidePanel(SidePanel.Studio)
            },
            onOpenFont = { viewModel.openSidePanel(SidePanel.Font) },
            onOpenReadAloud = { viewModel.openSidePanel(SidePanel.ReadAloud) },
            onOpenGoogle = { viewModel.openSidePanel(SidePanel.Google) },
            onOpenForge = { viewModel.openSidePanel(SidePanel.Forge) },
            onOpenTheme = { viewModel.openSidePanel(SidePanel.Theme) },
            onBrushColor = viewModel::setBrushColor,
            onToggleFingerDraw = viewModel::toggleFingerDraw,
            onCycleCategory = { selected?.id?.let(viewModel::cycleCategory) },
            onRunCustomPuck = { viewModel.runCustomPuck(it) },
            onTeleport = viewModel::teleportTo,
            onFontNudge = viewModel::nudgeFontZoom,
            hudOrbs = state.hudOrbs,
            layers = state.layers,
            layersOpen = state.layersOpen,
            circularRestyle = state.circularRestyle,
            onionSkin = state.onionSkin,
            desktopSite = selected?.desktopSite == true,
            timeline = state.timelines[state.selectedTabId],
            onMoveHud = viewModel::moveHud,
            onHudSettled = viewModel::persistHud,
            onScaleHud = viewModel::scaleHud,
            onToggleHudPin = viewModel::toggleHudPin,
            onToggleDesktop = viewModel::toggleDesktopSite,
            onGoHome = viewModel::goHome,
            onFind = { viewModel.findInPage(state.addressText.ifBlank { selected?.title.orEmpty() }) },
            onToggleRestyle = viewModel::toggleCircularRestyle,
            onToggleOnion = viewModel::toggleOnionSkin,
            onToggleLayersOpen = { viewModel.setLayersOpen(!state.layersOpen) },
            onToggleLayer = viewModel::toggleLayer,
            onReorderLayer = viewModel::reorderLayer,
            onScrubTimeline = viewModel::scrubTimeline,
            onStop = { webViews[state.selectedTabId]?.webView?.stopLoading() },
            onToggleAnnotate = viewModel::toggleAnnotateCells,
            dockExpanded = state.dockExpanded,
            onToggleDock = viewModel::toggleDock,
            onResetRotation = viewModel::resetCanvasRotation,
        )
        if (state.sidePanel != SidePanel.None) {
            val compactFont = state.sidePanel == SidePanel.Font
            val shape = RoundedCornerShape(if (compactFont) 32.dp else 72.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .widthIn(max = 420.dp)
                    .then(if (compactFont) Modifier.heightIn(max = minOf(maxHeight * 0.82f, 460.dp)) else Modifier.fillMaxHeight(0.82f))
                    .clip(shape)
                    .background(if (compactFont) palette.navy.copy(alpha = 1f) else palette.navy.copy(alpha = 0.90f))
                    .border(1.dp, palette.accent.copy(alpha = 0.34f), shape)
                    .padding(horizontal = if (compactFont) 12.dp else 14.dp, vertical = if (compactFont) 12.dp else 25.dp),
            ) {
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
                        themeLabel = palette.label,
                        nerdType = state.nerdType,
                        circularRestyle = state.circularRestyle,
                        onionSkin = state.onionSkin,
                        desktopSite = selected?.desktopSite == true,
                        onToggleRestyle = viewModel::toggleCircularRestyle,
                        readingFlowAvailable = state.canvasMode == CanvasMode.Focus && !state.studioActive &&
                            selected?.let { !it.isPrivate && !it.isLoading && it.navigationFailure == null && ReadingFlow.allowsUrl(it.url) } == true,
                        onEnterReadingFlow = {
                            val current = viewModel.uiState.value
                            val tab = current.selectedTab
                            val holder = tab?.let { webViews[it.id] }
                            if (tab != null && holder != null && !tab.isPrivate && !tab.isLoading &&
                                tab.navigationFailure == null && current.canvasMode == CanvasMode.Focus && !current.studioActive) {
                                viewModel.closeSidePanel()
                                holder.enterReadingFlow(tab.url) { applied ->
                                    if (viewModel.uiState.value.selectedTabId == tab.id) {
                                        viewModel.setReadingFlowStatus(applied)
                                    }
                                }
                            }
                        },
                        onExitReadingFlow = {
                            val tab = viewModel.uiState.value.selectedTab
                            if (tab != null && !tab.isPrivate) {
                                webViews[tab.id]?.leaveReadingFlow()
                                viewModel.closeSidePanel()
                            }
                        },
                        onToggleOnion = viewModel::toggleOnionSkin,
                        onToggleDesktop = viewModel::toggleDesktopSite,
                        defaultCircular = state.defaultCircular,
                        canvasRotation = state.camera.rotationDeg,
                        onToggleDefaultCircular = viewModel::toggleDefaultCircular,
                        onResetRotation = viewModel::resetCanvasRotation,
                        onClose = viewModel::closeSidePanel,
                    )
                    SidePanel.Studio -> StudioPanel(
                        brush = state.studioBrush,
                        brushSize = state.brushSize,
                        fingerDraw = state.fingerDraw,
                        annotateCells = state.annotateCells,
                        swatches = palette.copic,
                        onBrush = viewModel::setBrush,
                        onColor = viewModel::setBrushColor,
                        onSize = viewModel::setBrushSize,
                        onToggleFingerDraw = viewModel::toggleFingerDraw,
                        onToggleAnnotate = viewModel::toggleAnnotateCells,
                        onUndo = viewModel::undoStroke,
                        onRedo = viewModel::redoStroke,
                        onClose = {
                            viewModel.setStudioActive(false)
                            viewModel.closeSidePanel()
                        },
                    )
                    SidePanel.Font -> FontPanel(
                        face = state.fontFace,
                        zoom = state.fontZoom,
                        nerdType = state.nerdType,
                        onFace = viewModel::setFontFace,
                        onZoom = viewModel::setFontZoom,
                        onToggleNerdType = viewModel::toggleNerdType,
                        onClose = viewModel::closeSidePanel,
                    )
                    SidePanel.Theme -> ThemePanel(
                        themeId = state.themeId,
                        palettes = PlasmaPalettes.all,
                        onTheme = viewModel::setTheme,
                        onClose = viewModel::closeSidePanel,
                    )
                    SidePanel.ReadAloud -> ReadAloudPanel(
                        speaking = state.speakingTabId != null,
                        onStart = { viewModel.startReadAloud() },
                        onStop = viewModel::stopReadAloud,
                        onSpeed = viewModel::setSpeechSpeed,
                        onPitch = viewModel::setSpeechPitch,
                        onClose = viewModel::closeSidePanel,
                    )
                    SidePanel.Google -> GooglePanel(
                        status = state.googleStatus,
                        onOpenService = viewModel::openGoogleService,
                        onSignIn = { (context as? Activity)?.let(viewModel::googleSignIn) },
                        onAuthTab = { GoogleHub.openAuthTab(context, "https://accounts.google.com") },
                        onClose = viewModel::closeSidePanel,
                    )
                    SidePanel.Forge -> ForgePanel(
                        onSave = viewModel::saveCustomPuck,
                        onClose = viewModel::closeSidePanel,
                    )
                    SidePanel.None -> Unit
                }
            }
        }
        if (state.libraryPane != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxHeight(0.82f)
                    .clip(RoundedCornerShape(72.dp))
                    .background(palette.navy.copy(alpha = 0.90f))
                    .border(1.dp, palette.accent.copy(alpha = 0.34f), RoundedCornerShape(72.dp))
                    .padding(horizontal = 14.dp, vertical = 25.dp),
            ) {
                LibraryDrawer(
                    pane = state.libraryPane!!,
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
}
