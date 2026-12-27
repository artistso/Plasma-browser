package com.plasmabrowser.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.plasmabrowser.app.browser.BrowserTab
import com.plasmabrowser.app.ui.theme.PlasmaCyan
import com.plasmabrowser.app.ui.theme.PlasmaViolet
import com.plasmabrowser.app.ui.theme.SlateRaised

@Composable
fun TabStrip(
    tabs: List<BrowserTab>,
    selectedTabId: String,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val selected = tab.id == selectedTabId
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) SlateRaised else MaterialTheme.colorScheme.surface)
                        .clickable { onSelect(tab.id) }
                        .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
                        .widthIn(min = 120.dp, max = 220.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (tab.isPrivate) {
                        Icon(
                            imageVector = Icons.Outlined.VisibilityOff,
                            contentDescription = "Private",
                            tint = PlasmaViolet,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(14.dp),
                        )
                    }
                    Text(
                        text = tab.title.ifBlank { "New tab" },
                        color = if (selected) PlasmaCyan else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onClose(tab.id) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close tab", modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(SlateRaised)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text("${tabs.size}", color = PlasmaCyan, fontSize = 12.sp)
        }
        IconButton(onClick = onNewTab) {
            Icon(Icons.Filled.Add, contentDescription = "New tab", tint = PlasmaCyan)
        }
        IconButton(onClick = onNewPrivateTab) {
            Icon(Icons.Outlined.VisibilityOff, contentDescription = "New private tab", tint = PlasmaViolet)
        }
    }
}
