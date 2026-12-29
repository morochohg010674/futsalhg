package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeConfig
import com.example.data.model.AppThemeMode
import kotlin.math.pow

private val DarkColorScheme = darkColorScheme(
    primary = PitchEmeraldBright,
    onPrimary = Color(0xFF022C22),
    primaryContainer = PitchEmeraldDark,
    onPrimaryContainer = PitchMintTint,
    secondary = TrophyGoldBright,
    onSecondary = Color(0xFF2D1600),
    secondaryContainer = Color(0xFF4B2B06),
    onSecondaryContainer = TrophyGoldContainer,
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    background = StadiumBgDark,
    onBackground = Color(0xFFECFDF5),
    surface = StadiumSurfaceDark,
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = StadiumCardDark,
    onSurfaceVariant = Color(0xFFA7BFC5),
    outline = StadiumOutlineDark,
    outlineVariant = Color(0xFF1F3238),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val LightColorScheme = lightColorScheme(
    primary = PitchEmerald,
    onPrimary = Color.White,
    primaryContainer = PitchMintTint,
    onPrimaryContainer = PitchEmeraldDark,
    secondary = TrophyGold,
    onSecondary = Color.White,
    secondaryContainer = TrophyGoldContainer,
    onSecondaryContainer = TrophyGoldOnContainer,
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    background = StadiumSurfaceLight,
    onBackground = StadiumSlate,
    surface = StadiumCardLight,
    onSurface = StadiumSlate,
    surfaceVariant = Color(0xFFEAF2EE),
    onSurfaceVariant = Color(0xFF475569),
    outline = StadiumOutlineLight,
    outlineVariant = Color(0xFFE2EBE6),
    error = CardRed,
    onError = Color.White
)

object ThemeColorUtils {
    fun parseHexColorOrNull(hex: String): Color? {
        val clean = AppThemeConfig.normalizeOptionalHex(hex)
        if (clean.isEmpty()) return null
        val r = clean.substring(1, 3).toIntOrNull(16) ?: return null
        val g = clean.substring(3, 5).toIntOrNull(16) ?: return null
        val b = clean.substring(5, 7).toIntOrNull(16) ?: return null
        return Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = 1f)
    }

    fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble().coerceIn(0.0, 1.0)
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }

    fun isDarkColor(color: Color): Boolean = relativeLuminance(color) < 0.36

    fun bestContrastInk(background: Color): Color =
        if (relativeLuminance(background) < 0.36) Color.White else Color(0xFF0F172A)

    fun darken(color: Color, fraction: Float = 0.45f): Color =
        lerp(color, Color(0xFF050A0C), fraction.coerceIn(0f, 1f))

    fun lighten(color: Color, fraction: Float = 0.45f): Color =
        lerp(color, Color.White, fraction.coerceIn(0f, 1f))

    fun buildColorScheme(
        config: AppThemeConfig,
        systemInDarkTheme: Boolean
    ): ColorScheme {
        val clean = config.sanitized()
        val customBg = parseHexColorOrNull(clean.backgroundColorHex)

        val useDark = when {
            customBg != null -> isDarkColor(customBg)
            clean.resolvedMode() == AppThemeMode.DARK -> true
            clean.resolvedMode() == AppThemeMode.LIGHT -> false
            else -> systemInDarkTheme
        }

        val rawPrimary = parseHexColorOrNull(clean.primaryColorHex) ?: PitchEmerald
        val rawSecondary = parseHexColorOrNull(clean.secondaryColorHex) ?: TrophyGold

        val primary = if (useDark && isDarkColor(rawPrimary)) {
            lighten(rawPrimary, 0.26f)
        } else {
            rawPrimary
        }
        val onPrimary = bestContrastInk(primary)

        val secondary = if (useDark && isDarkColor(rawSecondary)) {
            lighten(rawSecondary, 0.26f)
        } else {
            rawSecondary
        }
        val onSecondary = bestContrastInk(secondary)

        val primaryContainer = if (useDark) {
            darken(rawPrimary, 0.58f)
        } else {
            lerp(rawPrimary, Color.White, 0.84f)
        }
        val onPrimaryContainer = bestContrastInk(primaryContainer)

        val secondaryContainer = if (useDark) {
            darken(rawSecondary, 0.60f)
        } else {
            lerp(rawSecondary, Color.White, 0.84f)
        }
        val onSecondaryContainer = bestContrastInk(secondaryContainer)

        val isDefaultBg = customBg == null
        val isDefaultPrimary = clean.primaryColorHex == AppThemeConfig.DEFAULT_PRIMARY_HEX
        val isDefaultSecondary = clean.secondaryColorHex == AppThemeConfig.DEFAULT_SECONDARY_HEX
        if (isDefaultBg && isDefaultPrimary && isDefaultSecondary) {
            return if (useDark) DarkColorScheme else LightColorScheme
        }

        return if (useDark) {
            val bg = customBg ?: StadiumBgDark
            val surface = lerp(bg, Color.White, 0.06f)
            val surfaceVariant = lerp(bg, primary, 0.14f).let { lerp(it, Color.White, 0.08f) }
            val outline = lerp(bg, Color.White, 0.24f)
            val outlineVariant = lerp(bg, Color.White, 0.14f)
            darkColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = secondary,
                onSecondary = onSecondary,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onSecondaryContainer,
                tertiary = Color(0xFF38BDF8),
                onTertiary = Color(0xFF082F49),
                background = bg,
                onBackground = Color(0xFFF8FAFC),
                surface = surface,
                onSurface = Color(0xFFF8FAFC),
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = Color(0xFFCBD5E1),
                outline = outline,
                outlineVariant = outlineVariant,
                error = Color(0xFFF87171),
                onError = Color(0xFF450A0A)
            )
        } else {
            val bg = customBg ?: StadiumSurfaceLight
            val surface = if (customBg == null) {
                StadiumCardLight
            } else if (relativeLuminance(bg) > 0.94) {
                Color.White
            } else {
                lerp(bg, Color.White, 0.68f)
            }
            val surfaceVariant = lerp(bg, primary, 0.09f)
            val outline = lerp(bg, Color(0xFF0F172A), 0.22f)
            val outlineVariant = lerp(bg, Color(0xFF0F172A), 0.12f)
            lightColorScheme(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = secondary,
                onSecondary = onSecondary,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onSecondaryContainer,
                tertiary = Color(0xFF0284C7),
                onTertiary = Color.White,
                background = bg,
                onBackground = StadiumSlate,
                surface = surface,
                onSurface = StadiumSlate,
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = Color(0xFF475569),
                outline = outline,
                outlineVariant = outlineVariant,
                error = CardRed,
                onError = Color.White
            )
        }
    }
}

val CopaFutsalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CopaFutsalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeConfig: AppThemeConfig = AppThemeConfig(),
    content: @Composable () -> Unit,
) {
    val colorScheme = ThemeColorUtils.buildColorScheme(
        config = themeConfig,
        systemInDarkTheme = darkTheme
    )
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = CopaFutsalShapes,
        content = content
    )
}
