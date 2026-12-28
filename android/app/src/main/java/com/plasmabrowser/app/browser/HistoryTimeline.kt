package com.plasmabrowser.app.browser

data class TimelineEntry(
    val url: String,
    val title: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

data class HistoryTimelineState(
    val entries: List<TimelineEntry> = emptyList(),
    val index: Int = 0,
    val onionEnabled: Boolean = true,
    val onionOpacity: Float = 0.38f,
    val draggingTabId: String? = null,
    val comparing: Boolean = false,
) {
    val current: TimelineEntry? get() = entries.getOrNull(index)
    val previous: TimelineEntry? get() = entries.getOrNull(index - 1)
    val canScrubBack: Boolean get() = index > 0
    val canScrubForward: Boolean get() = index < entries.lastIndex
    val onionVisible: Boolean
        get() = onionEnabled && (draggingTabId != null || comparing) && previous != null
}

object HistoryTimeline {
    fun record(state: HistoryTimelineState, url: String, title: String): HistoryTimelineState {
        if (url.isBlank()) return state
        val trimmed = state.entries.take(state.index + 1)
        val last = trimmed.lastOrNull()
        val nextEntries = if (last?.url == url) {
            trimmed.dropLast(1) + TimelineEntry(url, title.ifBlank { last.title })
        } else {
            trimmed + TimelineEntry(url, title.ifBlank { url })
        }
        return state.copy(entries = nextEntries.takeLast(80), index = nextEntries.takeLast(80).lastIndex.coerceAtLeast(0))
    }

    fun scrub(state: HistoryTimelineState, index: Int): HistoryTimelineState {
        if (state.entries.isEmpty()) return state.copy(index = 0)
        return state.copy(index = index.coerceIn(0, state.entries.lastIndex), comparing = true)
    }

    fun step(state: HistoryTimelineState, delta: Int): HistoryTimelineState =
        scrub(state, state.index + delta)

    fun setOnion(state: HistoryTimelineState, enabled: Boolean, opacity: Float = state.onionOpacity): HistoryTimelineState =
        state.copy(onionEnabled = enabled, onionOpacity = opacity.coerceIn(0.08f, 0.85f))

    fun beginDrag(state: HistoryTimelineState, tabId: String): HistoryTimelineState =
        state.copy(draggingTabId = tabId)

    fun endDrag(state: HistoryTimelineState): HistoryTimelineState =
        state.copy(draggingTabId = null, comparing = false)

    fun settle(state: HistoryTimelineState): HistoryTimelineState =
        state.copy(comparing = false)
}
