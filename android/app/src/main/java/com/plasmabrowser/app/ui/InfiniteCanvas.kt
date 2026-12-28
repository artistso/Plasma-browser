package com.plasmabrowser.app.ui

import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView
import com.plasmabrowser.app.browser.BrowserTab
import com.plasmabrowser.app.browser.CanvasLayerId
import com.plasmabrowser.app.browser.CanvasLayerState
import com.plasmabrowser.app.browser.CanvasLayers
import com.plasmabrowser.app.browser.CanvasMode
import com.plasmabrowser.app.browser.HistoryTimelineState
import com.plasmabrowser.app.browser.PlasmaWebView
import com.plasmabrowser.app.browser.StickyNode
import com.plasmabrowser.app.browser.StudioBrush
import com.plasmabrowser.app.browser.SynapseEdge
import com.plasmabrowser.app.browser.WorldStroke
import com.plasmabrowser.app.canvas.CameraState
import com.plasmabrowser.app.canvas.CanvasMath
import com.plasmabrowser.app.canvas.QuadrantMath
import com.plasmabrowser.app.canvas.RadialQuadrant
import com.plasmabrowser.app.canvas.TabFrame
import com.plasmabrowser.app.hud.HudCatalog
import com.plasmabrowser.app.studio.StudioInkLayer
import com.plasmabrowser.app.ui.liquid.AnimatedNodeConnectorsOverlay
import com.plasmabrowser.app.ui.liquid.CytoplasmField
import com.plasmabrowser.app.ui.liquid.PlasmaCellMembrane
import com.plasmabrowser.app.ui.theme.IceBlue
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette
import com.plasmabrowser.app.ui.theme.OrbitronFamily
import kotlin.math.roundToInt

