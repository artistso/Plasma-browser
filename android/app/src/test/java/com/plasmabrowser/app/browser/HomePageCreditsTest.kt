package com.plasmabrowser.app.browser

import org.junit.Assert.assertTrue
import org.junit.Test

class HomePageCreditsTest {
    @Test
    fun homePageMentionsCatsCreatorsBugsAndSocials() {
        val html = HomePage.html
        assertTrue(html.contains("Pumpkin Patch"))
        assertTrue(html.contains("Fiona's Apples"))
        assertTrue(html.contains("the sonshine"))
        assertTrue(html.contains("the universe"))
        assertTrue(html.contains("Kit Langton"))
        assertTrue(html.contains("Yahia Bakour"))
        assertTrue(html.contains("Context.dev"))
        assertTrue(html.contains("bugs I call Earth"))
        assertTrue(html.contains("Arena AI"))
        assertTrue(html.contains("Grok Bot"))
        assertTrue(html.contains("GitHub"))
        assertTrue(html.contains("https://github.com/artistso"))
        assertTrue(html.contains("https://www.soquarky.com"))
        assertTrue(html.contains("https://x.com/soquarky"))
    }
}
