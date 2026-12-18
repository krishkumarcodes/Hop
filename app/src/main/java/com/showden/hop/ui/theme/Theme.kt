package com.showden.hop.ui.theme

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class UiDensity(val id: String, val label: String, val itemVerticalPadding: Dp) {
    COMPACT("compact", "compact", 8.dp),
    COZY("cozy", "cozy", 12.dp),
    RELAXED("relaxed", "relaxed", 16.dp);

    companion object {
        fun fromId(id: String?): UiDensity = entries.firstOrNull { it.id == id } ?: COZY
    }
}

enum class AnimSpeed(val id: String, val label: String, val durationMs: Int) {
    OFF("off", "off", 0),
    FAST("fast", "fast (110ms)", 110),
    NORMAL("normal", "normal (180ms)", 180);

    companion object {
        fun fromId(id: String?): AnimSpeed = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

@Immutable
data class HopPalette(
    val themeId: HopThemeId,
    val isLight: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val onBackground: Color,
    val onSurface: Color,
    val muted: Color,
    val divider: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val warning: Color,
    val cornerRadius: Dp,
    val density: UiDensity,
    val iconStrokeScale: Float,
    val animDurationMs: Int
)

val LocalHopPalette = staticCompositionLocalOf {
    val t = HopThemeId.INK
    HopPalette(
        themeId = t,
        isLight = t.isLight,
        background = t.background,
        surface = t.surface,
        surfaceElevated = t.surfaceElevated,
        onBackground = t.onBackground,
        onSurface = t.onBackground,
        muted = t.muted,
        divider = t.divider,
        accent = t.defaultAccent,
        onAccent = t.onAccent,
        danger = t.danger,
        warning = t.warning,
        cornerRadius = 2.dp,
        density = UiDensity.COZY,
        iconStrokeScale = 1.0f,
        animDurationMs = 180
    )
}

@Composable
fun HopTheme(
    themeId: HopThemeId = HopThemeId.INK,
    customAccentHex: String? = null,
    fullCustomThemeSeed: String? = null,
    fullCustomThemeForceLight: Boolean? = null,
    siteThemeColor: Color? = null,
    cornerRadiusDp: Int = 2,
    uiFont: AppFontChoice = AppFontChoice.MONO,
    uiFontScale: Float = 1.0f,
    density: UiDensity = UiDensity.COZY,
    iconStrokeScale: Float = 1.0f,
    animSpeed: AnimSpeed = AnimSpeed.NORMAL,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemReduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }

    val generated = remember(fullCustomThemeSeed, fullCustomThemeForceLight) {
        if (!fullCustomThemeSeed.isNullOrBlank()) {
            generateFullThemeFromSeed(fullCustomThemeSeed, fullCustomThemeForceLight)
        } else null
    }

    val baseBg = generated?.background ?: themeId.background
    val baseSurf = generated?.surface ?: themeId.surface
    val baseElev = generated?.surfaceElevated ?: themeId.surfaceElevated
    val baseOnBg = generated?.onBackground ?: themeId.onBackground
    val baseMuted = generated?.muted ?: themeId.muted
    val baseDiv = generated?.divider ?: themeId.divider
    val isLight = generated?.isLight ?: themeId.isLight

    val customColor = parseHexColorOrNull(customAccentHex)
    val rawAccent = siteThemeColor ?: customColor ?: generated?.accent ?: themeId.defaultAccent
    val accent = ensureContrast(
        fg = rawAccent,
        bg = baseBg,
        minRatio = if (isLight) 3.6f else 4.2f,
        preferDarker = isLight
    )
    val onAccent = accent.contrastForeground()

    val radius = cornerRadiusDp.coerceIn(0, 8).dp
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(radius),
        small = RoundedCornerShape(radius),
        medium = RoundedCornerShape(radius),
        large = RoundedCornerShape((radius.value + 1f).coerceAtMost(8f).dp),
        extraLarge = RoundedCornerShape((radius.value + 2f).coerceAtMost(8f).dp)
    )

    val effectiveAnimMs = if (systemReduceMotion) 0 else animSpeed.durationMs

    val palette = HopPalette(
        themeId = themeId,
        isLight = isLight,
        background = baseBg,
        surface = baseSurf,
        surfaceElevated = baseElev,
        onBackground = baseOnBg,
        onSurface = baseOnBg,
        muted = baseMuted,
        divider = baseDiv,
        accent = accent,
        onAccent = onAccent,
        danger = generated?.danger ?: themeId.danger,
        warning = generated?.warning ?: themeId.warning,
        cornerRadius = radius,
        density = density,
        iconStrokeScale = iconStrokeScale,
        animDurationMs = effectiveAnimMs
    )

    val colorScheme = if (isLight) {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = palette.muted,
            onSecondary = palette.background,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.muted,
            outline = palette.divider,
            outlineVariant = palette.divider,
            error = palette.danger,
            onError = palette.background
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = palette.muted,
            onSecondary = palette.background,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onSurface,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.muted,
            outline = palette.divider,
            outlineVariant = palette.divider,
            error = palette.danger,
            onError = palette.background
        )
    }

    val typography = remember(uiFont, uiFontScale) { buildHopTypography(uiFont, uiFontScale) }

    CompositionLocalProvider(LocalHopPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
