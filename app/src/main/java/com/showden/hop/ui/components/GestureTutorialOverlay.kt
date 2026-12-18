package com.showden.hop.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette

private data class TutorialStep(
    val title: String,
    val description: String,
    val gestureHint: String
)

private val TUTORIAL_STEPS = listOf(
    TutorialStep(
        title = "tap tabs",
        description = "tap the tab counter button to open your full-screen tab overview with cards, list view, and swipe-to-close.",
        gestureHint = "tap [ 4 ]"
    ),
    TutorialStep(
        title = "hop list",
        description = "press and hold the tab counter, then slide vertically to preview open tabs and release on the one you want.",
        gestureHint = "hold & slide"
    ),
    TutorialStep(
        title = "swipe address bar",
        description = "swipe left or right directly across the address bar to jump between neighboring tabs one-handed.",
        gestureHint = "<--  swipe  -->"
    )
)

@Composable
fun GestureTutorialOverlay(
    onFinish: () -> Unit
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = TUTORIAL_STEPS[stepIndex]

    val transition = rememberInfiniteTransition(label = "tutorial_motion")
    val animPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "phase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.86f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clip(corner)
                .background(palette.surface)
                .border(1.dp, palette.accent, corner)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "gestures ${stepIndex + 1}/${TUTORIAL_STEPS.size}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.accent
                )
                Text(
                    text = "skip",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.muted,
                    modifier = Modifier
                        .clip(corner)
                        .clickable(onClick = onFinish)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }

            // Animated diagram
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(corner)
                    .background(palette.background)
                    .border(1.dp, palette.divider, corner),
                contentAlignment = Alignment.Center
            ) {
                when (stepIndex) {
                    0 -> {
                        val scaleAlpha = 0.4f + animPhase * 0.6f
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 38.dp)
                                .clip(corner)
                                .border(1.5.dp, palette.accent.copy(alpha = scaleAlpha), corner),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "4",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.accent
                            )
                        }
                    }

                    1 -> {
                        val slideOffsetY = ((-24f) + animPhase * 48f).toInt()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("~/start", "docs.org", "news").forEachIndexed { i, title ->
                                    val active = (animPhase < 0.33f && i == 0) || (animPhase in 0.33f..0.66f && i == 1) || (animPhase > 0.66f && i == 2)
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) palette.accent else palette.muted,
                                        modifier = Modifier
                                            .clip(corner)
                                            .background(if (active) palette.accent.copy(alpha = 0.16f) else palette.surface)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(0, slideOffsetY) }
                                    .size(16.dp)
                                    .clip(corner)
                                    .background(palette.accent)
                            )
                        }
                    }

                    else -> {
                        val offsetX = ((-34f) + animPhase * 68f).toInt()
                        Row(
                            modifier = Modifier
                                .offset { IntOffset(offsetX, 0) }
                                .width(176.dp)
                                .height(36.dp)
                                .clip(corner)
                                .background(palette.surface)
                                .border(1.dp, palette.accent, corner)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("<", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                            Text("example.org", style = MaterialTheme.typography.labelMedium, color = palette.onBackground)
                            Text(">", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                        }
                    }
                }
            }

            Text(
                text = step.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.onBackground
            )

            Text(
                text = step.description,
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TUTORIAL_STEPS.indices.forEach { i ->
                        Box(
                            modifier = Modifier
                                .size(width = if (i == stepIndex) 18.dp else 8.dp, height = 6.dp)
                                .clip(corner)
                                .background(if (i == stepIndex) palette.accent else palette.divider)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (stepIndex > 0) {
                        HopButton(
                            text = "back",
                            onClick = { stepIndex-- }
                        )
                    }
                    HopButton(
                        text = if (stepIndex < TUTORIAL_STEPS.lastIndex) "next" else "got it",
                        primary = true,
                        onClick = {
                            if (stepIndex < TUTORIAL_STEPS.lastIndex) stepIndex++ else onFinish()
                        }
                    )
                }
            }
        }
    }
}
