package org.wonderful.kernelmanager.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "White"),
    DARK("dark", "Dark"),
    AMOLED("amoled", "AMOLED"),
    ;

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class ThemeColorSource(val key: String, val label: String) {
    DYNAMIC("dynamic", "Wallpaper"),
    PRESET("preset", "Preset"),
    CUSTOM("custom", "Custom"),
    ;

    companion object {
        fun fromKey(key: String?): ThemeColorSource =
            entries.firstOrNull { it.key == key } ?: DYNAMIC
    }
}

data class ThemePreset(
    val name: String,
    val argb: Int,
)

object ThemePresets {
    const val DEFAULT_SEED_ARGB: Int = 0xFF0061A4.toInt()

    val all: List<ThemePreset> = listOf(
        ThemePreset("Wonderful Blue", 0xFF0061A4.toInt()),
        ThemePreset("Samsung Blue", 0xFF1428A0.toInt()),
        ThemePreset("Ocean Cyan", 0xFF0097A7.toInt()),
        ThemePreset("Teal", 0xFF00897B.toInt()),
        ThemePreset("Emerald", 0xFF0F9D58.toInt()),
        ThemePreset("Lime", 0xFF689F38.toInt()),
        ThemePreset("Amber Gold", 0xFFF9A825.toInt()),
        ThemePreset("Sunset Orange", 0xFFF4511E.toInt()),
        ThemePreset("Crimson", 0xFFD32F2F.toInt()),
        ThemePreset("Sakura Pink", 0xFFE91E63.toInt()),
        ThemePreset("Electric Violet", 0xFF7C4DFF.toInt()),
        ThemePreset("Monochrome", 0xFF607D8B.toInt()),
    )

    fun nameForSeed(argb: Int): String? =
        all.firstOrNull { (it.argb and 0xFFFFFF) == (argb and 0xFFFFFF) }?.name
}

data class ThemeConfig(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val colorSource: ThemeColorSource = ThemeColorSource.DYNAMIC,
    val seedColorArgb: Int = ThemePresets.DEFAULT_SEED_ARGB,
) {
    fun summaryLabel(supportsDynamic: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S): String {
        val accent = when {
            colorSource == ThemeColorSource.DYNAMIC && supportsDynamic -> "Material You"
            colorSource == ThemeColorSource.PRESET -> ThemePresets.nameForSeed(seedColorArgb) ?: formatHex(seedColorArgb)
            else -> formatHex(seedColorArgb)
        }
        return "${mode.label} · $accent"
    }

    companion object {
        fun formatHex(argb: Int): String = String.format("#%06X", argb and 0xFFFFFF)
    }
}

/**
 * Generates a full Material 3 [ColorScheme] (including the 5-step surface container ladder)
 * from any arbitrary ARGB seed color, with WCAG-checked foreground contrast and optional
 * true-black AMOLED surface overrides.
 */
