package com.showden.hop.ui.theme

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * 12 curated terminal themes: all distinct in surface, divider, and accent.
 * Strictly zero neon, zero green.
 */
enum class HopThemeId(
    val id: String,
    val displayName: String,
    val isLight: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val onBackground: Color,
    val muted: Color,
    val divider: Color,
    val defaultAccent: Color,
    val onAccent: Color,
    val danger: Color,
    val warning: Color
) {
    INK(
        id = "ink",
        displayName = "ink",
        isLight = false,
        background = Color(0xFF111113),
        surface = Color(0xFF18181B),
        surfaceElevated = Color(0xFF222226),
        onBackground = Color(0xFFF4F2ED),
        muted = Color(0xFF8E8D8A),
        divider = Color(0xFF2A2A2F),
        defaultAccent = Color(0xFFE86A50),
        onAccent = Color(0xFF111113),
        danger = Color(0xFFD65A5A),
        warning = Color(0xFFD99B4E)
    ),
    PAPER(
        id = "paper",
        displayName = "paper",
        isLight = true,
        background = Color(0xFFF7F5F0),
        surface = Color(0xFFEFECE4),
        surfaceElevated = Color(0xFFE4E0D6),
        onBackground = Color(0xFF1A1917),
        muted = Color(0xFF6B6760),
        divider = Color(0xFFD4CFC4),
        defaultAccent = Color(0xFFC85038),
        onAccent = Color(0xFFF7F5F0),
        danger = Color(0xFFB33E3E),
        warning = Color(0xFFA86F24)
    ),
    AMOLED(
        id = "amoled",
        displayName = "amoled",
        isLight = false,
        background = Color(0xFF000000),
        surface = Color(0xFF0B0B0D),
        surfaceElevated = Color(0xFF161619),
        onBackground = Color(0xFFF2F0EB),
        muted = Color(0xFF82817E),
        divider = Color(0xFF1F1F24),
        defaultAccent = Color(0xFFE86A50),
        onAccent = Color(0xFF000000),
        danger = Color(0xFFD65A5A),
        warning = Color(0xFFD99B4E)
    ),
    AMBER_ASH(
        id = "amber",
        displayName = "amber ash",
        isLight = false,
        background = Color(0xFF161311),
        surface = Color(0xFF1F1A17),
        surfaceElevated = Color(0xFF2B241F),
        onBackground = Color(0xFFF3EAE0),
        muted = Color(0xFF9C8D7E),
        divider = Color(0xFF352C26),
        defaultAccent = Color(0xFFD98A3C),
        onAccent = Color(0xFF161311),
        danger = Color(0xFFD16058),
        warning = Color(0xFFE0A44B)
    ),
    ROSE_CLAY(
        id = "rose",
        displayName = "rose clay",
        isLight = false,
        background = Color(0xFF181416),
        surface = Color(0xFF221C1F),
        surfaceElevated = Color(0xFF2E262A),
        onBackground = Color(0xFFF5ECEE),
        muted = Color(0xFFA38F96),
        divider = Color(0xFF3A2F35),
        defaultAccent = Color(0xFFD4727E),
        onAccent = Color(0xFF181416),
        danger = Color(0xFFD65C68),
        warning = Color(0xFFD4975A)
    ),
    DEEP_NAVY(
        id = "navy",
        displayName = "deep navy",
        isLight = false,
        background = Color(0xFF0E131B),
        surface = Color(0xFF151C28),
        surfaceElevated = Color(0xFF1E2838),
        onBackground = Color(0xFFEDF1F7),
        muted = Color(0xFF8391A6),
        divider = Color(0xFF273448),
        defaultAccent = Color(0xFF6B9AD4),
        onAccent = Color(0xFF0E131B),
        danger = Color(0xFFD46A6A),
        warning = Color(0xFFD6A058)
    ),
    MONO_GREY(
        id = "mono",
        displayName = "mono grey",
        isLight = false,
        background = Color(0xFF1A1A1A),
        surface = Color(0xFF232323),
        surfaceElevated = Color(0xFF2E2E2E),
        onBackground = Color(0xFFEBEBEB),
        muted = Color(0xFF8C8C8C),
        divider = Color(0xFF3A3A3A),
        defaultAccent = Color(0xFFD4D4D4),
        onAccent = Color(0xFF1A1A1A),
        danger = Color(0xFFC96868),
        warning = Color(0xFFC99D5D)
    ),
    NORD_FROST(
        id = "nord",
        displayName = "nord frost",
        isLight = false,
        background = Color(0xFF2E3440),
        surface = Color(0xFF3B4252),
        surfaceElevated = Color(0xFF434C5E),
        onBackground = Color(0xFFECEFF4),
        muted = Color(0xFF9AA5B8),
        divider = Color(0xFF4C566A),
        defaultAccent = Color(0xFF88C0D0),
        onAccent = Color(0xFF2E3440),
        danger = Color(0xFFBF616A),
        warning = Color(0xFFEBCB8B)
    ),
    SEPIA_DESK(
        id = "sepia",
        displayName = "sepia desk",
        isLight = true,
        background = Color(0xFFF2E8D5),
        surface = Color(0xFFE7DAC2),
        surfaceElevated = Color(0xFFDCCCB0),
        onBackground = Color(0xFF2C2318),
        muted = Color(0xFF75644E),
        divider = Color(0xFFC9B79B),
        defaultAccent = Color(0xFF9C4A27),
        onAccent = Color(0xFFF2E8D5),
        danger = Color(0xFFA83A32),
        warning = Color(0xFF9E6B1E)
    ),
    PLUM_NIGHT(
        id = "plum",
        displayName = "plum night",
        isLight = false,
        background = Color(0xFF16111B),
        surface = Color(0xFF201927),
        surfaceElevated = Color(0xFF2B2235),
        onBackground = Color(0xFFF1ECF6),
        muted = Color(0xFF9B8EAD),
        divider = Color(0xFF392E45),
        defaultAccent = Color(0xFFC68AC9),
        onAccent = Color(0xFF16111B),
        danger = Color(0xFFD66A78),
        warning = Color(0xFFD8A05E)
    ),
    COBALT(
        id = "cobalt",
        displayName = "cobalt",
        isLight = false,
        background = Color(0xFF0C1524),
        surface = Color(0xFF132036),
        surfaceElevated = Color(0xFF1B2D4A),
        onBackground = Color(0xFFEBF2FC),
        muted = Color(0xFF889EC0),
        divider = Color(0xFF243A5E),
        defaultAccent = Color(0xFF5D9CEC),
        onAccent = Color(0xFF0C1524),
        danger = Color(0xFFD96C75),
        warning = Color(0xFFDCA55C)
    ),
    OXIDE_RED(
        id = "oxide",
        displayName = "oxide red",
        isLight = false,
        background = Color(0xFF181111),
        surface = Color(0xFF231818),
        surfaceElevated = Color(0xFF302020),
        onBackground = Color(0xFFF5ECEA),
        muted = Color(0xFFA48B88),
        divider = Color(0xFF3E2A2A),
        defaultAccent = Color(0xFFD45B4E),
        onAccent = Color(0xFF181111),
        danger = Color(0xFFE06C62),
        warning = Color(0xFFD99852)
    );

    companion object {
        fun fromId(raw: String?): HopThemeId {
            val normalized = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull {
                it.id == normalized || it.displayName == normalized || it.name.lowercase() == normalized
            } ?: INK
        }
    }
}

