package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Arena Pitch Palette - Emerald Stadium & Championship Gold
val PitchEmerald = Color(0xFF0E7C5B)
val PitchEmeraldDark = Color(0xFF09331F)
val PitchEmeraldBright = Color(0xFF10B981)
val PitchMintTint = Color(0xFFD6F5E8)

val TrophyGold = Color(0xFFD97706)
val TrophyGoldBright = Color(0xFFF59E0B)
val TrophyGoldContainer = Color(0xFFFEF3C7)
val TrophyGoldOnContainer = Color(0xFF451A03)

val StadiumSlate = Color(0xFF0F172A)
val StadiumSurfaceLight = Color(0xFFF5F8F6)
val StadiumCardLight = Color(0xFFFFFFFF)
val StadiumOutlineLight = Color(0xFFD1DDD7)

val StadiumBgDark = Color(0xFF0A1214)
val StadiumSurfaceDark = Color(0xFF121F23)
val StadiumCardDark = Color(0xFF17272C)
val StadiumOutlineDark = Color(0xFF283E45)

val CardRed = Color(0xFFDC2626)
val CardYellow = Color(0xFFEAB308)
val CardBlue = Color(0xFF2563EB)

val TeamColorPalette = listOf(
    "#0E7C5B", // Esmeralda
    "#1D4ED8", // Azul Rey
    "#DC2626", // Rojo Carmesí
    "#D97706", // Ámbar Dorado
    "#7C3AED", // Violeta
    "#0F766E", // Petróleo
    "#BE185D", // Magenta
    "#334155", // Pizarra
)

data class AppColorSwatch(
    val hex: String,
    val label: String
)

data class AppThemePreset(
    val id: String,
    val label: String,
    val themeMode: String,
    val primaryHex: String,
    val secondaryHex: String,
    val backgroundHex: String
)

val AppPrimaryColorSwatches = listOf(
    AppColorSwatch("#0E7C5B", "Esmeralda"),
    AppColorSwatch("#1D4ED8", "Azul Rey"),
    AppColorSwatch("#DC2626", "Carmesí"),
    AppColorSwatch("#D97706", "Ámbar"),
    AppColorSwatch("#7C3AED", "Violeta"),
    AppColorSwatch("#0F766E", "Petróleo"),
    AppColorSwatch("#BE185D", "Magenta"),
    AppColorSwatch("#0284C7", "Celeste"),
    AppColorSwatch("#16A34A", "Verde Cancha"),
    AppColorSwatch("#1E293B", "Obsidiana")
)

val AppSecondaryColorSwatches = listOf(
    AppColorSwatch("#D97706", "Oro Copa"),
    AppColorSwatch("#10B981", "Menta"),
    AppColorSwatch("#2563EB", "Azul Vivo"),
    AppColorSwatch("#EF4444", "Rojo Vivo"),
    AppColorSwatch("#8B5CF6", "Lila"),
    AppColorSwatch("#F59E0B", "Ámbar"),
    AppColorSwatch("#06B6D4", "Cian"),
    AppColorSwatch("#EC4899", "Rosa")
)

val AppBackgroundSwatches = listOf(
    AppColorSwatch("", "Predeterminado"),
    AppColorSwatch("#F5F8F6", "Blanco Estadio"),
    AppColorSwatch("#EEF2F6", "Gris Nube"),
    AppColorSwatch("#ECFDF5", "Menta Suave"),
    AppColorSwatch("#EFF6FF", "Cielo Claro"),
    AppColorSwatch("#FAF6EF", "Arena Cálida"),
    AppColorSwatch("#F5F3FF", "Lavanda"),
    AppColorSwatch("#0A1214", "Noche Estadio"),
    AppColorSwatch("#0F172A", "Azul Noche"),
    AppColorSwatch("#071E18", "Bosque Oscuro"),
    AppColorSwatch("#18181B", "Carbón"),
    AppColorSwatch("#1E1B2E", "Púrpura Noche")
)

val AppThemePresets = listOf(
    AppThemePreset(
        id = "emerald",
        label = "Estadio Clásico",
        themeMode = "SYSTEM",
        primaryHex = "#0E7C5B",
        secondaryHex = "#D97706",
        backgroundHex = ""
    ),
    AppThemePreset(
        id = "champions_night",
        label = "Noche Campeón",
        themeMode = "DARK",
        primaryHex = "#10B981",
        secondaryHex = "#F59E0B",
        backgroundHex = "#0A1214"
    ),
    AppThemePreset(
        id = "royal_blue",
        label = "Azul Rey",
        themeMode = "LIGHT",
        primaryHex = "#1D4ED8",
        secondaryHex = "#D97706",
        backgroundHex = "#EFF6FF"
    ),
    AppThemePreset(
        id = "crimson_arena",
        label = "Rojo Pasión",
        themeMode = "LIGHT",
        primaryHex = "#DC2626",
        secondaryHex = "#F59E0B",
        backgroundHex = "#FEF2F2"
    ),
    AppThemePreset(
        id = "midnight_gold",
        label = "Dorado Nocturno",
        themeMode = "DARK",
        primaryHex = "#F59E0B",
        secondaryHex = "#38BDF8",
        backgroundHex = "#0F172A"
    ),
    AppThemePreset(
        id = "violet_pro",
        label = "Violeta Pro",
        themeMode = "DARK",
        primaryHex = "#8B5CF6",
        secondaryHex = "#06B6D4",
        backgroundHex = "#1E1B2E"
    )
)
