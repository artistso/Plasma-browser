package com.plasmabrowser.app.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class CellCategoryTest {
    @Test
    fun googleAndMediaHostsMapToBiologicalColors() {
        assertEquals(CellCategory.GOOGLE, CellCategory.fromUrl("https://mail.google.com"))
        assertEquals(CellCategory.MEDIA_TTS, CellCategory.fromUrl("https://www.youtube.com/watch?v=1"))
        assertEquals(CellCategory.WEB, CellCategory.fromUrl("https://en.wikipedia.org"))
        assertEquals(CellCategory.MEDIA_TTS, CellCategory.fromUrl("https://en.wikipedia.org", speaking = true))
    }

    @Test
    fun radialFlickCyclesCategories() {
        assertEquals(CellCategory.MEDIA_TTS, CellCategory.WEB.next())
        assertEquals(CellCategory.WEB, CellCategory.CUSTOM_STUDIO.next())
    }
}
