package com.showden.hop.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import kotlinx.coroutines.delay

/**
 * Non-blocking <550ms typed CLI boot signature displayed once on cold start if enabled.
 * Never intercepts touch input.
 */
@Composable
fun BootLineOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHopPalette.current
    val fullText = "hop_ · type. hop. done."
    var charCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(visible, palette.animDurationMs) {
        if (!visible) return@LaunchedEffect
        if (palette.animDurationMs == 0) {
            onFinished()
            return@LaunchedEffect
        }
        for (i in 1..fullText.length) {
            charCount = i
            delay(14L)
        }
        delay(190L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopStart
    ) {
        AnimatedVisibility(
            visible = visible && palette.animDurationMs > 0,
            enter = fadeIn(tween(80)),
            exit = fadeOut(tween(140))
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(palette.cornerRadius))
                    .background(palette.surfaceElevated.copy(alpha = 0.92f))
                    .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ">",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.accent
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = fullText.take(charCount) + if (charCount < fullText.length) "_" else "",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.onSurface
                )
            }
        }
    }
}
