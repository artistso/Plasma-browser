package com.plasmabrowser.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.plasmabrowser.app.browser.Bookmark
import com.plasmabrowser.app.browser.DownloadItem
import com.plasmabrowser.app.browser.HistoryEntry
import com.plasmabrowser.app.browser.LibraryPane
import com.plasmabrowser.app.ui.theme.PlasmaCyan

@Composable
fun LibraryDrawer(
    pane: LibraryPane,
    bookmarks: List<Bookmark>,
    history: List<HistoryEntry>,
    downloads: List<DownloadItem>,
    onOpenUrl: (String) -> Unit,
    onClearHistory: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(16.dp),
    ) {
        Text(
            text = when (pane) {
                LibraryPane.Bookmarks -> "Bookmarks"
                LibraryPane.History -> "History"
                LibraryPane.Downloads -> "Downloads"
            },
            style = MaterialTheme.typography.titleLarge,
            color = PlasmaCyan,
        )
        TextButton(onClick = onClose) { Text("Close") }
        if (pane == LibraryPane.History) {
            TextButton(onClick = onClearHistory) { Text("Clear history") }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            when (pane) {
                LibraryPane.Bookmarks -> items(bookmarks, key = { it.url }) { item ->
                    LibraryRow(item.title, item.url) { onOpenUrl(item.url) }
                }
                LibraryPane.History -> items(history, key = { it.url + it.visitedAt }) { item ->
                    LibraryRow(item.title, item.url) { onOpenUrl(item.url) }
                }
                LibraryPane.Downloads -> items(downloads, key = { it.id }) { item ->
                    LibraryRow(item.fileName, item.status + " · " + item.url) { onOpenUrl(item.url) }
                }
            }
        }
    }
}

@Composable
private fun LibraryRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        Text(title.ifBlank { subtitle }, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
