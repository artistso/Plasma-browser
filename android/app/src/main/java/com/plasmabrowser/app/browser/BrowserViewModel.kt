package com.plasmabrowser.app.browser

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.plasmabrowser.app.canvas.CameraState
import com.plasmabrowser.app.canvas.CanvasMath
import com.plasmabrowser.app.canvas.TabFrame
import com.plasmabrowser.app.data.JsonStore
import com.plasmabrowser.app.engine.EngineAction
import com.plasmabrowser.app.engine.EngineResult
import com.plasmabrowser.app.engine.EngineSettings
import com.plasmabrowser.app.engine.PlasmaEngineClient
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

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
) {
    val selectedTab: BrowserTab?
        get() = tabs.firstOrNull { it.id == selectedTabId }
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val store = JsonStore(application)
    private val engineClient = PlasmaEngineClient { uiState.value.engineSettings }

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState

    lateinit var registry: PlasmaModuleRegistry
        private set

    var pageHtmlProvider: (suspend (String) -> String?)? = null
    var evaluateJs: ((String, String, (String?) -> Unit) -> Unit)? = null
    var loadUrlHandler: ((String, String) -> Unit)? = null

    init {
        val bookmarks = store.loadBookmarks()
        val history = store.loadHistory()
        val downloads = store.loadDownloads()
        val engine = store.loadEngineSettings()
        val first = newTabModel(privateTab = false)
        val firstFrame = CanvasMath.nextFrame(emptyList(), first.id)
        _uiState.value = BrowserUiState(
            tabs = listOf(first),
            selectedTabId = first.id,
            addressText = "",
            bookmarks = bookmarks,
            history = history,
            downloads = downloads,
            engineSettings = engine,
            frames = listOf(firstFrame),
        )
        registry = PlasmaModuleRegistry(
            tabs = object : TabHost {
                override fun currentTab(): TabSnapshot? = selectedSnapshot()
                override fun tabs(): List<TabSnapshot> = _uiState.value.tabs.map { it.snapshot() }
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
                    return PageContext(tab.id, tab.url, tab.title, tab.isPrivate)
                }

                override fun evaluate(tabId: String, script: String, callback: (String?) -> Unit) {
                    evaluateJs?.invoke(tabId, script, callback) ?: callback(null)
                }

                override fun loadUrl(tabId: String, url: String) {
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
        registry.dispatchTabOpened(first.snapshot())
        registry.dispatchTabSelected(first.snapshot())
    }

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
        _uiState.update { it.copy(viewportWidth = width, viewportHeight = height) }
        if (current.camera == CameraState() && current.frames.isNotEmpty()) {
            focusSelected()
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

    fun moveTab(tabId: String, worldDx: Float, worldDy: Float) {
        _uiState.update { state ->
            state.copy(frames = state.frames.map { if (it.tabId == tabId) it.movedBy(worldDx, worldDy) else it })
        }
    }

    fun resizeTab(tabId: String, worldDw: Float, worldDh: Float) {
        _uiState.update { state ->
            state.copy(frames = state.frames.map { if (it.tabId == tabId) it.resizedBy(worldDw, worldDh) else it })
        }
    }

    fun showOverview() {
        _uiState.update { state ->
            state.copy(
                canvasMode = CanvasMode.Overview,
                camera = CanvasMath.fitAll(state.frames, state.viewportWidth, state.viewportHeight),
            )
        }
    }

    fun focusSelected() {
        val state = _uiState.value
        val frame = state.frames.firstOrNull { it.tabId == state.selectedTabId } ?: return
        _uiState.update {
            it.copy(
                canvasMode = CanvasMode.Focus,
                camera = CanvasMath.focusFrame(frame, state.viewportWidth, state.viewportHeight),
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
                camera = CanvasMath.focusFrame(frame, state.viewportWidth, state.viewportHeight),
            )
        }
    }

    fun navigate(tabId: String, url: String) {
        updateTab(tabId) { it.copy(url = url, isLoading = true, progress = 8) }
        if (tabId == _uiState.value.selectedTabId) {
            _uiState.update { it.copy(addressText = if (UrlResolver.isHome(url)) "" else url) }
        }
        loadUrlHandler?.invoke(tabId, url)
        registry.dispatchNetwork(NetworkEvent(tabId, url))
    }

    fun openTab(url: String = UrlResolver.HOME_URL, privateTab: Boolean = false) {
        val tab = newTabModel(privateTab).copy(url = url)
        _uiState.update {
            val frame = CanvasMath.nextFrame(it.frames, tab.id)
            it.copy(
                tabs = it.tabs + tab,
                selectedTabId = tab.id,
                addressText = if (UrlResolver.isHome(url)) "" else url,
                frames = it.frames + frame,
                canvasMode = CanvasMode.Focus,
                camera = CanvasMath.focusFrame(frame, it.viewportWidth, it.viewportHeight),
            )
        }
        registry.dispatchTabOpened(tab.snapshot())
        registry.dispatchTabSelected(tab.snapshot())
        loadUrlHandler?.invoke(tab.id, url)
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
            )
        }
        registry.dispatchTabClosed(closing.snapshot())
        registry.dispatchTabSelected(selected.snapshot())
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

    fun onPageStarted(tabId: String, url: String) {
        updateTab(tabId) { it.copy(url = url, isLoading = true, progress = 12) }
        if (tabId == _uiState.value.selectedTabId) {
            _uiState.update { it.copy(addressText = if (UrlResolver.isHome(url)) "" else url) }
        }
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId }
        registry.dispatchPageStarted(PageContext(tabId, url, tab?.title ?: url, tab?.isPrivate == true))
    }

    fun onPageFinished(tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) {
        val safeTitle = title.ifBlank { UrlResolver.displayHost(url) }
        updateTab(tabId) {
            it.copy(
                url = url,
                title = safeTitle,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (!tab.isPrivate && !UrlResolver.isHome(url) && url.startsWith("http")) {
            val entry = HistoryEntry(url = url, title = safeTitle)
            val history = listOf(entry) + _uiState.value.history.filterNot { it.url == url }
            _uiState.update { it.copy(history = history.take(500)) }
            store.saveHistory(_uiState.value.history)
        }
        registry.dispatchPageFinished(PageContext(tabId, url, safeTitle, tab.isPrivate))
    }

    fun onProgress(tabId: String, progress: Int) {
        updateTab(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
    }

    fun onTitle(tabId: String, title: String) {
        if (title.isBlank()) return
        updateTab(tabId) { it.copy(title = title) }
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

    fun updateEngineSettings(settings: EngineSettings) {
        _uiState.update { it.copy(engineSettings = settings) }
        store.saveEngineSettings(settings)
    }

    fun updateExtractSpec(spec: String) {
        _uiState.update { it.copy(extractSpec = spec) }
    }

    fun runEngine(action: EngineAction) {
        val tab = _uiState.value.selectedTab ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(engineBusy = true, engineResult = null) }
            val html = pageHtmlProvider?.invoke(tab.id)
            val result = withContext(Dispatchers.IO) {
                when (action) {
                    EngineAction.Health -> engineClient.health()
                    EngineAction.Markdown -> engineClient.markdown(tab.url, html)
                    EngineAction.Html -> engineClient.html(tab.url, html)
                    EngineAction.Extract -> engineClient.extract(tab.url, html, _uiState.value.extractSpec)
                    EngineAction.Screenshot -> engineClient.screenshot(tab.url, html)
                }
            }
            _uiState.update { it.copy(engineBusy = false, engineResult = result) }
        }
    }

    fun enqueueDownload(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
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

    fun consumeStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == tabId) transform(it) else it })
        }
    }

    private fun selectedSnapshot(): TabSnapshot? = _uiState.value.selectedTab?.snapshot()

    private fun newTabModel(privateTab: Boolean) = BrowserTab(
        id = UUID.randomUUID().toString(),
        title = if (privateTab) "Private tab" else "New tab",
        isPrivate = privateTab,
    )

    private fun BrowserTab.snapshot() = TabSnapshot(id, url, title, isPrivate)
}
