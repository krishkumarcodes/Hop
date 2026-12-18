package com.showden.hop.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import java.util.Locale

/**
 * Vector HOP brand mark matching the launcher icon:
 * bold architectural left & lower-right pillars joined by a leaping diagonal hop bridge & apex block.
 */
@Composable
fun HopLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    promptColor: Color = LocalHopPalette.current.onBackground,
    accentColor: Color = LocalHopPalette.current.accent
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Left architectural pillar (normalized from 32..42 within 32..76 -> padded 0.08..0.92)
        val leftPillar = Path().apply {
            moveTo(w * 0.08f, h * 0.08f)
            lineTo(w * 0.27f, h * 0.08f)
            lineTo(w * 0.27f, h * 0.92f)
            lineTo(w * 0.08f, h * 0.92f)
            close()
        }
        drawPath(path = leftPillar, color = promptColor)

        // Right lower architectural pillar (normalized from 66..76, 47..76)
        val rightPillar = Path().apply {
            moveTo(w * 0.73f, h * 0.37f)
            lineTo(w * 0.92f, h * 0.37f)
            lineTo(w * 0.92f, h * 0.92f)
            lineTo(w * 0.73f, h * 0.92f)
            close()
        }
        drawPath(path = rightPillar, color = promptColor)

        // Leaping coral hop bridge + raised apex block (normalized from 45..76, 32..64)
        val hopBridge = Path().apply {
            moveTo(w * 0.33f, h * 0.44f)
            lineTo(w * 0.69f, h * 0.08f)
            lineTo(w * 0.92f, h * 0.08f)
            lineTo(w * 0.92f, h * 0.29f)
            lineTo(w * 0.73f, h * 0.29f)
            lineTo(w * 0.33f, h * 0.69f)
            close()
        }
        drawPath(path = hopBridge, color = accentColor)
    }
}

@Composable
fun HopDivider(modifier: Modifier = Modifier) {
    val palette = LocalHopPalette.current
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = palette.divider
    )
}

@Composable
fun HopSectionLabel(text: String, modifier: Modifier = Modifier) {
    val palette = LocalHopPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            text = text.lowercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
            color = palette.muted
        )
    }
}

fun formatByteSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}
