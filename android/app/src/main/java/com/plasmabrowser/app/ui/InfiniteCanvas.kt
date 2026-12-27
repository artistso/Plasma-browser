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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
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
import com.plasmabrowser.app.canvas.CanvasMath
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
    onResizeTab: (String, Float, Float) -> Unit,
    onPan: (Float, Float) -> Unit,
    onZoom: (Float, Float, Float) -> Unit,
) {
    val density = LocalDensity.current.density
    val cameraState = rememberUpdatedState(camera)
    val framesState = rememberUpdatedState(frames)
    val modeState = rememberUpdatedState(canvasMode)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepNavy)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val downX = down.position.x / density
                    val downY = down.position.y / density
                    val slop = viewConfiguration.touchSlop
                    var draggingCanvas = false
                    var multiTouch = false
                    var stillPressed: Boolean
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.filter { it.pressed }
                        val currentCamera = cameraState.value
                        val currentFrames = framesState.value
                        val currentMode = modeState.value
                        if (pressed.size >= 2) {
                            multiTouch = true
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
                        } else if (!multiTouch && pressed.size == 1) {
                            val change = pressed.first()
                            val travel = (change.position - down.position).getDistance()
                            val onTitle = CanvasMath.hitTitle(currentFrames, currentCamera, downX, downY) != null
                            val onWindow = CanvasMath.hitFrame(currentFrames, currentCamera, downX, downY) != null
                            val panEmptyOrOverview = currentMode == CanvasMode.Overview || !onWindow
                            if (!onTitle && panEmptyOrOverview && travel > slop) {
                                draggingCanvas = true
                            }
                            if (draggingCanvas) {
                                val delta = change.position - change.previousPosition
                                if (delta != Offset.Zero) {
                                    onPan(delta.x / density, delta.y / density)
                                    change.consume()
                                }
                            }
                        }
                        stillPressed = event.changes.any { it.pressed }
                    } while (stillPressed)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val liveCamera = camera
            val minor = 64f * liveCamera.scale * density
            val major = minor * 4f
            fun drawGrid(step: Float, stroke: Float, color: androidx.compose.ui.graphics.Color) {
                if (step < 14f) return
                val originX = -((liveCamera.x * liveCamera.scale * density) % step)
                val originY = -((liveCamera.y * liveCamera.scale * density) % step)
                var x = originX
                while (x < size.width) {
                    drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
                    x += step
                }
                var y = originY
                while (y < size.height) {
                    drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
                    y += step
                }
            }
            drawGrid(minor, 1f, GridLine)
            drawGrid(major, 1.6f, PlasmaBlue.copy(alpha = 0.28f))
        }

        tabs.forEach { tab ->
            key(tab.id) {
                val frame = frames.firstOrNull { it.tabId == tab.id }
                if (frame != null) {
                    val screenX = camera.worldToScreenX(frame.x)
                    val screenY = camera.worldToScreenY(frame.y)
                    val selected = tab.id == selectedTabId
                    val interactive = canvasMode == CanvasMode.Focus && selected
                    val scale = camera.scale
                    val titleHeight = (TabFrame.TITLE_BAR * scale).coerceAtLeast(30f)
                    Column(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (screenX * density).roundToInt(),
                                    (screenY * density).roundToInt(),
                                )
                            }
                            .requiredSize((frame.width * scale).dp, (frame.height * scale).dp)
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
                                .height(titleHeight.dp)
                                .background(if (selected) PlasmaBlue.copy(alpha = 0.28f) else Navy)
                                .pointerInput(tab.id) {
                                    detectTapGestures(
                                        onTap = { onSelectTab(tab.id) },
                                        onDoubleTap = { onFocusTab(tab.id) },
                                    )
                                }
                                .pointerInput(tab.id) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        val liveScale = cameraState.value.scale
                                        onMoveTab(tab.id, drag.x / density / liveScale, drag.y / density / liveScale)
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
                                fontSize = (14f * scale).coerceIn(11f, 18f).sp,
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
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            AndroidView(
                                modifier = Modifier
                                    .fillMaxSize()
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
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(28.dp)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(PlasmaBlue.copy(alpha = 0.85f))
                                    .pointerInput(tab.id) {
                                        detectDragGestures { change, drag ->
                                            change.consume()
                                            val liveScale = cameraState.value.scale
                                            onResizeTab(
                                                tab.id,
                                                drag.x / density / liveScale,
                                                drag.y / density / liveScale,
                                            )
                                        }
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}
