package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light Mode — Crisp editorial stationery palette
val LightBackground = Color(0xFFF7F7F5)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF0F0EC)
val LightBorder = Color(0xFFE4E4E7)
val LightInk = Color(0xFF18181B)
val LightInkMuted = Color(0xFF71717A)
val LightInkSubtle = Color(0xFFA1A1AA)

// Dark Mode — Deep matte graphite palette
val DarkBackground = Color(0xFF101114)
val DarkSurface = Color(0xFF191B20)
val DarkSurfaceVariant = Color(0xFF22252C)
val DarkBorder = Color(0xFF2A2D35)
val DarkInk = Color(0xFFF4F4F5)
val DarkInkMuted = Color(0xFF9CA3AF)
val DarkInkSubtle = Color(0xFF6B7280)

// Playful Pop Accent Tokens (also selectable per habit)
val PopCoral = Color(0xFFFF6B6B)
val PopTangerine = Color(0xFFFF9F43)
val PopMint = Color(0xFF10B981)
val PopSky = Color(0xFF3B82F6)
val PopViolet = Color(0xFF8B5CF6)
val PopLemon = Color(0xFFEAB308)

// Soft tinted chip/badge containers
val PopCoralSoftLight = Color(0xFFFFECEC)
val PopCoralSoftDark = Color(0xFF3A1E20)
val PopMintSoftLight = Color(0xFFE6F9F2)
val PopMintSoftDark = Color(0xFF102E25)
val PopSkySoftLight = Color(0xFFEBF3FF)
val PopSkySoftDark = Color(0xFF172742)
val PopVioletSoftLight = Color(0xFFF2EDFF)
val PopVioletSoftDark = Color(0xFF281D42)
val PopTangerineSoftLight = Color(0xFFFFF3E6)
val PopTangerineSoftDark = Color(0xFF3B2714)
val PopLemonSoftLight = Color(0xFFFEF9E3)
val PopLemonSoftDark = Color(0xFF383010)

enum class HabitAccent(
    val key: String,
    val label: String,
    val color: Color,
    val softLight: Color,
    val softDark: Color
) {
    MINT("mint", "Mint", PopMint, PopMintSoftLight, PopMintSoftDark),
    CORAL("coral", "Coral", PopCoral, PopCoralSoftLight, PopCoralSoftDark),
    SKY("sky", "Sky", PopSky, PopSkySoftLight, PopSkySoftDark),
    VIOLET("violet", "Berry", PopViolet, PopVioletSoftLight, PopVioletSoftDark),
    TANGERINE("tangerine", "Amber", PopTangerine, PopTangerineSoftLight, PopTangerineSoftDark),
    LEMON("lemon", "Lemon", PopLemon, PopLemonSoftLight, PopLemonSoftDark);

    fun containerColor(isDark: Boolean): Color = if (isDark) softDark else softLight

    companion object {
        fun fromKey(key: String): HabitAccent =
            entries.firstOrNull { it.key == key } ?: MINT
    }
}