fun buildColorSchemeFromSeed(
    seedArgb: Int,
    dark: Boolean,
    amoled: Boolean,
): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seedArgb or 0xFF000000.toInt(), hsl)
    val hue = hsl[0]
    val sat = hsl[1]
    val light = hsl[2]

    val isNeutralSeed = sat < 0.06f
    val pSat = if (isNeutralSeed) 0f else sat.coerceIn(0.18f, 0.94f)
    val secHue = (hue + 18f) % 360f
    val sSat = if (isNeutralSeed) 0f else (sat * 0.36f).coerceIn(0.08f, 0.38f)
    val terHue = (hue + 56f) % 360f
    val tSat = if (isNeutralSeed) 0f else (sat * 0.54f).coerceIn(0.14f, 0.56f)
    val nSat = if (isNeutralSeed) 0f else (sat * 0.10f).coerceAtMost(0.08f)
    val nvSat = if (isNeutralSeed) 0f else (sat * 0.16f).coerceAtMost(0.13f)

    val base = if (dark) {
        val primary = hslColor(hue, (pSat * 0.92f).coerceAtMost(0.95f), if (isNeutralSeed) 0.84f else 0.74f)
        val onPrimary = bestOnColor(primary, hslColor(hue, pSat, 0.12f), Color.White)
        val primaryContainer = hslColor(hue, (pSat * 0.85f).coerceAtMost(0.88f), if (isNeutralSeed) 0.24f else 0.27f)
        val onPrimaryContainer = bestOnColor(primaryContainer, hslColor(hue, pSat, 0.10f), hslColor(hue, pSat, 0.92f))

        val secondary = hslColor(secHue, sSat, 0.78f)
        val onSecondary = bestOnColor(secondary, hslColor(secHue, sSat, 0.15f), Color.White)
        val secondaryContainer = hslColor(secHue, sSat, 0.27f)
        val onSecondaryContainer = hslColor(secHue, sSat, 0.91f)

        val tertiary = hslColor(terHue, tSat, 0.80f)
        val onTertiary = bestOnColor(tertiary, hslColor(terHue, tSat, 0.16f), Color.White)
        val tertiaryContainer = hslColor(terHue, tSat, 0.29f)
        val onTertiaryContainer = hslColor(terHue, tSat, 0.92f)

        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
            background = hslColor(hue, nSat, 0.08f),
            onBackground = hslColor(hue, nSat, 0.90f),
            surface = hslColor(hue, nSat, 0.08f),
            onSurface = hslColor(hue, nSat, 0.90f),
            surfaceVariant = hslColor(hue, nvSat, 0.28f),
            onSurfaceVariant = hslColor(hue, nvSat, 0.78f),
            outline = hslColor(hue, nvSat, 0.56f),
            outlineVariant = hslColor(hue, nvSat, 0.28f),
            inverseSurface = hslColor(hue, nSat, 0.90f),
            inverseOnSurface = hslColor(hue, nSat, 0.19f),
            inversePrimary = hslColor(hue, pSat, 0.36f),
            surfaceDim = hslColor(hue, nSat, 0.07f),
            surfaceBright = hslColor(hue, nSat, 0.23f),
            surfaceContainerLowest = hslColor(hue, nSat, 0.055f),
            surfaceContainerLow = hslColor(hue, nSat, 0.105f),
            surfaceContainer = hslColor(hue, nSat, 0.125f),
            surfaceContainerHigh = hslColor(hue, nSat, 0.165f),
            surfaceContainerHighest = hslColor(hue, nSat, 0.21f),
        )
    } else {
        val primaryLightness = if (isNeutralSeed) 0.24f else light.coerceIn(0.28f, 0.44f)
        val primary = hslColor(hue, pSat, primaryLightness)
        val onPrimary = bestOnColor(primary, Color(0xFF111318), Color.White)
        val primaryContainer = hslColor(hue, (pSat * 0.85f).coerceAtMost(0.90f), 0.90f)
        val onPrimaryContainer = bestOnColor(primaryContainer, hslColor(hue, pSat, 0.14f), Color.White)

        val secondary = hslColor(secHue, sSat, 0.38f)
        val onSecondary = bestOnColor(secondary, Color(0xFF111318), Color.White)
        val secondaryContainer = hslColor(secHue, sSat, 0.90f)
        val onSecondaryContainer = hslColor(secHue, sSat, 0.15f)

        val tertiary = hslColor(terHue, tSat, 0.40f)
        val onTertiary = bestOnColor(tertiary, Color(0xFF111318), Color.White)
        val tertiaryContainer = hslColor(terHue, tSat, 0.91f)
        val onTertiaryContainer = hslColor(terHue, tSat, 0.15f)

        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
            background = hslColor(hue, nSat, 0.985f),
            onBackground = hslColor(hue, nSat, 0.11f),
            surface = hslColor(hue, nSat, 0.985f),
            onSurface = hslColor(hue, nSat, 0.11f),
            surfaceVariant = hslColor(hue, nvSat, 0.89f),
            onSurfaceVariant = hslColor(hue, nvSat, 0.30f),
            outline = hslColor(hue, nvSat, 0.48f),
            outlineVariant = hslColor(hue, nvSat, 0.78f),
            inverseSurface = hslColor(hue, nSat, 0.19f),
            inverseOnSurface = hslColor(hue, nSat, 0.95f),
            inversePrimary = hslColor(hue, pSat, 0.76f),
            surfaceDim = hslColor(hue, nSat, 0.86f),
            surfaceBright = hslColor(hue, nSat, 0.99f),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = hslColor(hue, nSat, 0.96f),
            surfaceContainer = hslColor(hue, nSat, 0.94f),
            surfaceContainerHigh = hslColor(hue, nSat, 0.915f),
            surfaceContainerHighest = hslColor(hue, nSat, 0.89f),
        )
    }

    return if (dark && amoled) base.toAmoledBlack() else base
}

private fun ColorScheme.toAmoledBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF1A1C20),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0B0E),
    surfaceContainer = Color(0xFF101216),
    surfaceContainerHigh = Color(0xFF181B20),
    surfaceContainerHighest = Color(0xFF20242B),
    outlineVariant = Color(0xFF282C34),
)

private fun hslColor(h: Float, s: Float, l: Float): Color {
    val normH = ((h % 360f) + 360f) % 360f
    return Color(ColorUtils.HSLToColor(floatArrayOf(normH, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))
}

private fun bestOnColor(bg: Color, darkCandidate: Color, lightCandidate: Color): Color {
    val bgInt = bg.toArgb()
    val cDark = ColorUtils.calculateContrast(darkCandidate.toArgb(), bgInt)
    val cLight = ColorUtils.calculateContrast(lightCandidate.toArgb(), bgInt)
    return if (cLight >= cDark) lightCandidate else darkCandidate
}

/** M3 shape scale (extra-small → extra-large). */
private val WonderfulShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Stock M3 type scale; screens pick roles instead of overriding weights. */
private val WonderfulTypography = Typography()

@Composable
fun WonderfulTheme(
    config: ThemeConfig = ThemeConfig(),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (config.mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val amoled = config.mode == ThemeMode.AMOLED

    val context = LocalContext.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = when {
        config.colorSource == ThemeColorSource.DYNAMIC && supportsDynamic -> {
            val base = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (amoled) base.toAmoledBlack() else base
        }
        else -> buildColorSchemeFromSeed(
            seedArgb = config.seedColorArgb,
            dark = darkTheme,
            amoled = amoled,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = scheme,
        shapes = WonderfulShapes,
        typography = WonderfulTypography,
        content = content,
    )
}