@Composable
fun InfiniteCanvas(
    tabs: List<BrowserTab>,
    frames: List<TabFrame>,
    selectedTabId: String,
    camera: CameraState,
    canvasMode: CanvasMode,
    edges: List<SynapseEdge>,
    stickies: List<StickyNode>,
    strokes: List<WorldStroke>,
    snapshots: Map<String, Bitmap>,
    studioActive: Boolean,
    fingerDraw: Boolean,
    annotateCells: Boolean,
    studioBrush: StudioBrush,
    brushColor: Color,
    brushSize: Float,
    connectingFromId: String?,
    viewportWidth: Float,
    viewportHeight: Float,
    layers: List<CanvasLayerState>,
    onionSkin: Boolean,
    timelines: Map<String, HistoryTimelineState>,
    holderFor: (BrowserTab) -> PlasmaWebView,
    onSelectTab: (String) -> Unit,
    onFocusTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onRetryTab: (String) -> Unit,
    onMoveTab: (String, Double, Double) -> Unit,
    onResizeTab: (String, Double, Double) -> Unit,
    onToggleMembrane: (String) -> Unit,
    onCycleCategory: (String) -> Unit,
    onBeginConnect: (String) -> Unit,
    onCompleteConnect: (String) -> Unit,
    onToggleTabPin: (String) -> Unit,
    onSettleTabDrag: (String) -> Unit,
    onPan: (Float, Float) -> Unit,
    onZoom: (Float, Float, Float) -> Unit,
    onRotate: (Float) -> Unit,
    onGestureSettled: () -> Unit,
    onStroke: (WorldStroke) -> Unit,
    onEraseAt: (Double, Double) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
) {
    val density = LocalDensity.current.density
    val palette = LocalPlasmaPalette.current
    val cameraState = rememberUpdatedState(camera)
    val framesState = rememberUpdatedState(frames)
    val modeState = rememberUpdatedState(canvasMode)
    val studioState = rememberUpdatedState(studioActive)
    val fingerDrawState = rememberUpdatedState(fingerDraw)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.cytoplasm)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val downX = down.position.x / density
                    val downY = down.position.y / density
                    val slop = viewConfiguration.touchSlop
                    val stylus = down.type == PointerType.Stylus || down.type == PointerType.Eraser
                    var draggingCanvas = false
                    var multiTouch = false
                    var tapCountHint = 1
                    var gestureTravel = 0f
                    var stillPressed: Boolean
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.filter { it.pressed }
                        val currentCamera = cameraState.value
                        val currentFrames = framesState.value
                        val currentMode = modeState.value
                        tapCountHint = maxOf(tapCountHint, pressed.size)
                        if (pressed.size >= 2) {
                            multiTouch = true
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val rotation = event.calculateRotation()
                            val centroid = event.calculateCentroid()
                            gestureTravel += pan.getDistance() + kotlin.math.abs(zoom - 1f) * 80f + kotlin.math.abs(rotation)
                            if (zoom != 1f) {
                                onZoom(centroid.x / density, centroid.y / density, zoom)
                            }
                            if (pan != Offset.Zero) {
                                onPan(pan.x / density, pan.y / density)
                            }
                            if (rotation != 0f) {
                                onRotate(rotation)
                            }
                            pressed.forEach { if (it.positionChanged()) it.consume() }
                        } else if (!multiTouch && pressed.size == 1) {
                            val change = pressed.first()
                            val travel = (change.position - down.position).getDistance()
                            val onTitle = CanvasMath.hitTitle(currentFrames, currentCamera, downX, downY) != null
                            val onWindow = CanvasMath.hitFrame(currentFrames, currentCamera, downX, downY) != null
                            val drawing = studioState.value && (stylus || fingerDrawState.value) && !onTitle
                            val panEmptyOrOverview = currentMode == CanvasMode.Overview || !onWindow
                            if (!drawing && !onTitle && panEmptyOrOverview && travel > slop) {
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
                    if (multiTouch && gestureTravel < 18f && tapCountHint == 2) onUndo()
                    if (multiTouch && gestureTravel < 18f && tapCountHint >= 3) onRedo()
                    onGestureSettled()
                }
            },
    ) {
        if (CanvasLayers.isVisible(layers, CanvasLayerId.CYTOPLASM)) {
            CytoplasmField(camera = camera, density = density)
        }
        if (CanvasLayers.isVisible(layers, CanvasLayerId.INK)) {
            StudioInkLayer(
                camera = camera,
                density = density,
                strokes = strokes.filter { it.layer == 0 },
                studioActive = studioActive && !annotateCells,
                fingerDraw = fingerDraw,
                brush = studioBrush,
                brushColor = brushColor,
                brushSize = brushSize,
                onWorldStroke = onStroke,
                onEraseAt = onEraseAt,
            )
        }
        if (CanvasLayers.isVisible(layers, CanvasLayerId.SYNAPSES)) {
            AnimatedNodeConnectorsOverlay(
                frames = frames,
                edges = edges,
                categories = tabs.associate { it.id to it.category },
                camera = camera,
                density = density,
            )
        }

        if (CanvasLayers.isVisible(layers, CanvasLayerId.WEB_TABS)) tabs.forEach { tab ->
            key(tab.id) {
                val frame = frames.firstOrNull { it.tabId == tab.id }
                if (frame != null && frame.intersectsViewport(camera, viewportWidth, viewportHeight)) {
                    val selected = tab.id == selectedTabId
                    val interactive = canvasMode == CanvasMode.Focus && selected && !studioActive
                    val scale = camera.scale
                    val center = camera.worldToScreen(frame.centerX, frame.centerY)
                    val screenX = center.x.toFloat() - (frame.width * scale).toFloat() / 2f
                    val screenY = center.y.toFloat() - (frame.height * scale).toFloat() / 2f
                    val lod = scale < CameraState.LOD_SCALE
                    val diameter = (frame.width * scale).toFloat()
                    val timeline = timelines[tab.id]
                    val onion = onionSkin && timeline?.comparing == true && !interactive
                    val rimFraction = TabFrame.RIM_INNER_FRACTION.toFloat()
                    PlasmaCellMembrane(
                        category = tab.category,
                        isStreamingOrLoading = tab.isLoading,
                        progress = tab.progress,
                        selected = selected,
                        pinned = tab.pinned,
                        modifier = Modifier
                            .offset {
                                IntOffset((screenX * density).roundToInt(), (screenY * density).roundToInt())
                            }
                            .requiredSize(diameter.dp)
                            .graphicsLayer { rotationZ = camera.rotationDeg }
                            .semantics {
                                contentDescription = "Cell: ${tab.title}"
                                customActions = listOf(
                                    CustomAccessibilityAction("Focus Cell") { onFocusTab(tab.id); true },
                                    CustomAccessibilityAction(if (tab.pinned) "Unpin Cell" else "Pin Cell") { onToggleTabPin(tab.id); true },
                                    CustomAccessibilityAction("Connect Cell") { onBeginConnect(tab.id); true },
                                    CustomAccessibilityAction("Change Cell category") { onCycleCategory(tab.id); true },
                                    CustomAccessibilityAction("Close Cell") { onCloseTab(tab.id); true },
                                )
                            }
                            .pointerInput(tab.id, tab.pinned, connectingFromId, selected, interactive) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    val pivot = Offset(size.width / 2f, size.height / 2f)
                                    val radius = minOf(size.width, size.height) / 2f
                                    val offset = down.position - pivot
                                    if (interactive && kotlin.math.abs(offset.x) <= size.width * 0.35f &&
                                        kotlin.math.abs(offset.y) <= size.height * 0.35f) return@awaitEachGesture
                                    val hit = QuadrantMath.hit(offset.x, offset.y, radius, rimFraction)
                                    if (!hit.onRim || hit.radius > radius) return@awaitEachGesture
                                    down.consume()
                                    var travel = 0f
                                    var lastTime = down.uptimeMillis
                                    var cancelled = false
                                    var pressed: Boolean
                                    do {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        if (event.changes.count { it.pressed } > 1) { cancelled = true; break }
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        val delta = change.position - change.previousPosition
                                        travel += delta.getDistance()
                                        lastTime = change.uptimeMillis
                                        if (change.pressed && travel > viewConfiguration.touchSlop) {
                                            val live = cameraState.value
                                            if (hit.quadrant == RadialQuadrant.SOUTH) {
                                                // The south quadrant varies radius along its local vertical axis.
                                                val diameterDelta = delta.y * 2f / density / live.scale
                                                onResizeTab(tab.id, diameterDelta.toDouble(), diameterDelta.toDouble())
                                            } else if (!tab.pinned) {
                                                // Pointer coordinates are already in the rotated Cell's local space.
                                                onMoveTab(tab.id, (delta.x / density / live.scale).toDouble(),
                                                    (delta.y / density / live.scale).toDouble())
                                            }
                                        }
                                        change.consume()
                                        pressed = change.pressed
                                    } while (pressed)
                                    if (travel > viewConfiguration.touchSlop) onSettleTabDrag(tab.id)
                                    if (!cancelled && travel <= viewConfiguration.touchSlop) {
                                        if (connectingFromId != null) onCompleteConnect(tab.id)
                                        else if (lastTime - down.uptimeMillis > 500L) onBeginConnect(tab.id)
                                        else if (!selected) onFocusTab(tab.id)
                                        else when (hit.quadrant) {
                                            RadialQuadrant.EAST -> onFocusTab(tab.id)
                                            RadialQuadrant.WEST -> onToggleTabPin(tab.id)
                                            RadialQuadrant.NORTH -> onCloseTab(tab.id)
                                            RadialQuadrant.SOUTH -> onSelectTab(tab.id)
                                        }
                                    }
                                }
                            },
                    ) {
                        val snapshot = snapshots[tab.id]
                        // The spread is a lens, not a collection of rectangular browser windows.
                        // A focused site keeps its readable viewport within the inscribed safe area.
                        Box(
                            modifier = Modifier.align(Alignment.Center)
                                .fillMaxSize(if (interactive) 0.70f else 0.93f)
                                .clip(if (interactive) RoundedCornerShape(percent = 8) else CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            val failure = tab.navigationFailure
                            if (failure != null) {
                                // Native state, not an HTML page with the failed site's origin.
                                Column(
                                    modifier = Modifier.fillMaxSize()
                                        .background(palette.navy)
                                        .then(if (interactive) Modifier else Modifier.pointerInput(tab.id, connectingFromId) {
                                            detectTapGestures(onTap = {
                                                if (connectingFromId != null) onCompleteConnect(tab.id) else onFocusTab(tab.id)
                                            })
                                        })
                                        .padding(if (diameter < 260f) 8.dp else 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text("Couldn't load Cell", color = palette.ink,
                                        fontWeight = FontWeight.SemiBold, fontSize = if (interactive) 18.sp else 12.sp,
                                        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (interactive) {
                                        Text(failure.reason.explanation, color = palette.muted,
                                            fontSize = 13.sp, textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(top = 8.dp))
                                        Text(failure.url, color = palette.ink, fontSize = 12.sp,
                                            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 8.dp))
                                        if (failure.canRetry) {
                                            TextButton(onClick = { onRetryTab(tab.id) }) {
                                                Text("Retry", color = palette.accent)
                                            }
                                        }
                                    }
                                }
                            } else if (!interactive && (snapshot != null || lod)) {
                                if (snapshot != null) {
                                    Image(snapshot.asImageBitmap(), contentDescription = null,
                                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                }
                                Box(
                                    modifier = Modifier.fillMaxSize()
                                        .background(Brush.verticalGradient(listOf(
                                            palette.cytoplasm.copy(alpha = 0.10f), Color.Transparent,
                                            palette.cytoplasm.copy(alpha = 0.70f))))
                                        .pointerInput(tab.id, connectingFromId) {
                                            detectTapGestures(
                                                onTap = { if (connectingFromId != null) onCompleteConnect(tab.id) else onFocusTab(tab.id) },
                                                onDoubleTap = { onFocusTab(tab.id) },
                                            )
                                        },
                                )
                                if (lod || snapshot == null) {
                                    Text(tab.title.ifBlank { "Cell" }, color = palette.ink,
                                        fontWeight = FontWeight.Medium, fontSize = 12.sp,
                                        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(16.dp))
                                }
                            } else {
                                AndroidView(
                                    modifier = Modifier.fillMaxSize()
                                        .pointerInput(tab.id, canvasMode, interactive) {
                                            if (!interactive) detectTapGestures(onTap = {
                                                if (connectingFromId != null) onCompleteConnect(tab.id)
                                                else onFocusTab(tab.id)
                                            }, onDoubleTap = { onFocusTab(tab.id) })
                                        },
                                    factory = { holderFor(tab) },
                                    update = { holder ->
                                        holder.setLensViewport(round = !interactive)
                                        holder.setInteractive(interactive)
                                    },
                                )
                            }
                            if (failure == null && onion && snapshot != null) {
                                Image(snapshot.asImageBitmap(), contentDescription = "Onion skin comparison",
                                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                                    alpha = timeline?.onionOpacity ?: 0.38f)
                            }
                        }
                        if (!lod && diameter >= 180f) {
                            val top = (diameter * 0.10f).dp
                            Text(
                                text = tab.title.ifBlank { "Cell" },
                                color = palette.ink,
                                fontWeight = FontWeight.Medium,
                                fontSize = (14f * scale).coerceIn(12f, 20f).sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.TopCenter)
                                    .padding(top = top)
                                    .widthIn(max = (diameter * 0.55f).dp)
                                    .clip(CircleShape).background(palette.cytoplasm.copy(alpha = 0.82f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                            if (selected && diameter >= 260f) {
                                val actionColor = palette.ink.copy(alpha = 0.90f)
                                val edgePad = (diameter * 0.035f).dp
                                Text("×", color = actionColor, fontSize = 16.sp,
                                    modifier = Modifier.align(Alignment.TopCenter).padding(top = edgePad))
                                Text(if (tab.pinned) "Unpin" else "Pin", color = actionColor, fontSize = 11.sp,
                                    modifier = Modifier.align(Alignment.CenterStart).padding(start = edgePad))
                                Text("Focus", color = actionColor, fontSize = 11.sp,
                                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = edgePad))
                                Text("Scale", color = actionColor, fontSize = 11.sp,
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = edgePad))
                                if (interactive && diameter >= 420f) {
                                    TextButton(onClick = { onBeginConnect(tab.id) },
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                            .padding(bottom = (diameter * 0.10f).dp)) {
                                        Text("Connect", color = palette.ink, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        stickies.forEach { node ->
            val screen = camera.worldToScreen(node.x, node.y)
            val x = screen.x.toFloat()
            val y = screen.y.toFloat()
            Box(
                modifier = Modifier
                    .offset { IntOffset((x * density).roundToInt(), (y * density).roundToInt()) }
                    .size(132.dp)
                    .clip(CircleShape)
                    .background(palette.accentAlt.copy(alpha = 0.88f))
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(node.text, color = Color.White, maxLines = 5, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
            }
        }

        if (annotateCells && CanvasLayers.isVisible(layers, CanvasLayerId.ANNOTATION)) {
            StudioInkLayer(
                camera = camera,
                density = density,
                strokes = strokes.filter { it.layer == 1 },
                studioActive = studioActive,
                fingerDraw = fingerDraw,
                brush = studioBrush,
                brushColor = brushColor,
                brushSize = brushSize,
                onWorldStroke = { onStroke(it.copy(layer = 1)) },
                onEraseAt = onEraseAt,
            )
        }
    }
}
