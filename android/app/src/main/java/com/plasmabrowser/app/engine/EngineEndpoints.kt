package com.plasmabrowser.app.engine

/**
 * HTTP routes exposed by `plasma-browser serve` / `plasma-browser api`.
 * CDP discovery lives at `/json/version` when the process is started with `--cdp`.
 */
object EngineEndpoints {
    const val HEALTH = "/health"
    const val READY = "/ready"
    const val CDP_VERSION = "/json/version"
    const val MARKDOWN = "/v1/markdown"
    const val HTML = "/v1/html"
    const val EXTRACT = "/v1/extract"
    const val SCREENSHOT = "/v1/screenshot"

    fun pathFor(action: EngineAction): String = when (action) {
        EngineAction.Health -> HEALTH
        EngineAction.Markdown -> MARKDOWN
        EngineAction.Html -> HTML
        EngineAction.Extract -> EXTRACT
        EngineAction.Screenshot -> SCREENSHOT
    }
}
