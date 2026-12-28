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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.plasmabrowser.app.browser.BrowserTab
import com.plasmabrowser.app.browser.CanvasLayerState
import com.plasmabrowser.app.browser.CanvasMode
import com.plasmabrowser.app.browser.CustomPuck
import com.plasmabrowser.app.browser.HistoryTimelineState
import com.plasmabrowser.app.browser.UrlResolver
import com.plasmabrowser.app.canvas.CameraState
import com.plasmabrowser.app.canvas.RadialQuadrant
import com.plasmabrowser.app.canvas.TabFrame
import com.plasmabrowser.app.hud.HudCatalog
import com.plasmabrowser.app.hud.HudLayout
import com.plasmabrowser.app.hud.HudOrbId
import com.plasmabrowser.app.hud.HudOrbState
import com.plasmabrowser.app.ui.theme.CellAmber
import com.plasmabrowser.app.ui.theme.CellEmerald
import com.plasmabrowser.app.ui.theme.CellMagenta
import com.plasmabrowser.app.ui.theme.CellViolet
import com.plasmabrowser.app.ui.theme.CopicSwatch
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette
import kotlin.math.roundToInt

@Composable
fun Puck(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    ring: Color? = null,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        GlassOrbFace(
            glyph = contentDescription.take(1),
            label = contentDescription,
            active = active,
            pinned = false,
            ring = ring ?: LocalPlasmaPalette.current.accent,
            scale = 1f,
            showQuadrants = false,
            actions = HudCatalog.actionsFor(HudOrbId.TOOLS),
        )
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
    Box(modifier = Modifier.clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        GlassOrbFace(
            glyph = glyph,
            label = contentDescription,
            active = active,
            pinned = false,
            ring = ring ?: LocalPlasmaPalette.current.accent,
            scale = 1f,
            showQuadrants = false,
            actions = HudCatalog.actionsFor(HudOrbId.TOOLS),
        )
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
    hudOrbs: List<HudOrbState>,
    layers: List<CanvasLayerState>,
    layersOpen: Boolean,
    circularRestyle: Boolean,
    onionSkin: Boolean,
    desktopSite: Boolean,
    timeline: HistoryTimelineState?,
    focusRequester: androidx.compose.ui.focus.FocusRequester,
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
    onToggleAnnotate: () -> Unit,
    onCycleCategory: () -> Unit,
    onRunCustomPuck: (CustomPuck) -> Unit,
    onTeleport: (Double, Double) -> Unit,
    onFontNudge: (Int) -> Unit,
    onMoveHud: (String, Float, Float) -> Unit,
    onHudSettled: () -> Unit,
    onScaleHud: (String, Float) -> Unit,
    onToggleHudPin: (String) -> Unit,
    onToggleDesktop: () -> Unit,
    onGoHome: () -> Unit,
    onFind: () -> Unit,
    onToggleRestyle: () -> Unit,
    onToggleOnion: () -> Unit,
    onToggleLayersOpen: () -> Unit,
    onToggleLayer: (String) -> Unit,
    onReorderLayer: (String, Int) -> Unit,
    onScrubTimeline: (Int) -> Unit,
    onStop: () -> Unit,
    dockExpanded: Boolean,
    onToggleDock: () -> Unit,
    onResetRotation: () -> Unit,
) {
    val palette = LocalPlasmaPalette.current
    val density = LocalDensity.current.density
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        fun orb(id: HudOrbId): HudOrbState =
            HudLayout.orb(hudOrbs, id) ?: HudOrbState(id.key, 24f, 24f)

        fun quadrant(id: HudOrbId, q: RadialQuadrant) {
            if (q == RadialQuadrant.EAST) {
                onToggleHudPin(id.key)
                return
            }
            when (id) {
                HudOrbId.COUNT -> if (q == RadialQuadrant.WEST) onToggleOverview() else onNewTab()
                HudOrbId.BACK -> if (q == RadialQuadrant.WEST) onForward() else onReloadOrStop()
                HudOrbId.FORWARD -> if (q == RadialQuadrant.WEST) onBack() else onStop()
                HudOrbId.RELOAD -> if (q == RadialQuadrant.WEST) onToggleDesktop() else onGoHome()
                HudOrbId.ADDRESS -> if (q == RadialQuadrant.WEST) onToggleBookmark() else onFind()
                HudOrbId.NEW_CELL -> if (q == RadialQuadrant.WEST) onNewPrivateTab() else onToggleOverview()
                HudOrbId.STUDIO -> if (q == RadialQuadrant.WEST) onToggleFingerDraw() else onToggleAnnotate()
                HudOrbId.TOOLS -> if (q == RadialQuadrant.WEST) onOpenEngine() else onOpenSettings()
                HudOrbId.RADAR -> if (q == RadialQuadrant.WEST) onToggleOverview() else onBack()
                HudOrbId.FONT -> if (q == RadialQuadrant.WEST) onOpenFont() else onOpenTheme()
                HudOrbId.LAYERS -> if (q == RadialQuadrant.WEST) onToggleOnion() else onToggleLayersOpen()
                HudOrbId.TIMELINE -> if (q == RadialQuadrant.WEST) onScrubTimeline(-1) else onScrubTimeline(1)
                HudOrbId.RESTYLE -> if (q == RadialQuadrant.WEST) onToggleRestyle() else onToggleRestyle()
                HudOrbId.DESKTOP -> if (q == RadialQuadrant.WEST) onToggleDesktop() else onReloadOrStop()
                HudOrbId.STATUS -> if (q == RadialQuadrant.WEST) onHudSettled() else onOpenHistory()
                HudOrbId.PANEL, HudOrbId.LIBRARY -> Unit
                HudOrbId.DOCK -> if (q == RadialQuadrant.WEST) onResetRotation() else onToggleDock()
            }
        }

        @Composable
        fun place(
            id: HudOrbId,
            glyph: String,
            active: Boolean = false,
            ring: Color = palette.accent,
            primary: () -> Unit,
        ) {
            val state = orb(id)
            if (!HudLayout.isDockVisible(state, dockExpanded)) return
            FloatingGlassOrb(
                orb = state,
                glyph = glyph,
                label = id.label,
                actions = HudCatalog.actionsFor(id),
                active = active,
                ring = ring,
                onPrimary = primary,
                onMove = { dx, dy -> onMoveHud(id.key, dx, dy) },
                onMoveEnd = onHudSettled,
                onScale = { onScaleHud(id.key, it) },
                onScaleEnd = onHudSettled,
                onQuadrant = { quadrant(id, it) },
            )
        }

        place(HudOrbId.COUNT, "$tabCount", canvasMode == CanvasMode.Overview, palette.accent, onToggleOverview)
        place(HudOrbId.BACK, "‹", tab?.canGoBack == true, palette.accent, onBack)
        place(HudOrbId.FORWARD, "›", tab?.canGoForward == true, palette.accent, onForward)
        place(HudOrbId.RELOAD, if (tab?.isLoading == true) "■" else "↻", tab?.isLoading == true, palette.accent, onReloadOrStop)
        place(HudOrbId.NEW_CELL, "+", false, palette.accent, onNewTab)
        place(HudOrbId.STUDIO, "✎", studioActive, palette.accentAlt, onOpenStudio)
        place(HudOrbId.TOOLS, "☰", toolsOpen, palette.accent, onToggleTools)
        place(HudOrbId.FONT, "A", false, palette.accent, onOpenFont)
        place(HudOrbId.LAYERS, "▤", layersOpen, palette.accentAlt, onToggleLayersOpen)
        place(HudOrbId.TIMELINE, "⏱", timeline?.comparing == true, palette.accent, { onScrubTimeline(-1) })
        place(HudOrbId.RESTYLE, "◯", circularRestyle, palette.accentAlt, onToggleRestyle)
        place(HudOrbId.DESKTOP, if (desktopSite) "Desk" else "Mob", desktopSite, CellAmber, onToggleDesktop)
        place(HudOrbId.ADDRESS, "⌕", addressOpen, palette.accent, onToggleAddress)
        place(HudOrbId.DOCK, if (dockExpanded) "◉" else "◎", dockExpanded, palette.accentAlt, onToggleDock)

        val radar = orb(HudOrbId.RADAR)
        if (HudLayout.isDockVisible(radar, dockExpanded)) Box(
            modifier = Modifier.offset {
                IntOffset((radar.x * density).roundToInt(), (radar.y * density).roundToInt())
            },
        ) {
            RadarMinimap(
                frames = frames,
                tabs = tabs,
                camera = camera,
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight,
                onTeleport = onTeleport,
            )
            FloatingGlassOrb(
                orb = radar.copy(x = 0f, y = 0f),
                glyph = "◎",
                label = "Radar",
                actions = HudCatalog.actionsFor(HudOrbId.RADAR),
                active = false,
                ring = palette.accent,
                onPrimary = onToggleOverview,
                onMove = { dx, dy -> onMoveHud(HudOrbId.RADAR.key, dx, dy) },
                onMoveEnd = onHudSettled,
                onScale = { onScaleHud(HudOrbId.RADAR.key, it) },
                onScaleEnd = onHudSettled,
                onQuadrant = { quadrant(HudOrbId.RADAR, it) },
            )
        }

        if (addressOpen) {
            val address = orb(HudOrbId.ADDRESS)
            OutlinedTextField(
                value = addressText,
                onValueChange = onAddressChange,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            ((address.x + 78f) * density).roundToInt(),
                            (address.y * density).roundToInt(),
                        )
                    }
                    .widthIn(min = 220.dp, max = 520.dp)
                    .focusRequester(focusRequester),
                singleLine = true,
                placeholder = { Text("Search or enter address") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onSubmitAddress() }),
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.accent.copy(alpha = 0.35f),
                    focusedContainerColor = palette.navy.copy(alpha = 0.88f),
                    unfocusedContainerColor = palette.navy.copy(alpha = 0.82f),
                ),
            )
        }

        if (toolsOpen) {
            val tools = orb(HudOrbId.TOOLS)
            val fanSize = minOf(380f, viewportWidth - 20f, viewportHeight - 20f).coerceAtLeast(240f)
            val fanX = (tools.x - fanSize * 0.60f).coerceIn(8f, (viewportWidth - fanSize - 8f).coerceAtLeast(8f))
            val fanY = (tools.y - fanSize + 60f).coerceIn(8f, (viewportHeight - fanSize - 8f).coerceAtLeast(8f))
            Box(
                modifier = Modifier.offset {
                    IntOffset((fanX * density).roundToInt(), (fanY * density).roundToInt())
                },
            ) {
                RadialFan(
                    diameter = fanSize,
                    items = listOf(
                        FanItem("P", "Private paused", CellViolet, onNewPrivateTab),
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
        }

        customPucks.take(4).forEachIndexed { index, puck ->
            val tools = orb(HudOrbId.TOOLS)
            FloatingGlassOrb(
                orb = HudOrbState("custom-${puck.id}", tools.x, tools.y - 80f - index * 72f, pinned = tools.pinned),
                glyph = puck.glyph.ifBlank { "●" },
                label = puck.name,
                actions = HudCatalog.actionsFor(HudOrbId.TOOLS),
                active = false,
                ring = Color(puck.colorHex),
                onPrimary = { onRunCustomPuck(puck) },
                onMove = { dx, dy -> onMoveHud(HudOrbId.TOOLS.key, dx, dy) },
                onMoveEnd = onHudSettled,
                onScale = { onScaleHud(HudOrbId.TOOLS.key, it) },
                onScaleEnd = onHudSettled,
                onQuadrant = { quadrant(HudOrbId.TOOLS, it) },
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
            val status = orb(HudOrbId.STATUS)
            Text(
                text = message,
                color = palette.ink,
                modifier = Modifier
                    .offset { IntOffset((status.x * density).roundToInt(), (status.y * density).roundToInt()) }
                    .clip(CircleShape)
                    .background(palette.navy.copy(alpha = 0.82f))
                    .border(1.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .pointerInput(status.pinned) {
                        detectDragGestures(
                            onDragEnd = onHudSettled,
                            onDrag = { change, drag ->
                                change.consume()
                                if (!status.pinned) onMoveHud(HudOrbId.STATUS.key, drag.x / density, drag.y / density)
                            },
                        )
                    },
            )
        }

        val font = orb(HudOrbId.FONT)
        Text(
            text = "$fontZoom%",
            color = palette.accent,
            modifier = Modifier
                .offset {
                    IntOffset(((font.x + 72f) * density).roundToInt(), ((font.y + 18f) * density).roundToInt())
                }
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

        if (layersOpen) {
            LayersBubble(
                layers = layers,
                onionSkin = onionSkin,
                onToggle = onToggleLayer,
                onReorder = onReorderLayer,
                onToggleOnion = onToggleOnion,
            )
        }

        timeline?.current?.let { entry ->
            val clock = orb(HudOrbId.TIMELINE)
            Text(
                text = "Timeline · ${entry.title.ifBlank { entry.url }}",
                color = palette.ink,
                fontSize = 11.sp,
                modifier = Modifier
                    .offset {
                        IntOffset(((clock.x - 40f) * density).roundToInt(), ((clock.y + 78f) * density).roundToInt())
                    }
                    .clip(CircleShape)
                    .background(palette.navy.copy(alpha = 0.78f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun LayersBubble(
    layers: List<CanvasLayerState>,
    onionSkin: Boolean,
    onToggle: (String) -> Unit,
    onReorder: (String, Int) -> Unit,
    onToggleOnion: () -> Unit,
) {
    val palette = LocalPlasmaPalette.current
    Column(
        modifier = Modifier
            .padding(16.dp)
            .clip(RoundedCornerShape(46.dp))
            .background(palette.navy.copy(alpha = 0.88f))
            .border(1.dp, palette.accent.copy(alpha = 0.32f), RoundedCornerShape(46.dp))
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Canvas layers", color = palette.accent)
        layers.sortedBy { it.order }.forEach { layer ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (layer.visible) "● ${layer.label}" else "○ ${layer.label}",
                    color = palette.ink,
                    modifier = Modifier.pointerInput(layer.id) {
                        detectDragGestures(onDrag = { change, _ -> change.consume() })
                    },
                )
                Text("Show", color = palette.accent, modifier = Modifier.padding(4.dp))
                androidx.compose.material3.TextButton(onClick = { onToggle(layer.id) }) {
                    Text(if (layer.visible) "Hide" else "Show")
                }
                androidx.compose.material3.TextButton(onClick = { onReorder(layer.id, -1) }) { Text("Up") }
                androidx.compose.material3.TextButton(onClick = { onReorder(layer.id, 1) }) { Text("Down") }
            }
        }
        androidx.compose.material3.TextButton(onClick = onToggleOnion) {
            Text(if (onionSkin) "Onion skin on" else "Onion skin off")
        }
    }
}

private data class FanItem(
    val glyph: String,
    val label: String,
    val color: Color,
    val onClick: () -> Unit,
)

@Composable
private fun RadialFan(items: List<FanItem>, diameter: Float) {
    val density = LocalDensity.current.density
    val outerCount = (items.size * 2 / 3).coerceAtLeast(1)
    val outerRadius = diameter * 0.39f
    val innerRadius = diameter * 0.19f
    val scale = (diameter / 380f * 0.98f).coerceIn(0.70f, 0.98f)
    Box(modifier = Modifier.size(diameter.dp), contentAlignment = Alignment.Center) {
        items.forEachIndexed { index, item ->
            val inner = index >= outerCount
            val ringCount = if (inner) (items.size - outerCount).coerceAtLeast(1) else outerCount
            val slot = if (inner) index - outerCount else index
            val angle = Math.toRadians(-90.0 + slot * (360.0 / ringCount) + if (inner) 18.0 else 0.0)
            val radius = if (inner) innerRadius else outerRadius
            Box(
                modifier = Modifier.offset {
                    IntOffset((kotlin.math.cos(angle) * radius * density).roundToInt(),
                        (kotlin.math.sin(angle) * radius * density).roundToInt())
                }.clip(CircleShape).clickable(role = Role.Button, onClick = item.onClick),
            ) {
                GlassOrbFace(
                    glyph = item.glyph, label = item.label, active = false, pinned = false,
                    ring = item.color, scale = scale, showQuadrants = false,
                    actions = HudCatalog.actionsFor(HudOrbId.TOOLS), compact = true,
                )
            }
        }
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
