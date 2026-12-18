package com.showden.hop.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.LocalHopPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HopSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalHopPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.onSurface,
        shape = RoundedCornerShape(topStart = palette.cornerRadius, topEnd = palette.cornerRadius),
        dragHandle = null
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding(),
            content = content
        )
    }
}

@Composable
fun HopDialog(
    onDismiss: () -> Unit,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalHopPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(palette.cornerRadius))
                .background(palette.surface)
                .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.onBackground
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                }
            }
            HopDivider()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
            if (buttons != null) {
                HopDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    content = buttons
                )
            }
        }
    }
}

@Composable
fun HopTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    prefix: String? = null,
    errorText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalHopPalette.current
    val resolvedTextStyle = textStyle.copy(color = palette.onSurface)
    val resolvedPlaceholderStyle = textStyle.copy(color = palette.muted)
    val borderColor = if (!errorText.isNullOrBlank()) palette.danger else palette.divider

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(palette.cornerRadius))
                .background(palette.background)
                .border(1.dp, borderColor, RoundedCornerShape(palette.cornerRadius))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
        ) {
            if (!prefix.isNullOrBlank()) {
                Text(
                    text = prefix,
                    style = textStyle,
                    color = palette.accent
                )
                Spacer(Modifier.width(8.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    textStyle = resolvedTextStyle,
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = resolvedPlaceholderStyle,
                                maxLines = if (singleLine) 1 else 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall,
                color = palette.danger
            )
        }
    }
}

/**
 * Strictly square/rectangular terminal toggle switch. Never pill-shaped.
 */
@Composable
fun HopSquareSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalHopPalette.current
    val corner = palette.cornerRadius.coerceAtMost(2.dp)
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = tween(palette.animDurationMs),
        label = "square_switch_thumb"
    )
    val trackBg by animateColorAsState(
        targetValue = if (checked) palette.accent.copy(alpha = 0.22f) else palette.background,
        animationSpec = tween(palette.animDurationMs),
        label = "square_switch_bg"
    )
    val borderCol = when {
        !enabled -> palette.divider.copy(alpha = 0.45f)
        checked -> palette.accent
        else -> palette.divider
    }
    val thumbCol = when {
        !enabled -> palette.muted.copy(alpha = 0.45f)
        checked -> palette.accent
        else -> palette.muted
    }

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 48.dp)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.CenterEnd
    ) {
        Box(
            modifier = Modifier
                .size(width = 36.dp, height = 20.dp)
                .clip(RoundedCornerShape(corner))
                .background(trackBg)
                .border(1.dp, borderCol, RoundedCornerShape(corner)),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(14.dp)
                    .clip(RoundedCornerShape(corner))
                    .background(thumbCol)
            )
        }
    }
}

@Composable
fun HopSquareCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalHopPalette.current
    val corner = palette.cornerRadius.coerceAtMost(2.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(20.dp)
            .clip(RoundedCornerShape(corner))
            .background(if (checked) palette.accent else palette.background)
            .border(1.dp, if (checked) palette.accent else palette.divider, RoundedCornerShape(corner))
            .clickable(role = Role.Checkbox) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            HopIcon(
                imageVector = HopIcons.Check,
                contentDescription = null,
                tint = palette.onAccent,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
fun HopChip(
    label: String,
    selected: Boolean = false,
    danger: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalHopPalette.current
    val bg = when {
        danger -> palette.danger.copy(alpha = 0.12f)
        selected -> palette.accent.copy(alpha = 0.16f)
        else -> palette.surface
    }
    val border = when {
        danger -> palette.danger
        selected -> palette.accent
        else -> palette.divider
    }
    val textCol = when {
        danger -> palette.danger
        selected -> palette.accent
        else -> palette.onSurface
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(palette.cornerRadius))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(palette.cornerRadius))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textCol,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HopButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true
) {
    val palette = LocalHopPalette.current
    val bg = when {
        !enabled -> palette.surface
        danger && primary -> palette.danger
        primary -> palette.accent
        else -> palette.background
    }
    val border = when {
        !enabled -> palette.divider.copy(alpha = 0.5f)
        danger -> palette.danger
        primary -> palette.accent
        else -> palette.divider
    }
    val fg = when {
        !enabled -> palette.muted.copy(alpha = 0.5f)
        primary -> palette.onAccent
        danger -> palette.danger
        else -> palette.onSurface
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(palette.cornerRadius))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(palette.cornerRadius))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HopTopBar(
    title: String,
    onBackOrClose: () -> Unit,
    isBack: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val palette = LocalHopPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackOrClose, modifier = Modifier.size(48.dp)) {
            HopIcon(
                imageVector = if (isBack) HopIcons.ArrowLeft else HopIcons.Close,
                contentDescription = if (isBack) "Back" else "Close",
                tint = palette.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
    HopDivider()
}
