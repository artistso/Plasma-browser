package com.plasmabrowser.app.browser

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import android.webkit.WebView
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.plasmabrowser.app.audio.ReadAloudController
import com.plasmabrowser.app.canvas.CameraState
import com.plasmabrowser.app.canvas.CanvasMath
import com.plasmabrowser.app.canvas.OrbScaleMath
import com.plasmabrowser.app.canvas.TabFrame
import com.plasmabrowser.app.data.JsonStore
import com.plasmabrowser.app.hud.HudLayout
import com.plasmabrowser.app.hud.HudOrbId
import com.plasmabrowser.app.hud.HudOrbState
import com.plasmabrowser.app.engine.EngineAction
import com.plasmabrowser.app.engine.EngineConfirmation
import com.plasmabrowser.app.engine.EngineSecurity
import com.plasmabrowser.app.engine.EngineResult
import com.plasmabrowser.app.engine.EngineSettings
import com.plasmabrowser.app.engine.PlasmaEngineClient
import com.plasmabrowser.app.google.GoogleHub
import com.plasmabrowser.app.modules.AutomationHost
import com.plasmabrowser.app.modules.AutomationRequest
import com.plasmabrowser.app.modules.NetworkEvent
import com.plasmabrowser.app.modules.NetworkHost
import com.plasmabrowser.app.modules.PageContext
import com.plasmabrowser.app.modules.PageHost
import com.plasmabrowser.app.modules.PlasmaModuleRegistry
import com.plasmabrowser.app.modules.TabHost
import com.plasmabrowser.app.modules.TabSnapshot
import com.plasmabrowser.app.modules.registerBuiltinModules
import com.plasmabrowser.app.studio.StrokeStyle
import com.plasmabrowser.app.ui.theme.PlasmaPalettes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.hypot

