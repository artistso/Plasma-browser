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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
                    val titleHeight = (TabFrame.TITLE_BAR * scale).toFloat().coerceAtLeast(28f)
                    val timeline = timelines[tab.id]
                    val onion = onionSkin && (timeline?.onionVisible == true || CanvasLayers.isVisible(layers, CanvasLayerId.ONION))
                    PlasmaCellMembrane(
                        category = tab.category,
                        circular = tab.circular,
                        isStreamingOrLoading = tab.isLoading || tab.speaking,
                        selected = selected,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (screenX * density).roundToInt(),
                                    (screenY * density).roundToInt(),
                                )
                            }
                            .requiredSize((frame.width * scale).dp, (frame.height * scale).dp)
                            .graphicsLayer { rotationZ = camera.rotationDeg },
                    ) {
                        Column(modifier = Modifier.fillMaxSize().background(palette.navy.copy(alpha = 0.92f))) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .requiredSize((frame.width * scale).dp, titleHeight.dp)
                                    .background(tab.category.color.copy(alpha = if (selected) 0.28f else 0.12f))
                                    .pointerInput(tab.id, tab.pinned) {
                                        detectTapGestures(
                                            onTap = { offset ->
                                                val quadrant = QuadrantMath.quadrantOf(
                                                    offset.x - size.width / 2f,
                                                    offset.y - size.height / 2f,
                                                )
                                                when {
                                                    connectingFromId != null -> onCompleteConnect(tab.id)
                                                    quadrant == RadialQuadrant.EAST -> onFocusTab(tab.id)
                                                    quadrant == RadialQuadrant.WEST -> onToggleTabPin(tab.id)
                                                    quadrant == RadialQuadrant.NORTH -> onCloseTab(tab.id)
                                                    else -> onSelectTab(tab.id)
                                                }
                                            },
                                            onDoubleTap = { onToggleMembrane(tab.id) },
                                            onLongPress = { onCycleCategory(tab.id) },
                                        )
                                    }
                                    .pointerInput(tab.id, tab.pinned) {
                                        detectDragGestures(
                                            onDragEnd = { onSettleTabDrag(tab.id) },
                                            onDrag = { change, drag ->
                                                change.consume()
                                                val live = cameraState.value
                                                val localX = change.position.x - size.width / 2f
                                                val localY = change.position.y - size.height / 2f
                                                val quadrant = QuadrantMath.quadrantOf(localX, localY)
                                                val worldDrag = CanvasMath.rotateDelta(drag.x / density, drag.y / density, -live.rotationDeg)
                                                if (quadrant == RadialQuadrant.SOUTH) {
                                                    onResizeTab(
                                                        tab.id,
                                                        (worldDrag.first / live.scale).toDouble(),
                                                        (worldDrag.second / live.scale).toDouble(),
                                                    )
                                                } else if (!tab.pinned) {
                                                    onMoveTab(
                                                        tab.id,
                                                        (worldDrag.first / live.scale).toDouble(),
                                                        (worldDrag.second / live.scale).toDouble(),
                                                    )
                                                }
                                            },
                                        )
                                    }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                PlasmaCellTitle(
                                    title = tab.title.ifBlank { "New Cell" },
                                    accent = tab.category.color,
                                    alt = palette.accentAlt,
                                    scale = scale,
                                    modifier = Modifier.align(Alignment.CenterStart).padding(end = 72.dp),
                                )
                                val tabActions = HudCatalog.tabActions(tab.pinned)
                                Text(
                                    text = if (tab.pinned) "Pinned · ${tabActions.east}/${tabActions.west}/${tabActions.north} · Scale south" else "${tabActions.east} · ${tabActions.west} · ${tabActions.north} · Scale south",
                                    color = palette.ink,
                                    fontSize = 9.sp,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                )
                                IconButton(
                                    onClick = { onBeginConnect(tab.id) },
                                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 72.dp),
                                ) {
                                    Text("◉", color = tab.category.color, fontSize = 16.sp)
                                }
                                IconButton(
                                    onClick = { onToggleTabPin(tab.id) },
                                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 36.dp),
                                ) {
                                    Text(if (tab.pinned) "Unpin" else "Pin", color = IceBlue, fontSize = 10.sp)
                                }
                                IconButton(
                                    onClick = { onCloseTab(tab.id) },
                                    modifier = Modifier.align(Alignment.CenterEnd),
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close Cell", tint = IceBlue)
                                }
                            }
                            if (tab.isLoading) {
                                LinearProgressIndicator(
                                    progress = { tab.progress.coerceIn(0, 100) / 100f },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = tab.category.color,
                                )
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (lod) {
                                    val snapshot = snapshots[tab.id]
                                    if (snapshot != null) {
                                        Image(
                                            bitmap = snapshot.asImageBitmap(),
                                            contentDescription = tab.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop,
                                        )
                                    }
                                    Text(
                                        text = tab.title.ifBlank { "Cell" },
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .clip(CircleShape)
                                            .background(tab.category.color.copy(alpha = 0.82f))
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                    )
                                } else {
                                    AndroidView(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .pointerInput(tab.id, canvasMode) {
                                                detectTapGestures(
                                                    onTap = {
                                                        if (connectingFromId != null) onCompleteConnect(tab.id)
                                                        else if (canvasMode == CanvasMode.Overview) onFocusTab(tab.id)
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
                                if (onion) {
                                    val snapshot = snapshots[tab.id]
                                    if (snapshot != null) {
                                        Image(
                                            bitmap = snapshot.asImageBitmap(),
                                            contentDescription = "Onion skin preview",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop,
                                            alpha = timeline?.onionOpacity ?: 0.38f,
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .size(36.dp)
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(tab.category.color.copy(alpha = 0.9f))
                                        .pointerInput(tab.id) {
                                            detectDragGestures(
                                                onDragEnd = { onSettleTabDrag(tab.id) },
                                                onDrag = { change, drag ->
                                                    change.consume()
                                                    val live = cameraState.value
                                                    val worldDrag = CanvasMath.rotateDelta(drag.x / density, drag.y / density, -live.rotationDeg)
                                                    onResizeTab(
                                                        tab.id,
                                                        (worldDrag.first / live.scale).toDouble(),
                                                        (worldDrag.second / live.scale).toDouble(),
                                                    )
                                                },
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("Scale", color = Color.Black, fontSize = 8.sp)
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

@Composable
private fun PlasmaCellTitle(
    title: String,
    accent: Color,
    alt: Color,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "cellTitle")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "titleShift",
    )
    Text(
        text = title,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            brush = Brush.linearGradient(
                colors = listOf(accent, Color.White, alt, accent),
                start = androidx.compose.ui.geometry.Offset(shift * 180f, 0f),
                end = androidx.compose.ui.geometry.Offset(shift * 180f + 220f, 40f),
            ),
            fontFamily = OrbitronFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (14f * scale).coerceIn(11f, 18f).sp,
            letterSpacing = 0.8.sp,
        ),
        modifier = modifier,
    )
}
