package com.plasmabrowser.app.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.unit.sp
import com.plasmabrowser.app.browser.BrowserTab
import com.plasmabrowser.app.browser.CanvasMode
import com.plasmabrowser.app.browser.CustomPuck
import com.plasmabrowser.app.browser.UrlResolver
import com.plasmabrowser.app.canvas.CameraState
import com.plasmabrowser.app.canvas.TabFrame
import com.plasmabrowser.app.ui.liquid.liquidPuckCluster
import com.plasmabrowser.app.ui.theme.CellAmber
import com.plasmabrowser.app.ui.theme.CellEmerald
import com.plasmabrowser.app.ui.theme.CellMagenta
import com.plasmabrowser.app.ui.theme.CellViolet
import com.plasmabrowser.app.ui.theme.CopicSwatch
import com.plasmabrowser.app.ui.theme.IceBlue
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette
import com.plasmabrowser.app.ui.theme.Navy
import com.plasmabrowser.app.ui.theme.NavyRaised
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun Puck(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    ring: Color? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPlasmaPalette.current
    val resolved = ring ?: palette.accent
    Box(
        modifier = modifier
            .size(58.dp)
            .shadow(12.dp, CircleShape)
            .clip(CircleShape)
            .background(if (active) resolved.copy(alpha = 0.92f) else palette.navyRaised)
            .border(2.dp, if (active) Color.White else resolved.copy(alpha = 0.7f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = if (active) Color.Black else palette.ink)
    }
}

@Composable
fun GlyphPuck(
    glyph: String,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    ring: Color? = null,
) {
    val palette = LocalPlasmaPalette.current
    val resolved = ring ?: palette.accent
    Box(
        modifier = Modifier
            .size(58.dp)
            .shadow(12.dp, CircleShape)
            .clip(CircleShape)
            .background(if (active) resolved.copy(alpha = 0.92f) else palette.navyRaised)
            .border(2.dp, resolved.copy(alpha = 0.75f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, color = if (active) Color.Black else palette.ink, fontSize = 18.sp)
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
    studioActive: Boolean,
    fingerDraw: Boolean,
    fontZoom: Int,
    drawingSwatches: List<CopicSwatch>,
    brushColor: Color,
    statusMessage: String?,
    customPucks: List<CustomPuck>,
    frames: List<TabFrame>,
    tabs: List<BrowserTab>,
    camera: CameraState,
    viewportWidth: Float,
    viewportHeight: Float,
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
    onOpenStudio: () -> Unit,
    onOpenFont: () -> Unit,
    onOpenReadAloud: () -> Unit,
    onOpenGoogle: () -> Unit,
    onOpenForge: () -> Unit,
    onOpenTheme: () -> Unit,
    onBrushColor: (Color) -> Unit,
    onToggleFingerDraw: () -> Unit,
    onCycleCategory: () -> Unit,
    onRunCustomPuck: (CustomPuck) -> Unit,
    onTeleport: (Double, Double) -> Unit,
    onFontNudge: (Int) -> Unit,
) {
    val palette = LocalPlasmaPalette.current
    var leftOffset by remember { mutableStateOf(Offset.Zero) }
    var rightOffset by remember { mutableStateOf(Offset.Zero) }
    var orbitOpen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        GlyphPuck(
            glyph = "$tabCount",
            contentDescription = "Cell count",
            onClick = onToggleOverview,
            active = canvasMode == CanvasMode.Overview,
            ring = palette.accent,
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset { IntOffset(leftOffset.x.roundToInt(), leftOffset.y.roundToInt()) }
                .liquidPuckCluster(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DragHandle { leftOffset += it }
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
                .offset { IntOffset(rightOffset.x.roundToInt(), rightOffset.y.roundToInt()) }
                .liquidPuckCluster(),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (toolsOpen) {
                RadialFan(
                    items = listOf(
                        FanItem("P", "Private Cell", CellViolet, onNewPrivateTab),
                        FanItem("★", "Bookmark", CellAmber, onToggleBookmark),
                        FanItem("H", "History", palette.accent, onOpenHistory),
                        FanItem("B", "Bookmarks", palette.accent, onOpenBookmarks),
                        FanItem("D", "Downloads", palette.accent, onOpenDownloads),
                        FanItem("E", "Engine", CellEmerald, onOpenEngine),
                        FanItem("S", "Studio", palette.accentAlt, onOpenStudio),
                        FanItem("F", "Font", palette.accent, onOpenFont),
                        FanItem("T", "Theme", palette.rings.getOrElse(2) { palette.accent }, onOpenTheme),
                        FanItem("A", "Read aloud", CellMagenta, onOpenReadAloud),
                        FanItem("G", "Google", CellAmber, onOpenGoogle),
                        FanItem("+", "Forge", CellViolet, onOpenForge),
                        FanItem("C", "Recolor", tab?.category?.color ?: palette.accent, onCycleCategory),
                        FanItem("✎", "Finger draw", palette.accentAlt, onToggleFingerDraw),
                        FanItem("⚙", "Settings", palette.ink, onOpenSettings),
                    ),
                )
            }
            DragHandle { rightOffset += it }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Puck(Icons.Filled.Search, "Address", onToggleAddress, active = addressOpen)
                Puck(Icons.Filled.Add, "New Cell", onNewTab)
                Puck(Icons.Filled.Brush, "Studio", onOpenStudio, active = studioActive, ring = palette.accentAlt)
                Puck(Icons.Filled.MoreHoriz, "Tools", {
                    onToggleTools()
                    orbitOpen = !orbitOpen
                }, active = toolsOpen)
            }
            customPucks.take(4).forEach { puck ->
                GlyphPuck(puck.glyph.ifBlank { "●" }, puck.name, { onRunCustomPuck(puck) }, ring = Color(puck.colorHex))
            }
        }

        RadarMinimap(
            frames = frames,
            tabs = tabs,
            camera = camera,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
            onTeleport = onTeleport,
            modifier = Modifier.align(Alignment.TopStart),
        )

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
                        tint = palette.accent,
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmitAddress() }),
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.accent.copy(alpha = 0.35f),
                    focusedContainerColor = palette.navy,
                    unfocusedContainerColor = palette.navy,
                ),
            )
        }

        if (studioActive) {
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (fingerDraw) "Studio · finger draw" else "Studio · S-Pen draws, finger pans",
                    color = palette.accentAlt,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.navy.copy(alpha = 0.8f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    drawingSwatches.take(8).forEach { swatch ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(swatch.color)
                                .border(
                                    width = if (swatch.color == brushColor) 3.dp else 1.dp,
                                    color = if (swatch.color == brushColor) Color.White else palette.ink.copy(alpha = 0.35f),
                                    shape = CircleShape,
                                )
                                .clickable { onBrushColor(swatch.color) },
                        )
                    }
                }
            }
        }

        statusMessage?.let { message ->
            Text(
                text = message,
                color = palette.ink,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .clip(CircleShape)
                    .background(palette.navy.copy(alpha = 0.82f))
                    .border(1.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        Text(
            text = "$fontZoom%",
            color = palette.accent,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .clip(CircleShape)
                .background(palette.navy.copy(alpha = 0.7f))
                .pointerInput(fontZoom) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        onFontNudge(if (drag.y < 0) 4 else -4)
                    }
                }
                .padding(10.dp),
        )
    }
}