data class BrowserUiState(
    val tabs: List<BrowserTab> = emptyList(),
    val selectedTabId: String = "",
    val addressText: String = "",
    val bookmarks: List<Bookmark> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val downloads: List<DownloadItem> = emptyList(),
    val libraryPane: LibraryPane? = null,
    val sidePanel: SidePanel = SidePanel.None,
    val engineSettings: EngineSettings = EngineSettings(),
    val engineBusy: Boolean = false,
    val engineConfirmation: EngineConfirmation? = null,
    val engineResult: EngineResult? = null,
    val extractSpec: String = """{"title":"h1"}""",
    val findVisible: Boolean = false,
    val statusMessage: String? = null,
    val frames: List<TabFrame> = emptyList(),
    val camera: CameraState = CameraState(),
    val canvasMode: CanvasMode = CanvasMode.Focus,
    val addressOpen: Boolean = false,
    val viewportWidth: Float = 1280f,
    val viewportHeight: Float = 800f,
    val edges: List<SynapseEdge> = emptyList(),
    val stickies: List<StickyNode> = emptyList(),
    val strokes: List<WorldStroke> = emptyList(),
    val customPucks: List<CustomPuck> = emptyList(),
    val studioActive: Boolean = false,
    val fingerDraw: Boolean = false,
    val annotateCells: Boolean = false,
    val studioBrush: StudioBrush = StudioBrush.PressurePen,
    val brushColor: Long = 0xFF00A3E0,
    val brushSize: Float = 8f,
    val fontFace: FontFace = FontFace.SANS,
    val fontZoom: Int = 100,
    val themeId: String = PlasmaPalettes.CHRONO.id,
    val nerdType: Boolean = true,
    val connectingFromId: String? = null,
    val speakingTabId: String? = null,
    val readQueue: List<String> = emptyList(),
    val snapshots: Map<String, Bitmap> = emptyMap(),
    val googleStatus: String? = null,
    val hudOrbs: List<HudOrbState> = emptyList(),
    val layers: List<CanvasLayerState> = CanvasLayers.defaults(),
    val circularRestyle: Boolean = false,
    val onionSkin: Boolean = true,
    val timelines: Map<String, HistoryTimelineState> = emptyMap(),
    val layersOpen: Boolean = false,
    val findQuery: String = "",
    val defaultCircular: Boolean = true,
    val dockExpanded: Boolean = false,
) {
    val selectedTab: BrowserTab?
        get() = tabs.firstOrNull { it.id == selectedTabId }
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val store = JsonStore(application)
    private val readAloud = ReadAloudController(application)
    private val undoStrokes = ArrayDeque<List<WorldStroke>>()
    private val redoStrokes = ArrayDeque<List<WorldStroke>>()

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState

    lateinit var registry: PlasmaModuleRegistry
        private set

    var pageTextProvider: (suspend (String) -> String?)? = null
    var evaluateJs: ((String, String, (String?) -> Unit) -> Unit)? = null
    var loadUrlHandler: ((String, String) -> Unit)? = null
    var loadHtmlHandler: ((String, String, String) -> Unit)? = null
    var snapshotProvider: ((String) -> Bitmap?)? = null
    var highlightSentence: ((String, String) -> Unit)? = null

    init {
        val bookmarks = store.loadBookmarks()
        val history = store.loadHistory()
        val downloads = store.loadDownloads()
        val engine = store.loadEngineSettings()
        val workspace = store.loadWorkspace()
        val pucks = store.loadCustomPucks()
        val themeId = store.loadThemeId()
        val nerdType = store.loadNerdType()
        val brushColor = StrokeStyle.normalize(store.loadBrushColor())
        val hud = HudLayout.mergeSaved(HudLayout.defaults(1280f, 800f), store.loadHud().ifEmpty { workspace.hud })
        val layers = CanvasLayers.mergeSaved(store.loadLayers().ifEmpty { workspace.layers })
        val circularRestyle = store.loadCircularRestyle() || workspace.circularRestyle
        val onionSkin = store.loadOnionSkin()
        val restored = restoreWorkspace(workspace)
        val first = restored?.first ?: newTabModel(privateTab = false)
        val firstFrame = restored?.frames ?: listOf(CanvasMath.nextFrame(emptyList(), first.id))
        val tabs = restored?.tabs ?: listOf(first)
        _uiState.value = BrowserUiState(
            tabs = tabs,
            selectedTabId = tabs.first().id,
            addressText = "",
            bookmarks = bookmarks,
            history = history,
            downloads = downloads,
            engineSettings = engine,
            frames = firstFrame,
            edges = workspace.edges,
            stickies = workspace.stickies,
            strokes = workspace.strokes,
            customPucks = pucks.ifEmpty { workspace.pucks },
            themeId = themeId,
            nerdType = nerdType,
            brushColor = brushColor,
            hudOrbs = hud,
            layers = layers,
            circularRestyle = circularRestyle,
            onionSkin = onionSkin,
            timelines = tabs.associate { it.id to HistoryTimeline.record(HistoryTimelineState(onionEnabled = onionSkin), it.url, it.title) },
            defaultCircular = true,
            dockExpanded = store.loadDockExpanded(),
            camera = CameraState(rotationDeg = store.loadCanvasRotation()),
        )
        registry = PlasmaModuleRegistry(
            tabs = object : TabHost {
                override fun currentTab(): TabSnapshot? = selectedSnapshot()
                override fun tabs(): List<TabSnapshot> = _uiState.value.tabs.filterNot { it.isPrivate }.map { it.snapshot() }
                override fun openTab(url: String, privateTab: Boolean) {
                    this@BrowserViewModel.openTab(url, privateTab)
                }
                override fun closeTab(tabId: String) {
                    this@BrowserViewModel.closeTab(tabId)
                }
                override fun selectTab(tabId: String) {
                    this@BrowserViewModel.selectTab(tabId)
                }
            },
            page = object : PageHost {
                override fun currentPage(): PageContext? {
                    val tab = _uiState.value.selectedTab ?: return null
                    if (tab.isPrivate) return null
                    return PageContext(tab.id, tab.url, tab.title, false)
                }

                override fun evaluate(tabId: String, script: String, callback: (String?) -> Unit) {
                    if (!PrivacyPolicy.canExport(_uiState.value.tabs.firstOrNull { it.id == tabId })) callback(null)
                    else evaluateJs?.invoke(tabId, script, callback) ?: callback(null)
                }

                override fun loadUrl(tabId: String, url: String) {
                    val tab = _uiState.value.tabs.firstOrNull { it.id == tabId }
                    if (!PrivacyPolicy.canModuleNavigate(tab, url)) return
                    loadUrlHandler?.invoke(tabId, url)
                }
            },
            network = object : NetworkHost {
                override fun observe(listener: (NetworkEvent) -> Unit) {
                    registry.addNetworkListener(listener)
                }
            },
            automation = object : AutomationHost {
                override fun run(request: AutomationRequest) {
                    registry.dispatchAutomation(request)
                }
            },
        )
        registerBuiltinModules(registry)
        tabs.forEach { registry.dispatchTabOpened(it.snapshot()) }
        registry.dispatchTabSelected(tabs.first().snapshot())
        readAloud.onSentence = { index ->
            val tabId = _uiState.value.speakingTabId
            val sentence = currentSentences.getOrNull(index)
            if (tabId != null && sentence != null) {
                highlightSentence?.invoke(tabId, sentence)
            }
        }
        readAloud.onDone = { advanceReadQueue() }
    }

    private var currentSentences: List<String> = emptyList()

    fun onAddressChange(value: String) {
        _uiState.update { it.copy(addressText = value) }
    }

    fun submitAddress() {
        val tab = _uiState.value.selectedTab ?: return
        val resolved = UrlResolver.resolve(_uiState.value.addressText)
        navigate(tab.id, resolved)
        _uiState.update { it.copy(addressOpen = false) }
    }

    fun setAddressOpen(open: Boolean) {
        _uiState.update { it.copy(addressOpen = open) }
    }

    fun setViewport(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        val current = _uiState.value
        if (current.viewportWidth == width && current.viewportHeight == height) return
        _uiState.update {
            it.copy(
                viewportWidth = width,
                viewportHeight = height,
                camera = it.camera.withPivot(width, height),
            )
        }
        if (current.camera == CameraState() && current.frames.isNotEmpty()) {
            focusSelected()
        }
        if (store.loadHud().isEmpty() && current.hudOrbs.all { !it.pinned }) {
            _uiState.update { it.copy(hudOrbs = HudLayout.mergeSaved(HudLayout.defaults(width, height), it.hudOrbs)) }
        }
    }

    fun setCamera(camera: CameraState) {
        _uiState.update { it.copy(camera = camera.clamped()) }
    }

    fun panCamera(screenDx: Float, screenDy: Float) {
        _uiState.update { it.copy(camera = it.camera.panBy(screenDx, screenDy)) }
    }

    fun zoomCamera(screenX: Float, screenY: Float, factor: Float) {
        _uiState.update { state ->
            state.copy(camera = state.camera.zoomAround(screenX, screenY, state.camera.scale * factor))
        }
    }

    fun rotateCamera(deltaDeg: Float) {
        if (!deltaDeg.isFinite() || deltaDeg == 0f) return
        _uiState.update { it.copy(camera = it.camera.rotateBy(deltaDeg)) }
    }

    fun resetCanvasRotation() {
        _uiState.update { it.copy(camera = it.camera.resetRotation(), statusMessage = "Canvas upright") }
        persistWorkspace()
    }

    fun onGestureSettled() {
        _uiState.value.tabs.filterNot { it.isPrivate }.takeLast(8).forEach { tab ->
            snapshotProvider?.invoke(tab.id)?.let { bitmap -> rememberSnapshot(tab.id, bitmap) }
        }
        persistWorkspace()
    }

    fun teleportTo(worldX: Double, worldY: Double) {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                camera = CanvasMath.teleport(worldX, worldY, state.viewportWidth, state.viewportHeight, state.camera.scale)
                    .copy(rotationDeg = state.camera.rotationDeg),
            )
        }
    }

    fun moveTab(tabId: String, worldDx: Double, worldDy: Double) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (tab.pinned) return
        _uiState.update { state ->
            state.copy(
                frames = state.frames.map { if (it.tabId == tabId) it.movedBy(worldDx, worldDy) else it },
                timelines = state.timelines + (tabId to HistoryTimeline.beginDrag(state.timelines[tabId] ?: HistoryTimelineState(), tabId)),
            )
        }
    }

    fun resizeTab(tabId: String, worldDw: Double, worldDh: Double) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        val circular = true
        _uiState.update { state ->
            state.copy(frames = state.frames.map { if (it.tabId == tabId) it.scaledFromSouth(worldDw, worldDh, circular) else it })
        }
    }

    fun scaleTab(tabId: String, scale: Float) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        _uiState.update { state ->
            state.copy(
                frames = state.frames.map { frame ->
                    if (frame.tabId == tabId) OrbScaleMath.scaleAroundCenter(frame.asRoundCell(), scale, true) else frame
                },
            )
        }
    }

    fun toggleTabPin(tabId: String) {
        updateTab(tabId) { it.copy(pinned = !it.pinned) }
        persistWorkspace()
    }

    fun settleTabDrag(tabId: String) {
        _uiState.update { state ->
            val timeline = state.timelines[tabId] ?: return@update state
            state.copy(timelines = state.timelines + (tabId to HistoryTimeline.endDrag(timeline)))
        }
        persistWorkspace()
    }

    fun showOverview() {
        _uiState.update { state ->
            state.copy(
                canvasMode = CanvasMode.Overview,
                camera = CanvasMath.fitAll(state.frames, state.viewportWidth, state.viewportHeight)
                    .copy(rotationDeg = state.camera.rotationDeg),
            )
        }
    }

    fun focusSelected() {
        val state = _uiState.value
        val frame = state.frames.firstOrNull { it.tabId == state.selectedTabId } ?: return
        _uiState.update {
            it.copy(
                canvasMode = CanvasMode.Focus,
                camera = CanvasMath.focusFrame(frame, state.viewportWidth, state.viewportHeight)
                    .copy(rotationDeg = state.camera.rotationDeg),
            )
        }
    }

    fun focusTab(tabId: String) {
        selectTab(tabId)
        val state = _uiState.value
        val frame = state.frames.firstOrNull { it.tabId == tabId } ?: return
        _uiState.update {
            it.copy(
                canvasMode = CanvasMode.Focus,
                camera = CanvasMath.focusFrame(frame, state.viewportWidth, state.viewportHeight)
                    .copy(rotationDeg = state.camera.rotationDeg),
            )
        }
    }

    fun navigate(tabId: String, url: String) {
        updateTab(tabId) {
            it.copy(
                url = url,
                isLoading = true,
                progress = 8,
                navigationFailure = null,
                category = CellCategory.fromUrl(url, it.speaking),
            )
        }
        if (tabId == _uiState.value.selectedTabId) {
            _uiState.update { it.copy(addressText = if (UrlResolver.isHome(url)) "" else url) }
        }
        loadUrlHandler?.invoke(tabId, url)
        registry.dispatchNetwork(NetworkEvent(tabId, url))
    }

    fun openTab(url: String = UrlResolver.HOME_URL, privateTab: Boolean = false) {
        spawnCell(url, privateTab, parentId = null)
    }

    fun openChildCell(url: String, parentId: String) {
        val parent = _uiState.value.tabs.firstOrNull { it.id == parentId } ?: return
        spawnCell(url, privateTab = parent.isPrivate, parentId = parentId)
    }

    fun closeTab(tabId: String) {
        val current = _uiState.value
        val closing = current.tabs.firstOrNull { it.id == tabId } ?: return
        val remaining = current.tabs.filterNot { it.id == tabId }
        val createdFallback = remaining.isEmpty()
        val nextTabs = remaining.ifEmpty { listOf(newTabModel(privateTab = false)) }
        val nextSelected = when {
            current.selectedTabId != tabId -> current.selectedTabId
            else -> nextTabs.last().id
        }
        val selected = nextTabs.first { it.id == nextSelected }
        _uiState.update {
            val frames = if (createdFallback) {
                listOf(CanvasMath.nextFrame(emptyList(), selected.id))
            } else {
                it.frames.filterNot { frame -> frame.tabId == tabId }
            }
            it.copy(
                tabs = nextTabs,
                selectedTabId = nextSelected,
                addressText = if (UrlResolver.isHome(selected.url)) "" else selected.url,
                frames = frames,
                edges = it.edges.filterNot { edge -> edge.fromId == tabId || edge.toId == tabId },
                snapshots = it.snapshots - tabId,
            )
        }
        registry.dispatchTabClosed(closing.snapshot())
        registry.dispatchTabSelected(selected.snapshot())
        persistWorkspace()
    }

    fun selectTab(tabId: String) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        _uiState.update {
            it.copy(
                selectedTabId = tabId,
                addressText = if (UrlResolver.isHome(tab.url)) "" else tab.url,
            )
        }
        registry.dispatchTabSelected(tab.snapshot())
        if (_uiState.value.canvasMode == CanvasMode.Focus) {
            focusSelected()
        }
    }

    fun cycleCategory(tabId: String) {
        updateTab(tabId) { it.copy(category = it.category.next()) }
        persistWorkspace()
    }

    fun toggleMembrane(tabId: String) {
        // Membrane geometry is always circular. Double-tapping focuses the reader instead.
        selectTab(tabId)
        focusSelected()
    }

    fun onPageStarted(tabId: String, url: String) {
        updateTab(tabId) {
            it.copy(url = url, isLoading = true, progress = 12, navigationFailure = null, category = CellCategory.fromUrl(url, it.speaking))
        }
        if (tabId == _uiState.value.selectedTabId) {
            _uiState.update { it.copy(addressText = if (UrlResolver.isHome(url)) "" else url) }
        }
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (!tab.isPrivate) registry.dispatchPageStarted(PageContext(tabId, url, tab.title, false))
    }

    fun onPageFinished(tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) {
        val safeTitle = title.ifBlank { UrlResolver.displayHost(url) }
        updateTab(tabId) {
            it.copy(
                url = url,
                title = safeTitle,
                navigationFailure = null,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                category = if (it.category == CellCategory.CUSTOM_STUDIO) it.category else CellCategory.fromUrl(url, it.speaking),
            )
        }
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (!tab.isPrivate && !UrlResolver.isHome(url) && url.startsWith("http")) {
            val entry = HistoryEntry(url = url, title = safeTitle)
            val history = listOf(entry) + _uiState.value.history.filterNot { it.url == url }
            _uiState.update { it.copy(history = history.take(500)) }
            store.saveHistory(_uiState.value.history)
        }
        if (!tab.isPrivate) {
            snapshotProvider?.invoke(tabId)?.let { bitmap -> rememberSnapshot(tabId, bitmap) }
            _uiState.update { state ->
                val prior = state.timelines[tabId] ?: HistoryTimelineState(onionEnabled = state.onionSkin)
                state.copy(timelines = state.timelines + (tabId to HistoryTimeline.record(prior, url, safeTitle)))
            }
        }
        applyCircularRestyle(tabId)
        // Synapses are visual links. A navigation must never silently export page data.
        if (!tab.isPrivate) registry.dispatchPageFinished(PageContext(tabId, url, safeTitle, false))
        persistWorkspace()
    }

    fun onPageError(tabId: String, failure: NavigationFailure, canGoBack: Boolean, canGoForward: Boolean) {
        // A failed load must not be recorded as a visited page or dispatched as a successful
        // page finish. Remove snapshots from the previous document so overview is truthful.
        updateTab(tabId) {
            it.copy(url = failure.url, title = "Couldn't load Cell",
                isLoading = false, progress = 0, navigationFailure = failure,
                canGoBack = canGoBack, canGoForward = canGoForward)
        }
        _uiState.update { state ->
            state.copy(snapshots = state.snapshots - tabId,
                addressText = if (state.selectedTabId == tabId) failure.url else state.addressText)
        }
        persistWorkspace()
    }

    fun retryPage(tabId: String) {
        val failure = _uiState.value.tabs.firstOrNull { it.id == tabId }?.navigationFailure ?: return
        if (failure.canRetry) navigate(tabId, failure.url)
    }

    fun onProgress(tabId: String, progress: Int) {
        updateTab(tabId) { if (it.navigationFailure != null) it else it.copy(progress = progress, isLoading = progress < 100) }
    }

    fun onTitle(tabId: String, title: String) {
        if (title.isBlank()) return
        updateTab(tabId) { if (it.navigationFailure != null) it else it.copy(title = title) }
    }

    fun toggleDesktopSite() {
        val tab = _uiState.value.selectedTab ?: return
        updateTab(tab.id) { it.copy(desktopSite = !it.desktopSite) }
        loadUrlHandler?.invoke(tab.id, tab.url)
    }

    fun toggleBookmark() {
        val tab = _uiState.value.selectedTab ?: return
        if (UrlResolver.isHome(tab.url) || tab.isPrivate) return
        val existing = _uiState.value.bookmarks.any { it.url == tab.url }
        val bookmarks = if (existing) {
            _uiState.value.bookmarks.filterNot { it.url == tab.url }
        } else {
            listOf(Bookmark(tab.url, tab.title)) + _uiState.value.bookmarks
        }
        _uiState.update { it.copy(bookmarks = bookmarks) }
        store.saveBookmarks(bookmarks)
    }

    fun isBookmarked(): Boolean {
        val url = _uiState.value.selectedTab?.url ?: return false
        return _uiState.value.bookmarks.any { it.url == url }
    }

    fun openLibrary(pane: LibraryPane) {
        _uiState.update { it.copy(libraryPane = pane, sidePanel = SidePanel.None) }
    }

    fun closeLibrary() {
        _uiState.update { it.copy(libraryPane = null) }
    }

    fun openSidePanel(panel: SidePanel) {
        _uiState.update { it.copy(sidePanel = panel, libraryPane = null) }
    }

    fun closeSidePanel() {
        _uiState.update { it.copy(sidePanel = SidePanel.None) }
    }

    fun updateEngineSettings(settings: EngineSettings): Boolean {
        if (_uiState.value.engineBusy) return false
        try {
            settings.baseUrl()
        } catch (error: IllegalArgumentException) {
            _uiState.update { it.copy(engineResult = EngineResult(false, "Rejected", error.message ?: "Invalid settings.")) }
            return false
        }
        _uiState.update { it.copy(engineSettings = settings, engineConfirmation = null, engineResult = null) }
        store.saveEngineSettings(settings)
        return true
    }

    fun updateExtractSpec(spec: String) {
        _uiState.update { it.copy(extractSpec = spec) }
    }

    fun runEngine(action: EngineAction) {
        val state = _uiState.value
        if (state.engineBusy || state.engineConfirmation != null) return
        val endpoint = try { state.engineSettings.baseUrl() } catch (error: IllegalArgumentException) {
            _uiState.update { it.copy(engineResult = EngineResult(false, "Rejected", error.message ?: "Invalid settings.")) }
            return
        }
        if (action == EngineAction.Health) {
            executeEngine(action, null, state.engineSettings, state.extractSpec)
            return
        }
        val tab = state.selectedTab
        if (tab == null || !PrivacyPolicy.canExport(tab)) {
            _uiState.update { it.copy(statusMessage = "Engine export is not permitted for this Cell.") }
            return
        }
        val source = try { EngineSecurity.publicSource(tab.url) } catch (error: IllegalArgumentException) {
            _uiState.update { it.copy(engineResult = EngineResult(false, "Rejected", error.message ?: "Invalid page URL.")) }
            return
        }
        _uiState.update { it.copy(engineConfirmation = EngineConfirmation(action, tab.id, source, endpoint)) }
    }

    fun cancelEngineConfirmation() {
        _uiState.update { it.copy(engineConfirmation = null) }
    }

    fun confirmEngine() {
        val state = _uiState.value
        val request = state.engineConfirmation ?: return
        _uiState.update { it.copy(engineConfirmation = null) }
        val tab = state.tabs.firstOrNull { it.id == request.tabId }
        val sameSource = tab != null && runCatching { EngineSecurity.publicSource(tab.url) }.getOrNull() == request.sourceUrl
        val sameEndpoint = runCatching { state.engineSettings.baseUrl() }.getOrNull() == request.endpoint
        if (state.engineBusy || !PrivacyPolicy.canExport(tab) || !sameSource || !sameEndpoint || state.selectedTabId != request.tabId) {
            _uiState.update { it.copy(statusMessage = "Cell or engine changed. Request export again.") }
            return
        }
        executeEngine(request.action, request, state.engineSettings, state.extractSpec)
    }

    private fun executeEngine(action: EngineAction, request: EngineConfirmation?, settings: EngineSettings, spec: String) {
        _uiState.update { it.copy(engineBusy = true, engineResult = null) }
        val client = PlasmaEngineClient { settings }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    if (request == null) client.health() else client.run(action, request.sourceUrl, spec)
                }
                _uiState.update { it.copy(engineResult = result) }
                if (result.ok && request != null) {
                    val tab = _uiState.value.tabs.firstOrNull { it.id == request.tabId }
                    if (tab != null && PrivacyPolicy.canExport(tab) &&
                        runCatching { EngineSecurity.publicSource(tab.url) }.getOrNull() == request.sourceUrl) {
                        spawnEngineCell(request.tabId, result)
                    }
                }
            } finally {
                _uiState.update { it.copy(engineBusy = false) }
            }
        }
    }

    fun enqueueDownload(tabId: String, url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
        if (!PrivacyPolicy.canExport(_uiState.value.tabs.firstOrNull { it.id == tabId })) return
        if (!url.startsWith("https://", ignoreCase = true)) {
            _uiState.update { it.copy(statusMessage = "Only HTTPS downloads are allowed.") }
            return
        }
        val context = getApplication<Application>()
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            setMimeType(mimeType)
            addRequestHeader("User-Agent", userAgent ?: UserAgents.DESKTOP)
            setTitle(fileName)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = manager.enqueue(request)
        val item = DownloadItem(id, fileName, url, "queued")
        val downloads = listOf(item) + _uiState.value.downloads
        _uiState.update { it.copy(downloads = downloads, statusMessage = "Downloading $fileName") }
        store.saveDownloads(downloads)
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
        store.saveHistory(emptyList())
    }

    fun setReadingFlowStatus(applied: Boolean) {
        _uiState.update { it.copy(statusMessage = if (applied)
            "Readable flow applied to this document" else
            "Readable flow unavailable; original page unchanged") }
    }

    fun consumeStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun setStudioActive(active: Boolean) {
        _uiState.update { it.copy(studioActive = active, canvasMode = if (active) CanvasMode.Overview else it.canvasMode) }
    }

    fun toggleFingerDraw() {
        _uiState.update { it.copy(fingerDraw = !it.fingerDraw, studioActive = true) }
    }

    fun toggleAnnotateCells() {
        _uiState.update { it.copy(annotateCells = !it.annotateCells, studioActive = true) }
    }

    fun setBrush(brush: StudioBrush) {
        _uiState.update { it.copy(studioBrush = brush, studioActive = true) }
    }

    fun setBrushColor(color: Color) {
        val hex = StrokeStyle.pack(color)
        _uiState.update { it.copy(brushColor = hex) }
        store.saveBrushColor(hex)
    }

    fun setTheme(themeId: String) {
        val palette = PlasmaPalettes.byId(themeId)
        _uiState.update {
            it.copy(
                themeId = palette.id,
                brushColor = palette.defaultBrushHex,
            )
        }
        store.saveThemeId(palette.id)
        store.saveBrushColor(palette.defaultBrushHex)
    }

    fun toggleNerdType() {
        val enabled = !_uiState.value.nerdType
        _uiState.update { it.copy(nerdType = enabled) }
        store.saveNerdType(enabled)
    }

    fun setBrushSize(size: Float) {
        _uiState.update { it.copy(brushSize = size.coerceIn(2f, 48f)) }
    }

    fun addStroke(stroke: WorldStroke) {
        undoStrokes.addLast(_uiState.value.strokes)
        redoStrokes.clear()
        _uiState.update { it.copy(strokes = it.strokes + stroke) }
        persistWorkspace()
    }

    fun eraseAt(worldX: Double, worldY: Double) {
        val radius = 28.0
        val remaining = _uiState.value.strokes.filterNot { stroke ->
            stroke.points.any { hypot(it.x - worldX, it.y - worldY) <= radius }
        }
        if (remaining.size != _uiState.value.strokes.size) {
            undoStrokes.addLast(_uiState.value.strokes)
            redoStrokes.clear()
            _uiState.update { it.copy(strokes = remaining) }
        }
    }

    fun undoStroke() {
        val previous = undoStrokes.removeLastOrNull() ?: return
        redoStrokes.addLast(_uiState.value.strokes)
        _uiState.update { it.copy(strokes = previous) }
        persistWorkspace()
    }

    fun redoStroke() {
        val next = redoStrokes.removeLastOrNull() ?: return
        undoStrokes.addLast(_uiState.value.strokes)
        _uiState.update { it.copy(strokes = next) }
        persistWorkspace()
    }

    fun beginConnect(fromId: String) {
        _uiState.update { it.copy(connectingFromId = fromId, statusMessage = "Tap another Cell to grow a synapse") }
    }

    fun completeConnect(toId: String) {
        val state = _uiState.value
        val fromId = state.connectingFromId ?: return
        val ids = PrivacyPolicy.durableTabIds(state.tabs)
        if (fromId !in ids || toId !in ids || fromId == toId) {
            _uiState.update { it.copy(connectingFromId = null) }
            return
        }
        val edge = SynapseEdge(UUID.randomUUID().toString(), fromId, toId, kind = "extract")
        _uiState.update { it.copy(edges = it.edges + edge, connectingFromId = null, statusMessage = "Synapse connected") }
        persistWorkspace()
    }

    fun cancelConnect() {
        _uiState.update { it.copy(connectingFromId = null) }
    }

    fun onLongPressHit(tabId: String, type: Int, extra: String?) {
        if (!PrivacyPolicy.canExport(_uiState.value.tabs.firstOrNull { it.id == tabId }) || extra.isNullOrBlank()) return
        when (type) {
            WebView.HitTestResult.SRC_ANCHOR_TYPE -> openChildCell(extra, tabId)
            WebView.HitTestResult.IMAGE_TYPE, WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                dropImage(extra)
            }
            else -> dropQuote(extra, _uiState.value.tabs.firstOrNull { it.id == tabId }?.url.orEmpty())
        }
    }

    fun dropLink(url: String, worldX: Double, worldY: Double, parentId: String?) {
        if (parentId != null && !PrivacyPolicy.canExport(_uiState.value.tabs.firstOrNull { it.id == parentId })) return
        if (!canCreateCell()) return
        val tab = newTabModel(false).copy(url = url, category = CellCategory.fromUrl(url))
        val frame = TabFrame(tab.id, worldX, worldY)
        _uiState.update {
            it.copy(
                tabs = it.tabs + tab,
                frames = it.frames + frame,
                selectedTabId = tab.id,
                edges = if (parentId != null) it.edges + SynapseEdge(UUID.randomUUID().toString(), parentId, tab.id, "link") else it.edges,
            )
        }
        registry.dispatchTabOpened(tab.snapshot())
        loadUrlHandler?.invoke(tab.id, url)
        persistWorkspace()
    }

    fun dropImage(url: String) {
        val state = _uiState.value
        val node = StickyNode(
            id = UUID.randomUUID().toString(),
            x = state.camera.screenToWorld(state.viewportWidth / 2f, state.viewportHeight / 2f).x,
            y = state.camera.screenToWorld(state.viewportWidth / 2f, state.viewportHeight / 2f).y,
            text = url,
            sourceUrl = url,
            category = CellCategory.CUSTOM_STUDIO.name,
        )
        _uiState.update { it.copy(stickies = it.stickies + node, statusMessage = "Reference image pinned") }
        persistWorkspace()
    }

    fun dropQuote(text: String, sourceUrl: String) {
        val state = _uiState.value
        val node = StickyNode(
            id = UUID.randomUUID().toString(),
            x = state.camera.screenToWorld(state.viewportWidth / 2f, state.viewportHeight / 2f).x + 40.0,
            y = state.camera.screenToWorld(state.viewportWidth / 2f, state.viewportHeight / 2f).y + 40.0,
            text = text.take(280),
            sourceUrl = sourceUrl,
        )
        _uiState.update { it.copy(stickies = it.stickies + node, statusMessage = "Sticky synapse pinned") }
        persistWorkspace()
    }

    fun dropExternal(text: String) {
        val trimmed = text.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            val camera = _uiState.value.camera
            val world = camera.screenToWorld(_uiState.value.viewportWidth / 2f, _uiState.value.viewportHeight / 2f)
            dropLink(trimmed, world.x, world.y, _uiState.value.selectedTabId)
        } else if (trimmed.isNotBlank()) {
            dropQuote(trimmed, _uiState.value.selectedTab?.url.orEmpty())
        }
    }

    fun setFontFace(face: FontFace) {
        _uiState.update { it.copy(fontFace = face) }
    }

    fun setFontZoom(zoom: Int) {
        _uiState.update { it.copy(fontZoom = zoom.coerceIn(50, 300)) }
    }

    fun nudgeFontZoom(delta: Int) {
        setFontZoom(_uiState.value.fontZoom + delta)
    }

    fun startReadAloud(tabId: String = _uiState.value.selectedTabId) {
        viewModelScope.launch {
            val queue = buildList {
                add(tabId)
                _uiState.value.edges.filter { it.fromId == tabId }.forEach { add(it.toId) }
            }.distinct()
            _uiState.update { it.copy(readQueue = queue.drop(1), speakingTabId = tabId) }
            speakTab(tabId)
        }
    }

    fun stopReadAloud() {
        readAloud.stop()
        _uiState.value.speakingTabId?.let { id -> updateTab(id) { it.copy(speaking = false, category = CellCategory.fromUrl(it.url)) } }
        _uiState.update { it.copy(speakingTabId = null, readQueue = emptyList()) }
    }

    fun setSpeechSpeed(speed: Float) {
        readAloud.speed = speed.coerceIn(0.5f, 3f)
    }

    fun setSpeechPitch(pitch: Float) {
        readAloud.pitch = pitch.coerceIn(0.5f, 2f)
    }

    fun saveCustomPuck(puck: CustomPuck) {
        val pucks = _uiState.value.customPucks.filterNot { it.id == puck.id } + puck
        _uiState.update { it.copy(customPucks = pucks) }
        store.saveCustomPucks(pucks)
        persistWorkspace()
    }

    fun runCustomPuck(puck: CustomPuck, droppedTabId: String? = null) {
        val targetId = droppedTabId ?: _uiState.value.selectedTabId
        if (!PrivacyPolicy.canExport(_uiState.value.tabs.firstOrNull { it.id == targetId })) return
        if (puck.urls.isNotEmpty()) {
            puck.urls.forEachIndexed { index, url ->
                if (index == 0) navigate(targetId, UrlResolver.resolve(url))
                else openChildCell(UrlResolver.resolve(url), targetId)
            }
        }
        if (puck.javascript.isNotBlank()) {
            evaluateJs?.invoke(targetId, puck.javascript) { }
        }
        if (puck.engineMacro.isNotBlank()) {
            selectTab(targetId)
            runEngine(EngineAction.Markdown)
        }
        _uiState.update { it.copy(statusMessage = "Ran ${puck.name}") }
    }

    fun openGoogleService(url: String) {
        val old = _uiState.value.selectedTabId
        openTab(url)
        val id = _uiState.value.selectedTabId
        if (old == id) return
        updateTab(id) { it.copy(category = CellCategory.GOOGLE) }
    }

    fun googleSignIn(activity: android.app.Activity) {
        viewModelScope.launch {
            val status = GoogleHub.signIn(activity, serverClientId = null)
            _uiState.update { it.copy(googleStatus = status, statusMessage = status) }
        }
    }

    fun persistWorkspace() {
        val state = _uiState.value
        val durableIds = PrivacyPolicy.durableTabIds(state.tabs)
        val privateUrls = state.tabs.filter { it.isPrivate }.map { it.url }.toSet()
        val snapshot = WorkspaceSnapshot(
            cells = state.tabs.filter { it.id in durableIds }.mapNotNull { tab ->
                val frame = state.frames.firstOrNull { it.tabId == tab.id } ?: return@mapNotNull null
                WorkspaceCell(
                    id = tab.id,
                    url = tab.url,
                    title = tab.title,
                    category = tab.category.name,
                    x = frame.x,
                    y = frame.y,
                    width = frame.width,
                    height = frame.height,
                    circular = tab.circular,
                    pinned = tab.pinned,
                )
            },
            edges = PrivacyPolicy.durableEdges(state.edges, durableIds),
            stickies = state.stickies.filterNot { it.sourceUrl in privateUrls },
            strokes = state.strokes,
            pucks = state.customPucks,
            hud = state.hudOrbs,
            layers = state.layers,
            circularRestyle = state.circularRestyle,
            onionSkin = state.onionSkin,
        )
        store.saveWorkspace(snapshot)
        store.saveThemeId(state.themeId)
        store.saveNerdType(state.nerdType)
        store.saveBrushColor(state.brushColor)
        store.saveHud(state.hudOrbs)
        store.saveLayers(state.layers)
        store.saveCircularRestyle(state.circularRestyle)
        store.saveOnionSkin(state.onionSkin)
        store.saveCanvasRotation(state.camera.rotationDeg)
        store.saveDefaultCircular(state.defaultCircular)
        store.saveDockExpanded(state.dockExpanded)
    }

    fun toggleDock() {
        val expanded = !_uiState.value.dockExpanded
        _uiState.update { state ->
            state.copy(
                dockExpanded = expanded,
                hudOrbs = if (expanded) HudLayout.expandDock(state.hudOrbs, state.viewportWidth, state.viewportHeight) else state.hudOrbs,
            )
        }
        persistWorkspace()
    }

    fun toggleDefaultCircular() {
        _uiState.update { it.copy(defaultCircular = true, statusMessage = "All Cells use circular membranes") }
        persistWorkspace()
    }

    override fun onCleared() {
        persistWorkspace()
        readAloud.shutdown()
        super.onCleared()
    }

    private fun canCreateCell(): Boolean {
        if (_uiState.value.tabs.size < 12) return true
        _uiState.update { it.copy(statusMessage = "Alpha limit: 12 live Cells. Close a Cell before opening another.") }
        return false
    }

    private fun rememberSnapshot(tabId: String, bitmap: Bitmap) {
        _uiState.update { state ->
            val recent = (state.snapshots - tabId).toList().takeLast(7).toMap()
            state.copy(snapshots = recent + (tabId to bitmap))
        }
    }

    private fun spawnCell(url: String, privateTab: Boolean, parentId: String?) {
        if (privateTab) {
            _uiState.update { it.copy(statusMessage = PrivacyPolicy.PRIVATE_PAUSED) }
            return
        }
        if (!canCreateCell()) return
        val tab = newTabModel(privateTab).copy(url = url, category = CellCategory.fromUrl(url))
        _uiState.update {
            val parent = parentId?.let { id -> it.frames.firstOrNull { frame -> frame.tabId == id } }
            val frame = if (parent != null) CanvasMath.orbitalFrame(parent, tab.id) else CanvasMath.nextFrame(it.frames, tab.id)
            val edges = if (parentId != null) it.edges + SynapseEdge(UUID.randomUUID().toString(), parentId, tab.id, "link") else it.edges
            it.copy(
                tabs = it.tabs + tab,
                selectedTabId = tab.id,
                addressText = if (UrlResolver.isHome(url)) "" else url,
                frames = it.frames + frame,
                canvasMode = CanvasMode.Focus,
                camera = CanvasMath.focusFrame(frame, it.viewportWidth, it.viewportHeight)
                    .copy(rotationDeg = it.camera.rotationDeg),
                edges = edges,
            )
        }
        registry.dispatchTabOpened(tab.snapshot())
        registry.dispatchTabSelected(tab.snapshot())
        loadUrlHandler?.invoke(tab.id, url)
        persistWorkspace()
    }

    private fun spawnEngineCell(sourceId: String, result: EngineResult) {
        if (!PrivacyPolicy.canExport(_uiState.value.tabs.firstOrNull { it.id == sourceId })) return
        if (!canCreateCell()) return
        val tab = newTabModel(false).copy(
            url = "plasma://engine/${result.title}",
            title = result.title,
            category = CellCategory.ENGINE_DATA,
        )
        val html = HomePage.engineHtml(result.title, result.body)
        _uiState.update {
            val parent = it.frames.firstOrNull { frame -> frame.tabId == sourceId }
            val frame = if (parent != null) CanvasMath.orbitalFrame(parent, tab.id) else CanvasMath.nextFrame(it.frames, tab.id)
            it.copy(
                tabs = it.tabs + tab,
                frames = it.frames + frame,
                selectedTabId = tab.id,
                edges = it.edges + SynapseEdge(UUID.randomUUID().toString(), sourceId, tab.id, "extract"),
            )
        }
        registry.dispatchTabOpened(tab.snapshot())
        loadHtmlHandler?.invoke(tab.id, html, "https://plasma.browser/engine")
        persistWorkspace()
    }

    private suspend fun speakTab(tabId: String) {
        updateTab(tabId) { it.copy(speaking = true, category = CellCategory.MEDIA_TTS) }
        val text = pageTextProvider?.invoke(tabId).orEmpty().ifBlank {
            _uiState.value.tabs.firstOrNull { it.id == tabId }?.title.orEmpty()
        }
        currentSentences = text.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        readAloud.speak(text)
    }

    private fun advanceReadQueue() {
        val speaking = _uiState.value.speakingTabId
        if (speaking != null) {
            updateTab(speaking) { it.copy(speaking = false, category = CellCategory.fromUrl(it.url)) }
        }
        val next = _uiState.value.readQueue.firstOrNull()
        if (next == null) {
            _uiState.update { it.copy(speakingTabId = null) }
            return
        }
        _uiState.update { it.copy(readQueue = it.readQueue.drop(1), speakingTabId = next) }
        viewModelScope.launch { speakTab(next) }
    }

    private fun restoreWorkspace(snapshot: WorkspaceSnapshot): RestoredWorkspace? {
        if (snapshot.cells.isEmpty()) return null
        val tabs = snapshot.cells.map { cell ->
            BrowserTab(
                id = cell.id,
                title = cell.title.ifBlank { "New Cell" },
                url = cell.url.ifBlank { UrlResolver.HOME_URL },
                category = runCatching { CellCategory.valueOf(cell.category) }.getOrDefault(CellCategory.WEB),
                circular = true,
                pinned = cell.pinned,
            )
        }
        val frames = snapshot.cells.map { cell ->
            TabFrame(cell.id, cell.x, cell.y, cell.width, cell.height).asRoundCell()
        }
        return RestoredWorkspace(tabs.first(), tabs, frames)
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == tabId) transform(it) else it })
        }
    }

    private fun selectedSnapshot(): TabSnapshot? = _uiState.value.selectedTab?.snapshot()

    fun moveHud(id: String, dx: Float, dy: Float) {
        _uiState.update { it.copy(hudOrbs = HudLayout.move(it.hudOrbs, id, dx, dy)) }
    }

    fun persistHud() {
        persistWorkspace()
    }

    fun toggleHudPin(id: String) {
        _uiState.update { it.copy(hudOrbs = HudLayout.togglePin(it.hudOrbs, id)) }
        persistWorkspace()
    }

    fun scaleHud(id: String, scale: Float) {
        _uiState.update { it.copy(hudOrbs = HudLayout.setScale(it.hudOrbs, id, scale)) }
    }

    fun toggleLayer(id: String) {
        _uiState.update { it.copy(layers = CanvasLayers.toggle(it.layers, id)) }
        persistWorkspace()
    }

    fun reorderLayer(id: String, delta: Int) {
        _uiState.update { it.copy(layers = CanvasLayers.move(it.layers, id, delta)) }
        persistWorkspace()
    }

    fun setLayersOpen(open: Boolean) {
        _uiState.update { it.copy(layersOpen = open) }
    }

    fun toggleCircularRestyle() {
        val enabled = !_uiState.value.circularRestyle
        _uiState.update { it.copy(circularRestyle = enabled, statusMessage = if (enabled) "Circular restyle on" else "Circular restyle off") }
        store.saveCircularRestyle(enabled)
        _uiState.value.tabs.forEach { applyCircularRestyle(it.id) }
        persistWorkspace()
    }

    fun applyCircularRestyle(tabId: String) {
        evaluateJs?.invoke(tabId, CircularRestyle.scriptFor(_uiState.value.circularRestyle)) { }
    }

    fun toggleOnionSkin() {
        val enabled = !_uiState.value.onionSkin
        _uiState.update { state ->
            state.copy(
                onionSkin = enabled,
                layers = if (enabled) CanvasLayers.toggle(state.layers.map {
                    if (it.id == CanvasLayerId.ONION.key) it.copy(visible = false) else it
                }, CanvasLayerId.ONION.key) else state.layers.map {
                    if (it.id == CanvasLayerId.ONION.key) it.copy(visible = false) else it
                },
                timelines = state.timelines.mapValues { (_, timeline) -> HistoryTimeline.setOnion(timeline, enabled) },
            )
        }
        persistWorkspace()
    }

    fun scrubTimeline(delta: Int) {
        val tabId = _uiState.value.selectedTabId
        val timeline = _uiState.value.timelines[tabId] ?: return
        val next = HistoryTimeline.step(timeline, delta)
        _uiState.update { it.copy(timelines = it.timelines + (tabId to next)) }
        next.current?.url?.let { url -> navigate(tabId, url) }
    }

    fun goHome() {
        val tab = _uiState.value.selectedTab ?: return
        navigate(tab.id, UrlResolver.HOME_URL)
    }

    fun findInPage(query: String) {
        _uiState.update { it.copy(findQuery = query, findVisible = true) }
        val tabId = _uiState.value.selectedTabId
        val escaped = query.replace("\\", "\\\\").replace("'", "\\'")
        evaluateJs?.invoke(tabId, "window.find('$escaped')") { }
    }

    fun hud(id: HudOrbId): HudOrbState? = HudLayout.orb(_uiState.value.hudOrbs, id)

    private fun newTabModel(privateTab: Boolean) = BrowserTab(
        id = UUID.randomUUID().toString(),
        title = if (privateTab) "Private Cell" else "New Cell",
        isPrivate = privateTab,
        circular = true,
    )

    private fun BrowserTab.snapshot() = TabSnapshot(id, url, title, isPrivate)

    private data class RestoredWorkspace(
        val first: BrowserTab,
        val tabs: List<BrowserTab>,
        val frames: List<TabFrame>,
    )
}
