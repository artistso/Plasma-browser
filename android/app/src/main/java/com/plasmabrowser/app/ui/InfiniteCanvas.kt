package com.plasmabrowser.app.ui

import android.view.ViewGroup
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.plasmabrowser.app.browser.BrowserTab
import com.plasmabrowser.app.browser.CanvasMode
import com.plasmabrowser.app.browser.PlasmaWebView
import com.plasmabrowser.app.canvas.CameraState
import com.plasmabrowser.app.canvas.TabFrame
import com.plasmabrowser.app.ui.theme.DeepNavy
import com.plasmabrowser.app.ui.theme.GridLine
import com.plasmabrowser.app.ui.theme.IceBlue
import com.plasmabrowser.app.ui.theme.Navy
import com.plasmabrowser.app.ui.theme.PlasmaBlue
import kotlin.math.roundToInt

@Composable
fun InfiniteCanvas(
    tabs: List<BrowserTab>,
    frames: List<TabFrame>,
    selectedTabId: String,
    camera: CameraState,
    canvasMode: CanvasMode,
    holderFor: (BrowserTab) -> PlasmaWebView,
    onSelectTab: (String) -> Unit,
    onFocusTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onMoveTab: (String, Float, Float) -> Unit,
    onPan: (Float, Float) -> Unit,
    onZoom: (Float, Float, Float) -> Unit,
) {
    val density = LocalDensity.current.density
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepNavy)
            .pointerInput(camera, canvasMode) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size >= 2) {
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val centroid = event.calculateCentroid()
                            if (zoom != 1f) {
                                onZoom(centroid.x / density, centroid.y / density, zoom)
                            }
                            if (pan != Offset.Zero) {
                                onPan(pan.x / density, pan.y / density)
                            }
                            pressed.forEach { if (it.positionChanged()) it.consume() }
                        } else if (pressed.size == 1 && canvasMode == CanvasMode.Overview) {
                            val change = pressed.first()
                            val delta = change.position - change.previousPosition
                            if (delta != Offset.Zero) {
                                onPan(delta.x / density, delta.y / density)
                                change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 64f * camera.scale * density
            if (step >= 18f) {
                val originX = -((camera.x * camera.scale * density) % step)
                val originY = -((camera.y * camera.scale * density) % step)
                var x = originX
                while (x < size.width) {
                    drawLine(GridLine, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = originY
                while (y < size.height) {
                    drawLine(GridLine, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }
        }

        tabs.forEach { tab ->
            key(tab.id) {
            val frame = frames.firstOrNull { it.tabId == tab.id }
            if (frame != null) {
            val screenX = camera.worldToScreenX(frame.x)
            val screenY = camera.worldToScreenY(frame.y)
            val selected = tab.id == selectedTabId
            val interactive = canvasMode == CanvasMode.Focus && selected
            Column(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (screenX * density).roundToInt(),
                            (screenY * density).roundToInt(),
                        )
                    }
                    .requiredSize(frame.width.dp, frame.height.dp)
                    .graphicsLayer {
                        scaleX = camera.scale
                        scaleY = camera.scale
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                    .shadow(if (selected) 18.dp else 8.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) IceBlue else PlasmaBlue.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(18.dp),
                    )
                    .background(Navy),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TabFrame.TITLE_BAR.dp)
                        .background(if (selected) PlasmaBlue.copy(alpha = 0.28f) else Navy)
                        .pointerInput(tab.id, camera.scale) {
                            detectTapGestures(
                                onTap = { onSelectTab(tab.id) },
                                onDoubleTap = { onFocusTab(tab.id) },
                            )
                        }
                        .pointerInput(tab.id, camera.scale) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                onMoveTab(tab.id, drag.x / density / camera.scale, drag.y / density / camera.scale)
                            }
                        }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tab.title.ifBlank { "New tab" },
                        color = IceBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onCloseTab(tab.id) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close tab", tint = IceBlue)
                    }
                }
                if (tab.isLoading) {
                    LinearProgressIndicator(
                        progress = { tab.progress.coerceIn(0, 100) / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = IceBlue,
                    )
                }
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .pointerInput(tab.id, canvasMode) {
                            detectTapGestures(
                                onTap = {
                                    if (canvasMode == CanvasMode.Overview) onFocusTab(tab.id)
                                    else onSelectTab(tab.id)
                                },
                                onDoubleTap = { onFocusTab(tab.id) },
                            )
                        },
                    factory = { holderFor(tab) },
                    update = { holder ->
                        if (holder.parent != null && holder.layoutParams == null) {
                            holder.layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                        holder.setInteractive(interactive)
                    },
                )
            }
            }
            }
        }
    }
}
