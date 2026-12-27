package com.plasmabrowser.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.plasmabrowser.app.browser.BrowserTab
import com.plasmabrowser.app.browser.UrlResolver
import com.plasmabrowser.app.ui.theme.PlasmaCyan
import com.plasmabrowser.app.ui.theme.PlasmaViolet

@Composable
fun AddressBar(
    tab: BrowserTab?,
    addressText: String,
    bookmarked: Boolean,
    focusRequester: FocusRequester,
    onAddressChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleDesktop: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenEngine: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val loading = tab?.isLoading == true
    val secure = UrlResolver.isSecure(tab?.url.orEmpty())
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, enabled = tab?.canGoBack == true) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            IconButton(onClick = onForward, enabled = tab?.canGoForward == true) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
            }
            IconButton(onClick = onReloadOrStop) {
                Icon(
                    if (loading) Icons.Filled.Close else Icons.Filled.Refresh,
                    contentDescription = if (loading) "Stop" else "Reload",
                )
            }
            OutlinedTextField(
                value = addressText,
                onValueChange = onAddressChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                singleLine = true,
                placeholder = { Text("Search or enter address") },
                leadingIcon = {
                    Icon(
                        imageVector = if (secure) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        contentDescription = if (secure) "HTTPS" else "Not HTTPS",
                        tint = if (secure) PlasmaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PlasmaViolet,
                    unfocusedBorderColor = Color(0xFF2C2740),
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
            IconButton(onClick = onToggleDesktop) {
                Icon(
                    Icons.Filled.DesktopWindows,
                    contentDescription = "Desktop site",
                    tint = if (tab?.desktopSite == true) PlasmaCyan else MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(onClick = onToggleBookmark) {
                Icon(
                    if (bookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = "Bookmark",
                    tint = if (bookmarked) PlasmaViolet else MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(onClick = onOpenEngine) {
                Icon(Icons.Filled.Science, contentDescription = "Plasma Engine", tint = PlasmaCyan)
            }
            IconButton(onClick = onOpenHistory) {
                Icon(Icons.Filled.History, contentDescription = "History")
            }
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Menu")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text("Bookmarks") }, onClick = { menuOpen = false; onOpenBookmarks() })
                DropdownMenuItem(text = { Text("Downloads") }, onClick = { menuOpen = false; onOpenDownloads() })
                DropdownMenuItem(text = { Text("History") }, onClick = { menuOpen = false; onOpenHistory() })
                DropdownMenuItem(text = { Text("Plasma Engine") }, onClick = { menuOpen = false; onOpenEngine() })
                DropdownMenuItem(text = { Text("Settings") }, onClick = { menuOpen = false; onOpenSettings() })
            }
        }
        if (loading) {
            LinearProgressIndicator(
                progress = { ((tab?.progress ?: 0).coerceIn(0, 100)) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = PlasmaCyan,
                trackColor = Color.Transparent,
            )
        }
    }
}
