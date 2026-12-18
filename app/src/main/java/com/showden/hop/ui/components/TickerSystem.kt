package com.showden.hop.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.showden.hop.data.prefs.BarPosition
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import kotlinx.coroutines.delay

enum class TickerTone {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

data class TickerMessage(
    val id: Long,
    val text: String,
    val tone: TickerTone = TickerTone.INFO,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val durationMs: Long = 2200L
)

/**
 * Single non-stacking terminal ticker notification system replacing Android Toast.
 * Only 1 line is visible at a time; queued messages cycle smoothly without overlapping.
 */
@Composable
fun TickerHost(
    currentMessage: TickerMessage?,
    position: BarPosition,
    commandBarPosition: BarPosition,
    isCommandFocused: Boolean,
    onDismissCurrent: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHopPalette.current
    val corner = RoundedCornerShape(palette.cornerRadius)

    LaunchedEffect(currentMessage?.id) {
        val msg = currentMessage ?: return@LaunchedEffect
        delay(msg.durationMs)
        onDismissCurrent(msg.id)
    }

    val effectiveAtBottom = position == BarPosition.BOTTOM && !isCommandFocused
    val insetModifier = if (effectiveAtBottom) Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    else Modifier.windowInsetsPadding(WindowInsets.statusBars)

    val topOffset = if (!effectiveAtBottom && commandBarPosition == BarPosition.TOP && !isCommandFocused) 64.dp else 10.dp
    val bottomOffset = if (effectiveAtBottom && commandBarPosition == BarPosition.BOTTOM) 64.dp else 12.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(insetModifier)
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = topOffset,
                bottom = bottomOffset
            ),
        contentAlignment = if (effectiveAtBottom) Alignment.BottomCenter else Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = currentMessage,
            transitionSpec = {
                val enter = fadeIn(tween(140)) + slideInVertically(tween(140)) {
                    if (effectiveAtBottom) it / 2 else -it / 2
                }
                val exit = fadeOut(tween(110)) + slideOutVertically(tween(110)) {
                    if (effectiveAtBottom) it / 2 else -it / 2
                }
                enter.togetherWith(exit)
            },
            label = "ticker_host"
        ) { msg ->
            if (msg != null) {
                val toneColor = when (msg.tone) {
                    TickerTone.INFO -> palette.accent
                    TickerTone.SUCCESS -> palette.accent
                    TickerTone.WARNING -> palette.warning
                    TickerTone.ERROR -> palette.danger
                }
                val prefix = when (msg.tone) {
                    TickerTone.INFO -> "i"
                    TickerTone.SUCCESS -> "ok"
                    TickerTone.WARNING -> "!"
                    TickerTone.ERROR -> "err"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(corner)
                        .background(palette.surface.copy(alpha = 0.96f))
                        .border(1.dp, toneColor.copy(alpha = 0.65f), corner)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("ticker_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "[$prefix]",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = toneColor
                    )
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!msg.actionLabel.isNullOrBlank() && msg.onAction != null) {
                        Text(
                            text = msg.actionLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.accent,
                            modifier = Modifier
                                .clip(corner)
                                .clickable {
                                    msg.onAction.invoke()
                                    onDismissCurrent(msg.id)
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDismissCurrent(msg.id) },
                        modifier = Modifier.size(22.dp)
                    ) {
                        HopIcon(
                            imageVector = HopIcons.Close,
                            contentDescription = "Dismiss",
                            tint = palette.muted,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}
