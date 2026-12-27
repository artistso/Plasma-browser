package com.plasmabrowser.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.plasmabrowser.app.browser.BrowserTab
import com.plasmabrowser.app.browser.CanvasMode
import com.plasmabrowser.app.browser.UrlResolver
import com.plasmabrowser.app.ui.theme.IceBlue
import com.plasmabrowser.app.ui.theme.Navy
import com.plasmabrowser.app.ui.theme.NavyRaised
import com.plasmabrowser.app.ui.theme.PlasmaBlue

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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Text(
                text = "$tabCount",
                color = IceBlue,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Navy.copy(alpha = 0.82f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (addressOpen) {
                OutlinedTextField(
                    value = addressText,
                    onValueChange = onAddressChange,
                    modifier = Modifier
                        .fillMaxWidth()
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
            if (toolsOpen) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Puck(Icons.Filled.Add, "New tab", onNewTab)
                    Puck(Icons.Outlined.VisibilityOff, "Private tab", onNewPrivateTab)
                    Puck(Icons.Filled.Bookmark, "Bookmarks", onOpenBookmarks, active = bookmarked)
                    Puck(Icons.Filled.History, "History", onOpenHistory)
                    Puck(Icons.Filled.Science, "Plasma Engine", onOpenEngine)
                    Puck(Icons.Filled.Settings, "Settings", onOpenSettings)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Puck(Icons.Filled.MoreHoriz, "Downloads", onOpenDownloads)
                    Puck(Icons.Filled.Bookmark, "Toggle bookmark", onToggleBookmark, active = bookmarked)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Puck(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack, active = tab?.canGoBack == true)
                    Puck(Icons.AutoMirrored.Filled.ArrowForward, "Forward", onForward, active = tab?.canGoForward == true)
                    Puck(
                        if (tab?.isLoading == true) Icons.Filled.Close else Icons.Filled.Refresh,
                        if (tab?.isLoading == true) "Stop" else "Reload",
                        onReloadOrStop,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Puck(Icons.Filled.Search, "Address", onToggleAddress, active = addressOpen)
                    Puck(
                        Icons.Filled.GridView,
                        if (canvasMode == CanvasMode.Overview) "Focus tab" else "Canvas overview",
                        onToggleOverview,
                        active = canvasMode == CanvasMode.Overview,
                    )
                    Puck(Icons.Filled.MoreHoriz, "Tools", onToggleTools, active = toolsOpen)
                }
            }
        }
    }
}
