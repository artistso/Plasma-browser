package com.plasmabrowser.app.modules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlasmaModuleRegistryTest {
    @Test
    fun registersBuiltinAndReservedSeams() {
        val registry = PlasmaModuleRegistry(
            tabs = object : TabHost {
                override fun currentTab(): TabSnapshot? = null
                override fun tabs(): List<TabSnapshot> = emptyList()
                override fun openTab(url: String, privateTab: Boolean) {}
                override fun closeTab(tabId: String) {}
                override fun selectTab(tabId: String) {}
            },
            page = object : PageHost {
                override fun currentPage(): PageContext? = null
                override fun evaluate(tabId: String, script: String, callback: (String?) -> Unit) = callback(null)
                override fun loadUrl(tabId: String, url: String) {}
            },
            network = object : NetworkHost {
                override fun observe(listener: (NetworkEvent) -> Unit) {}
            },
            automation = object : AutomationHost {
                override fun run(request: AutomationRequest) {}
            },
        )
        registerBuiltinModules(registry)
        assertNotNull(registry.module("plasma.engine"))
        assertNotNull(registry.module(IntegrationSeams.BLOODTYPE))
        assertNotNull(registry.module(IntegrationSeams.DNA))
        assertNotNull(registry.module(IntegrationSeams.RNA))
        assertNotNull(registry.module(IntegrationSeams.LUNG))
        assertTrue(IntegrationSeams.isReserved("lung"))
        assertEquals(8, registry.modules().size)
    }

    @Test
    fun dispatchesTabEventsToModules() {
        var opened = 0
        val registry = PlasmaModuleRegistry(
            tabs = object : TabHost {
                override fun currentTab(): TabSnapshot? = null
                override fun tabs(): List<TabSnapshot> = emptyList()
                override fun openTab(url: String, privateTab: Boolean) {}
                override fun closeTab(tabId: String) {}
                override fun selectTab(tabId: String) {}
            },
            page = object : PageHost {
                override fun currentPage(): PageContext? = null
                override fun evaluate(tabId: String, script: String, callback: (String?) -> Unit) = callback(null)
                override fun loadUrl(tabId: String, url: String) {}
            },
            network = object : NetworkHost {
                override fun observe(listener: (NetworkEvent) -> Unit) {}
            },
            automation = object : AutomationHost {
                override fun run(request: AutomationRequest) {}
            },
        )
        registry.register(object : PlasmaModule {
            override val id: String = "test.counter"
            override val displayName: String = "Counter"
            override fun onTabOpened(tab: TabSnapshot) {
                opened += 1
            }
        })
        registry.dispatchTabOpened(TabSnapshot("1", "https://example.com", "Example", false))
        assertEquals(1, opened)
    }
}
