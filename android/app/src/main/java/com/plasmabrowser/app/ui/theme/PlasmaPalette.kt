package com.plasmabrowser.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class CopicSwatch(
    val name: String,
    val code: String,
    val hex: Long,
) {
    val color: Color get() = Color(hex)
}

data class PlasmaPalette(
    val id: String,
    val label: String,
    val dedication: String,
    val cytoplasmHex: Long,
    val navyHex: Long,
    val navyRaisedHex: Long,
    val accentHex: Long,
    val accentAltHex: Long,
    val inkHex: Long,
    val mutedHex: Long,
    val ringHexes: List<Long>,
    val copic: List<CopicSwatch>,
) {
    val cytoplasm: Color get() = Color(cytoplasmHex)
    val navy: Color get() = Color(navyHex)
    val navyRaised: Color get() = Color(navyRaisedHex)
    val accent: Color get() = Color(accentHex)
    val accentAlt: Color get() = Color(accentAltHex)
    val ink: Color get() = Color(inkHex)
    val muted: Color get() = Color(mutedHex)
    val rings: List<Color> get() = ringHexes.map { Color(it) }
    val drawingColors: List<Color> get() = copic.map { it.color }
    val defaultBrushHex: Long get() = copic.first().hex

    fun cssHex(hex: Long): String = "#%06X".format(hex and 0xFFFFFF)
}

object Copic {
    val B06 = CopicSwatch("Peacock Blue", "B06", 0xFF00A3E0)
    val BG15 = CopicSwatch("Aqua", "BG15", 0xFF00A0B0)
    val G07 = CopicSwatch("Nile Green", "G07", 0xFF00A651)
    val YG07 = CopicSwatch("Acid Green", "YG07", 0xFF8DC63F)
    val Y08 = CopicSwatch("Acid Yellow", "Y08", 0xFFF5E000)
    val YR07 = CopicSwatch("Cadmium Orange", "YR07", 0xFFF15A22)
    val R29 = CopicSwatch("Lipstick Red", "R29", 0xFFE31C3D)
    val RV09 = CopicSwatch("Fuchsia", "RV09", 0xFFE4007C)
    val BV08 = CopicSwatch("Blue Violet", "BV08", 0xFF5C4B9A)
    val V09 = CopicSwatch("Violet", "V09", 0xFF7B4B94)
    val E09 = CopicSwatch("Burnt Sienna", "E09", 0xFFC45C26)
    val E18 = CopicSwatch("Copper", "E18", 0xFFC46A3A)
    val YR04 = CopicSwatch("Chrome Orange", "YR04", 0xFFF08A24)
    val RV04 = CopicSwatch("Shock Pink", "RV04", 0xFFFF4FA3)
    val B29 = CopicSwatch("Ultramarine", "B29", 0xFF2A4B9B)
    val G28 = CopicSwatch("Ocean Green", "G28", 0xFF1F8A4C)
    val E37 = CopicSwatch("Sepia", "E37", 0xFF8A5A32)
    val YG17 = CopicSwatch("Grass Green", "YG17", 0xFF5BAF3A)
    val R81 = CopicSwatch("Rose Pink", "R81", 0xFFE38AA8)
    val V15 = CopicSwatch("Mallow", "V15", 0xFFC77DFF)
}

object PlasmaPalettes {
    val CHRONO = PlasmaPalette(
        id = "chrono",
        label = "Chrono Plasma",
        dedication = "Smoked optical glass, restrained chromatic edges, and a quiet plasma field.",
        cytoplasmHex = 0xFF080C12,
        navyHex = 0xFF121923,
        navyRaisedHex = 0xFF1D2935,
        accentHex = 0xFF8CBCCF,
        accentAltHex = 0xFFBE9B6B,
        inkHex = 0xFFE6EDF3,
        mutedHex = 0xFFA5B3C2,
        ringHexes = listOf(0xFF8CBCCF, 0xFF2F7BFF, 0xFF00FF9D, 0xFFFFB800, 0xFFFF6B4A, 0xFFBE9B6B, 0xFF9D4EDD),
        copic = listOf(Copic.B06, Copic.BG15, Copic.G07, Copic.YG07, Copic.Y08, Copic.YR07, Copic.R29, Copic.RV09, Copic.BV08, Copic.V09),
    )