data class GeneratedThemeSpec(
    val name: String,
    val isLight: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val onBackground: Color,
    val muted: Color,
    val divider: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val warning: Color
)

/**
 * Generates a full readable terminal theme from any single hex color,
 * ensuring WCAG contrast >= 4.5:1 for text and avoiding neon/green hues.
 */
fun generateFullThemeFromSeed(seedHex: String, forceLight: Boolean? = null, name: String = "custom"): GeneratedThemeSpec {
    val rawSeed = parseHexColorOrNull(seedHex) ?: HopThemeId.INK.defaultAccent
    val safeSeed = sanitizeNoGreenNoNeon(rawSeed)
    val hsv = colorToHsvArray(safeSeed)
    val hue = hsv[0]
    val seedSat = hsv[1].coerceIn(0.18f, 0.72f)
    val isLight = forceLight ?: (hsv[2] > 0.78f && hsv[1] < 0.25f)

    return if (isLight) {
        val bg = hsvColor(hue, (seedSat * 0.14f).coerceAtMost(0.12f), 0.96f)
        val surf = hsvColor(hue, (seedSat * 0.18f).coerceAtMost(0.16f), 0.91f)
        val elev = hsvColor(hue, (seedSat * 0.22f).coerceAtMost(0.20f), 0.86f)
        val onBg = hsvColor(hue, 0.14f, 0.12f)
        val muted = hsvColor(hue, 0.10f, 0.42f)
        val div = hsvColor(hue, 0.14f, 0.79f)
        val accent = ensureContrast(
            fg = hsvColor(hue, seedSat.coerceIn(0.42f, 0.72f), 0.62f),
            bg = bg,
            minRatio = 3.8f,
            preferDarker = true
        )
        GeneratedThemeSpec(
            name = name,
            isLight = true,
            background = bg,
            surface = surf,
            surfaceElevated = elev,
            onBackground = onBg,
            muted = muted,
            divider = div,
            accent = accent,
            onAccent = accent.contrastForeground(),
            danger = Color(0xFFB33E3E),
            warning = Color(0xFFA86F24)
        )
    } else {
        val bg = hsvColor(hue, (seedSat * 0.35f).coerceAtMost(0.28f), 0.08f)
        val surf = hsvColor(hue, (seedSat * 0.35f).coerceAtMost(0.30f), 0.12f)
        val elev = hsvColor(hue, (seedSat * 0.35f).coerceAtMost(0.32f), 0.17f)
        val onBg = hsvColor(hue, 0.06f, 0.95f)
        val muted = hsvColor(hue, 0.10f, 0.60f)
        val div = hsvColor(hue, 0.20f, 0.23f)
        val accent = ensureContrast(
            fg = hsvColor(hue, seedSat.coerceIn(0.38f, 0.70f), 0.82f),
            bg = bg,
            minRatio = 4.5f,
            preferDarker = false
        )
        GeneratedThemeSpec(
            name = name,
            isLight = false,
            background = bg,
            surface = surf,
            surfaceElevated = elev,
            onBackground = onBg,
            muted = muted,
            divider = div,
            accent = accent,
            onAccent = accent.contrastForeground(),
            danger = Color(0xFFD65A5A),
            warning = Color(0xFFD99B4E)
        )
    }
}

