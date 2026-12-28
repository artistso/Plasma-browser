package com.plasmabrowser.app

import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plasmabrowser.app.browser.BrowserViewModel
import com.plasmabrowser.app.browser.UrlResolver
import com.plasmabrowser.app.ui.BrowserScreen
import com.plasmabrowser.app.ui.theme.PlasmaPalettes
import com.plasmabrowser.app.ui.theme.PlasmaTheme

class MainActivity : ComponentActivity() {
    private val viewModel: BrowserViewModel by viewModels()
    private val addressFocusRequester = FocusRequester()
    private lateinit var fullscreenContainer: FrameLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
        fullscreenContainer = FrameLayout(this).apply {
            visibility = View.GONE
            setBackgroundColor(0xFF050B14.toInt())
        }
        intent?.dataString?.let { incoming ->
            if (incoming.startsWith("http")) {
                viewModel.navigate(viewModel.uiState.value.selectedTabId, incoming)
            }
        }
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val palette = PlasmaPalettes.byId(state.themeId)
            PlasmaTheme(palette = palette) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        BrowserScreen(
                            viewModel = viewModel,
                            addressFocusRequester = addressFocusRequester,
                            fullscreenContainer = fullscreenContainer,
                        )
                        AndroidView(
                            factory = { fullscreenContainer },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (event.isCtrlPressed) {
            when (keyCode) {
                KeyEvent.KEYCODE_T -> {
                    viewModel.openTab()
                    return true
                }
                KeyEvent.KEYCODE_W -> {
                    viewModel.closeTab(viewModel.uiState.value.selectedTabId)
                    return true
                }
                KeyEvent.KEYCODE_L -> {
                    viewModel.setAddressOpen(true)
                    addressFocusRequester.requestFocus()
                    return true
                }
                KeyEvent.KEYCODE_R -> {
                    val tab = viewModel.uiState.value.selectedTab
                    if (tab != null) {
                        viewModel.navigate(tab.id, tab.url.ifBlank { UrlResolver.HOME_URL })
                    }
                    return true
                }
            }
        }
        if (keyCode == KeyEvent.KEYCODE_BACK && fullscreenContainer.visibility == View.VISIBLE) {
            fullscreenContainer.removeAllViews()
            fullscreenContainer.visibility = View.GONE
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onStop() {
        viewModel.persistWorkspace()
        super.onStop()
    }
}
