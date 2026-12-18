package com.showden.hop.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.showden.hop.R

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val LoraSerifFamily = FontFamily(
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.Medium),
    Font(R.font.lora, FontWeight.SemiBold),
    Font(R.font.lora, FontWeight.Bold)
)

enum class AppFontChoice(val id: String, val label: String) {
    MONO("mono", "jetbrains mono"),
    GROTESK("grotesk", "space grotesk"),
    SERIF("serif", "lora serif");

    fun toFontFamily(): FontFamily = when (this) {
        MONO -> JetBrainsMonoFamily
        GROTESK -> SpaceGroteskFamily
        SERIF -> LoraSerifFamily
    }

    companion object {
        fun fromId(id: String?): AppFontChoice =
            entries.firstOrNull { it.id == id } ?: MONO
    }
}

fun buildHopTypography(uiFont: AppFontChoice = AppFontChoice.MONO, scale: Float = 1.0f): Typography {
    val bodyFam = uiFont.toFontFamily()
    val s = scale.coerceIn(0.85f, 1.3f)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Bold,
            fontSize = (34f * s).sp,
            lineHeight = (40f * s).sp,
            letterSpacing = (-0.6).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.SemiBold,
            fontSize = (22f * s).sp,
            lineHeight = (28f * s).sp,
            letterSpacing = (-0.3).sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.SemiBold,
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = 0.sp
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Medium,
            fontSize = (14f * s).sp,
            lineHeight = (19f * s).sp,
            letterSpacing = 0.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Normal,
            fontSize = (15f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = 0.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Normal,
            fontSize = (13.5f * s).sp,
            lineHeight = (19f * s).sp,
            letterSpacing = 0.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * s).sp,
            lineHeight = (17f * s).sp,
            letterSpacing = 0.1.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Medium,
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp,
            letterSpacing = 0.2.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Medium,
            fontSize = (11.5f * s).sp,
            lineHeight = (15f * s).sp,
            letterSpacing = 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFam,
            fontWeight = FontWeight.Normal,
            fontSize = (10.5f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = 0.2.sp
        )
    )
}

val HopTypography = buildHopTypography()