/**
 * Extracts a harmonious muted accent hex from a wallpaper Bitmap without extra dependencies.
 */
fun extractWallpaperSeedHex(bitmap: Bitmap): String {
    val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
    var bestColor = HopThemeId.INK.defaultAccent
    var bestScore = -1f

    for (x in 0 until scaled.width) {
        for (y in 0 until scaled.height) {
            val px = scaled.getPixel(x, y)
            val c = Color(px)
            val hsv = colorToHsvArray(c)
            val hue = hsv[0]
            val sat = hsv[1]
            val valL = hsv[2]
            // Avoid pure black/white and avoid green band (80..165 deg)
            if (valL < 0.18f || valL > 0.94f) continue
            val isGreen = hue in 80f..165f
            val score = sat * (1f - abs(valL - 0.55f)) * (if (isGreen) 0.15f else 1f)
            if (score > bestScore) {
                bestScore = score
                bestColor = c
            }
        }
    }
    if (scaled !== bitmap) scaled.recycle()
    return sanitizeNoGreenNoNeon(bestColor).toHexString()
}

private fun sanitizeNoGreenNoNeon(color: Color): Color {
    val hsv = colorToHsvArray(color)
    // Shift green hues (80..165) gently toward warm amber or slate-blue
    if (hsv[0] in 80f..165f) {
        hsv[0] = if (hsv[0] < 122f) 34f else 208f
    }
    // Cap saturation to avoid neon harshness
    hsv[1] = hsv[1].coerceAtMost(0.72f)
    return hsvColor(hsv[0], hsv[1], hsv[2])
}

private fun colorToHsvArray(c: Color): FloatArray {
    val r = c.red.coerceIn(0f, 1f)
    val g = c.green.coerceIn(0f, 1f)
    val b = c.blue.coerceIn(0f, 1f)
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC

    val h = when {
        delta <= 1e-6f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }

    val s = if (maxC <= 1e-6f) 0f else delta / maxC
    return floatArrayOf(h, s, maxC)
}

private fun hsvColor(h: Float, s: Float, v: Float): Color {
    val hue = ((h % 360f) + 360f) % 360f
    val sat = s.coerceIn(0f, 1f)
    val value = v.coerceIn(0f, 1f)
    val c = value * sat
    val x = c * (1f - abs((hue / 60f) % 2f - 1f))
    val m = value - c
    val (rp, gp, bp) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (rp + m).coerceIn(0f, 1f),
        green = (gp + m).coerceIn(0f, 1f),
        blue = (bp + m).coerceIn(0f, 1f),
        alpha = 1f
    )
}

fun contrastRatio(c1: Color, c2: Color): Float {
    val l1 = c1.relativeLuminance()
    val l2 = c2.relativeLuminance()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

fun Color.relativeLuminance(): Float {
    fun channel(v: Float): Float =
        if (v <= 0.03928f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}

fun ensureContrast(fg: Color, bg: Color, minRatio: Float = 4.5f, preferDarker: Boolean = false): Color {
    if (contrastRatio(fg, bg) >= minRatio) return fg
    val hsv = colorToHsvArray(fg)
    for (step in 1..20) {
        hsv[2] = if (preferDarker) (hsv[2] - 0.04f).coerceAtLeast(0.08f) else (hsv[2] + 0.04f).coerceAtMost(0.96f)
        val candidate = hsvColor(hsv[0], hsv[1], hsv[2])
        if (contrastRatio(candidate, bg) >= minRatio) return candidate
    }
    return if (bg.relativeLuminance() > 0.5f) Color(0xFF1A1917) else Color(0xFFF4F2ED)
}

fun parseHexColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length != 6 && cleaned.length != 8) return null
    return try {
        val value = cleaned.toLong(16)
        if (cleaned.length == 6) {
            Color((0xFF000000L or value).toInt())
        } else {
            Color(value.toInt())
        }
    } catch (_: NumberFormatException) {
        null
    }
}

fun Color.toHexString(): String {
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

fun Color.contrastForeground(): Color {
    val luminance = relativeLuminance()
    return if (luminance > 0.42f) Color(0xFF111113) else Color(0xFFF7F5F0)
}
