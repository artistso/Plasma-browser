package com.plasmabrowser.app.engine

data class EngineSettings(
    val host: String = "127.0.0.1",
    val port: Int = 9222,
    val token: String = "",
    val useHttps: Boolean = false,
) {
    fun baseUrl(): String {
        val scheme = if (useHttps) "https" else "http"
        return "$scheme://$host:$port"
    }
}

enum class EngineAction {
    Health,
    Markdown,
    Html,
    Extract,
    Screenshot,
}

data class EngineResult(
    val ok: Boolean,
    val title: String,
    val body: String,
    val imageBytes: ByteArray? = null,
    val contentType: String = "text/plain",
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EngineResult) return false
        return ok == other.ok && title == other.title && body == other.body && contentType == other.contentType
    }

    override fun hashCode(): Int = listOf(ok, title, body, contentType).hashCode()
}
