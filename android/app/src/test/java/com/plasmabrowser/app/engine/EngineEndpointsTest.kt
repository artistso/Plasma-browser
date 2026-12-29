package com.plasmabrowser.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineEndpointsTest {
    @Test
    fun mapsActionsToHttpApiRoutes() {
        assertEquals("/v1/markdown", EngineEndpoints.pathFor(EngineAction.Markdown))
        assertEquals("/v1/html", EngineEndpoints.pathFor(EngineAction.Html))
        assertEquals("/v1/extract", EngineEndpoints.pathFor(EngineAction.Extract))
        assertEquals("/v1/screenshot", EngineEndpoints.pathFor(EngineAction.Screenshot))
        assertEquals("/health", EngineEndpoints.pathFor(EngineAction.Health))
    }

    @Test
    fun settingsBuildBaseUrl() {
        val settings = EngineSettings(host = "192.168.1.20", port = 9223, token = "secret", useHttps = true)
        assertEquals("https://192.168.1.20:9223", settings.baseUrl())
        assertTrue(EngineSettings(useHttps = true, host = "engine.local", port = 443).baseUrl().startsWith("https://"))
    }
}
