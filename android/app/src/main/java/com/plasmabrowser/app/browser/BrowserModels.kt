package com.plasmabrowser.app.browser

data class BrowserTab(
    val id: String,
    val title: String = "New tab",
    val url: String = UrlResolver.HOME_URL,
    val isPrivate: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val desktopSite: Boolean = false,
)

data class Bookmark(
    val url: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
)

data class HistoryEntry(
    val url: String,
    val title: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

data class DownloadItem(
    val id: Long,
    val fileName: String,
    val url: String,
    val status: String,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class LibraryPane { Bookmarks, History, Downloads }

enum class SidePanel { None, Engine, Settings }

enum class CanvasMode { Focus, Overview }
