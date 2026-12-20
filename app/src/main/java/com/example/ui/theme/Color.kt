package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class PpssppThemePreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val wavePrimary: Color,
    val waveSecondary: Color,
    val accent: Color,
    val accentBright: Color,
    val accentContainer: Color,
    val goldHighlight: Color
) {
    CLASSIC_BLUE(
        id = "classic_blue",
        displayName = "Classic Blue",
        subtitle = "Iconic cerulean silk wave",
        bgTop = Color(0xFF041730),
        bgMid = Color(0xFF083973),
        bgBottom = Color(0xFF0E5DA5),
        wavePrimary = Color(0xFF38BDF8),
        waveSecondary = Color(0xFF1D4ED8),
        accent = Color(0xFF38BDF8),
        accentBright = Color(0xFF7DD3FC),
        accentContainer = Color(0xFF0D4A82),
        goldHighlight = Color(0xFFFBBF24)
    ),
    OBSIDIAN_GOLD(
        id = "obsidian_gold",
        displayName = "PPSSPP Gold",
        subtitle = "Deep obsidian & brushed amber",
        bgTop = Color(0xFF100E0A),
        bgMid = Color(0xFF1F1910),
        bgBottom = Color(0xFF332712),
        wavePrimary = Color(0xFFF59E0B),
        waveSecondary = Color(0xFF92400E),
        accent = Color(0xFFFBBF24),
        accentBright = Color(0xFFFDE68A),
        accentContainer = Color(0xFF4B3712),
        goldHighlight = Color(0xFFFDE047)
    ),
    EMERALD_MINT(
        id = "emerald_mint",
        displayName = "Emerald Jade",
        subtitle = "Forest depth & phosphor glow",
        bgTop = Color(0xFF041B16),
        bgMid = Color(0xFF073B30),
        bgBottom = Color(0xFF0D634F),
        wavePrimary = Color(0xFF34D399),
        waveSecondary = Color(0xFF047857),
        accent = Color(0xFF34D399),
        accentBright = Color(0xFF6EE7B7),
        accentContainer = Color(0xFF0B4E3F),
        goldHighlight = Color(0xFFFBBF24)
    ),
    CRIMSON_RED(
        id = "crimson_red",
        displayName = "Crimson Pulse",
        subtitle = "Dark velvet & ember ruby",
        bgTop = Color(0xFF1E060C),
        bgMid = Color(0xFF460E1B),
        bgBottom = Color(0xFF72172A),
        wavePrimary = Color(0xFFFB7185),
        waveSecondary = Color(0xFF9F1239),
        accent = Color(0xFFFB7185),
        accentBright = Color(0xFFFDA4AF),
        accentContainer = Color(0xFF5D1325),
        goldHighlight = Color(0xFFFBBF24)
    ),
    VIOLET_DUSK(
        id = "violet_dusk",
        displayName = "Violet Dusk",
        subtitle = "Midnight plum & soft orchid",
        bgTop = Color(0xFF110726),
        bgMid = Color(0xFF281254),
        bgBottom = Color(0xFF431E85),
        wavePrimary = Color(0xFFC084FC),
        waveSecondary = Color(0xFF6D28D9),
        accent = Color(0xFFC084FC),
        accentBright = Color(0xFFD8B4FE),
        accentContainer = Color(0xFF3A1A70),
        goldHighlight = Color(0xFFFBBF24)
    );

    companion object {
        fun fromId(id: String): PpssppThemePreset =
            entries.firstOrNull { it.id == id } ?: CLASSIC_BLUE
    }
}

val GlassSurface = Color(0x18FFFFFF)
val GlassSurfaceElevated = Color(0x28FFFFFF)
val GlassSurfaceStrong = Color(0xCC061A33)
val GlassBorder = Color(0x33FFFFFF)
val GlassBorderActive = Color(0xCCFFFFFF)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFCBD5E1)
val TextMuted = Color(0xFF94A3B8)
val StatusGood = Color(0xFF34D399)
val StatusWarn = Color(0xFFFBBF24)
val StatusBad = Color(0xFFFB7185)