private data class FanItem(
    val glyph: String,
    val label: String,
    val color: Color,
    val onClick: () -> Unit,
)

@Composable
private fun RadialFan(items: List<FanItem>) {
    Box(modifier = Modifier.size(280.dp), contentAlignment = Alignment.Center) {
        items.forEachIndexed { index, item ->
            val angle = Math.toRadians((-90.0 + index * (360.0 / items.size)))
            val radius = 108.0
            Box(
                modifier = Modifier.offset {
                    IntOffset(
                        (cos(angle) * radius).roundToInt(),
                        (sin(angle) * radius).roundToInt(),
                    )
                },
            ) {
                GlyphPuck(item.glyph, item.label, item.onClick, ring = item.color)
            }
        }
    }
}

@Composable
private fun DragHandle(onDrag: (Offset) -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(LocalPlasmaPalette.current.navyRaised)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    onDrag(drag)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text("⋮", color = LocalPlasmaPalette.current.accent)
    }
}

@Composable
fun RadarMinimap(
    frames: List<TabFrame>,
    tabs: List<BrowserTab>,
    camera: CameraState,
    viewportWidth: Float,
    viewportHeight: Float,
    onTeleport: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPlasmaPalette.current
    val categories = tabs.associate { it.id to it.category.color }
    Box(
        modifier = modifier
            .size(92.dp)
            .clip(CircleShape)
            .background(palette.navy.copy(alpha = 0.78f))
            .border(2.dp, palette.accent.copy(alpha = 0.6f), CircleShape)
            .pointerInput(frames, camera) {
                detectDragGestures(
                    onDragStart = { offset ->
                        teleportFromRadar(offset, size.width.toFloat(), frames, camera, viewportWidth, viewportHeight, onTeleport)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        teleportFromRadar(change.position, size.width.toFloat(), frames, camera, viewportWidth, viewportHeight, onTeleport)
                    },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (frames.isEmpty()) return@Canvas
            val left = frames.minOf { it.x }
            val top = frames.minOf { it.y }
            val right = frames.maxOf { it.right }
            val bottom = frames.maxOf { it.bottom }
            val worldW = (right - left).coerceAtLeast(1.0)
            val worldH = (bottom - top).coerceAtLeast(1.0)
            frames.forEach { frame ->
                val x = (((frame.centerX - left) / worldW) * size.width).toFloat()
                val y = (((frame.centerY - top) / worldH) * size.height).toFloat()
                drawCircle(categories[frame.tabId] ?: palette.accent, radius = 6f, center = Offset(x, y))
            }
            val camX = (((camera.x + viewportWidth / camera.scale / 2.0 - left) / worldW) * size.width).toFloat()
            val camY = (((camera.y + viewportHeight / camera.scale / 2.0 - top) / worldH) * size.height).toFloat()
            drawCircle(Color.White.copy(alpha = 0.7f), radius = 10f, center = Offset(camX, camY))
        }
    }
}

private fun teleportFromRadar(
    offset: Offset,
    radarSize: Float,
    frames: List<TabFrame>,
    camera: CameraState,
    viewportWidth: Float,
    viewportHeight: Float,
    onTeleport: (Double, Double) -> Unit,
) {
    if (frames.isEmpty() || radarSize <= 0f) return
    val left = frames.minOf { it.x }
    val top = frames.minOf { it.y }
    val right = frames.maxOf { it.right }
    val bottom = frames.maxOf { it.bottom }
    val worldX = left + (offset.x / radarSize) * (right - left).coerceAtLeast(1.0)
    val worldY = top + (offset.y / radarSize) * (bottom - top).coerceAtLeast(1.0)
    onTeleport(worldX, worldY)
}
