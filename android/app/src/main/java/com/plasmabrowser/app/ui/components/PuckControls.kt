package com.plasmabrowser.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.plasmabrowser.app.browser.BrowserTab
import com.plasmabrowser.app.browser.CanvasMode
import com.plasmabrowser.app.browser.UrlResolver
import com.plasmabrowser.app.ui.theme.IceBlue
import com.plasmabrowser.app.ui.theme.Navy
import com.plasmabrowser.app.ui.theme.NavyRaised
import com.plasmabrowser.app.ui.theme.PlasmaBlue
import kotlin.math.roundToInt

@Composable
fun Puck(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(58.dp)
            .shadow(12.dp, CircleShape)
            .clip(CircleShape)
            .background(if (active) PlasmaBlue else NavyRaised)
            .border(1.dp, if (active) IceBlue else Color(0xFF1E4A7A), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = if (active) Color.White else IceBlue)
    }
}

@Composable
fun CanvasPucks(
    tab: BrowserTab?,
    tabCount: Int,
    canvasMode: CanvasMode,
    addressOpen: Boolean,
    addressText: String,
    bookmarked: Boolean,
    toolsOpen: Boolean,
    focusRequester: FocusRequester,
    onAddressChange: (String) -> Unit,
    onSubmitAddress: () -> Unit,
    onToggleAddress: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onToggleOverview: () -> Unit,
    onToggleTools: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenEngine: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var leftOffset by remember { mutableStateOf(Offset.Zero) }
    var rightOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = "$tabCount",
            color = IceBlue,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(12.dp))
                .background(Navy.copy(alpha = 0.82f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        )

        PuckCluster(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset { IntOffset(leftOffset.x.roundToInt(), leftOffset.y.roundToInt()) },
            onDrag = { leftOffset += it },
        ) {
            Puck(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack, active = tab?.canGoBack == true)
            Puck(Icons.AutoMirrored.Filled.ArrowForward, "Forward", onForward, active = tab?.canGoForward == true)
            Puck(
                if (tab?.isLoading == true) Icons.Filled.Close else Icons.Filled.Refresh,
                if (tab?.isLoading == true) "Stop" else "Reload",
                onReloadOrStop,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset { IntOffset(rightOffset.x.roundToInt(), rightOffset.y.roundToInt()) },
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (toolsOpen) {
                PuckCluster(onDrag = { rightOffset += it }) {
                    Puck(Icons.Outlined.VisibilityOff, "Private tab", onNewPrivateTab)
                    Puck(Icons.Filled.Bookmark, "Toggle bookmark", onToggleBookmark, active = bookmarked)
                    Puck(Icons.Filled.History, "History", onOpenHistory)
                    Puck(Icons.Outlined.FileDownload, "Downloads", onOpenDownloads)
                    Puck(Icons.Filled.Science, "Plasma Engine", onOpenEngine)
                    Puck(Icons.Filled.Settings, "Settings", onOpenSettings)
                }
                Puck(Icons.Filled.Bookmark, "Bookmarks", onOpenBookmarks, active = bookmarked)
            }
            PuckCluster(onDrag = { rightOffset += it }) {
                Puck(Icons.Filled.Search, "Address", onToggleAddress, active = addressOpen)
                Puck(Icons.Filled.Add, "New tab", onNewTab)
                Puck(
                    Icons.Filled.GridView,
                    if (canvasMode == CanvasMode.Overview) "Focus tab" else "Canvas overview",
                    onToggleOverview,
                    active = canvasMode == CanvasMode.Overview,
                )
                Puck(Icons.Filled.MoreHoriz, "Tools", onToggleTools, active = toolsOpen)
            }
        }

        if (addressOpen) {
            OutlinedTextField(
                value = addressText,
                onValueChange = onAddressChange,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.62f)
                    .padding(bottom = 84.dp)
                    .focusRequester(focusRequester),
                singleLine = true,
                placeholder = { Text("Search or enter address") },
                leadingIcon = {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = if (UrlResolver.isSecure(tab?.url.orEmpty())) "HTTPS" else "Search",
                        tint = IceBlue,
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmitAddress() }),
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PlasmaBlue,
                    unfocusedBorderColor = Color(0xFF1E4A7A),
                    focusedContainerColor = Navy,
                    unfocusedContainerColor = Navy,
                ),
            )
        }
    }
}

@Composable
private fun PuckCluster(
    onDrag: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(Navy.copy(alpha = 0.55f))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(NavyRaised)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        onDrag(drag)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.DragIndicator, contentDescription = "Move pucks", tint = IceBlue)
        }
        content()
    }
}