    val PUMPKIN = PlasmaPalette(
        id = "pumpkin",
        label = "Pumpkin Patch",
        dedication = "The sonshine. Warm Copic oranges for the kitty who keeps the patch.",
        cytoplasmHex = 0xFF140A06,
        navyHex = 0xFF2A140C,
        navyRaisedHex = 0xFF3D1E12,
        accentHex = 0xFFF15A22,
        accentAltHex = 0xFFF5E000,
        inkHex = 0xFFFFF1DE,
        mutedHex = 0xFFD2A888,
        ringHexes = listOf(0xFFF15A22, 0xFFF08A24, 0xFFF5E000, 0xFFC45C26, 0xFFE31C3D, 0xFFFFB800),
        copic = listOf(Copic.YR07, Copic.YR04, Copic.Y08, Copic.E09, Copic.E18, Copic.R29),
    )

    val UNIVERSE = PlasmaPalette(
        id = "universe",
        label = "Fiona's Apples",
        dedication = "The universe. Violet eigen-tubes and apple-magenta plasma.",
        cytoplasmHex = 0xFF090614,
        navyHex = 0xFF16102A,
        navyRaisedHex = 0xFF24183C,
        accentHex = 0xFFC77DFF,
        accentAltHex = 0xFFE4007C,
        inkHex = 0xFFF4E9FF,
        mutedHex = 0xFFB9A4D6,
        ringHexes = listOf(0xFFC77DFF, 0xFF7B4B94, 0xFF5C4B9A, 0xFFE4007C, 0xFF2A4B9B, 0xFF00A3E0),
        copic = listOf(Copic.V15, Copic.V09, Copic.BV08, Copic.RV09, Copic.B29, Copic.B06),
    )

    val EARTH = PlasmaPalette(
        id = "earth",
        label = "Earth Bugs",
        dedication = "The bugs I call Earth. Moss, leaf, and soil Copic greens.",
        cytoplasmHex = 0xFF07110A,
        navyHex = 0xFF102016,
        navyRaisedHex = 0xFF183024,
        accentHex = 0xFF8DC63F,
        accentAltHex = 0xFF00A651,
        inkHex = 0xFFE7F6D8,
        mutedHex = 0xFF9BB58A,
        ringHexes = listOf(0xFF8DC63F, 0xFF5BAF3A, 0xFF00A651, 0xFF1F8A4C, 0xFF8A5A32, 0xFFF5E000),
        copic = listOf(Copic.YG07, Copic.YG17, Copic.G07, Copic.G28, Copic.E37, Copic.Y08),
    )

    val GLASS = PlasmaPalette(
        id = "glass",
        label = "Glass Horizon",
        dedication = "Cinematic magenta glass, rose quartz, and deep violet.",
        cytoplasmHex = 0xFF140810,
        navyHex = 0xFF24101C,
        navyRaisedHex = 0xFF361828,
        accentHex = 0xFFFF4FA3,
        accentAltHex = 0xFFE38AA8,
        inkHex = 0xFFFFEAF3,
        mutedHex = 0xFFD0A0B4,
        ringHexes = listOf(0xFFFF4FA3, 0xFFE4007C, 0xFFE38AA8, 0xFFC77DFF, 0xFF7B4B94, 0xFFFFF1DE),
        copic = listOf(Copic.RV04, Copic.RV09, Copic.R81, Copic.V15, Copic.V09, Copic.E18),
    )

    val COPIC = PlasmaPalette(
        id = "copic",
        label = "Copic Bench",
        dedication = "A full marker bench. Every drawing puck is a Copic cap.",
        cytoplasmHex = 0xFF0B0A10,
        navyHex = 0xFF16141E,
        navyRaisedHex = 0xFF221F2C,
        accentHex = 0xFF00A3E0,
        accentAltHex = 0xFFE4007C,
        inkHex = 0xFFF4F0EA,
        mutedHex = 0xFFB7B0A6,
        ringHexes = listOf(0xFF00A3E0, 0xFF00A651, 0xFFF5E000, 0xFFF15A22, 0xFFE31C3D, 0xFFE4007C, 0xFF5C4B9A),
        copic = listOf(
            Copic.B06, Copic.BG15, Copic.G07, Copic.YG07, Copic.Y08, Copic.YR07,
            Copic.R29, Copic.RV09, Copic.BV08, Copic.V09, Copic.E09, Copic.E18,
        ),
    )

    val all: List<PlasmaPalette> = listOf(CHRONO, PUMPKIN, UNIVERSE, EARTH, GLASS, COPIC)

    fun byId(id: String?): PlasmaPalette = all.firstOrNull { it.id == id } ?: CHRONO
}

val LocalPlasmaPalette = staticCompositionLocalOf { PlasmaPalettes.CHRONO }
