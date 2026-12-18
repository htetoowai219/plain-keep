package com.plainsuite.plainkeep.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.plainsuite.plainkeep.ui.theme.PlainMotion
import com.plainsuite.plainkeep.ui.theme.PlainShapes
import com.plainsuite.plainkeep.ui.theme.PlainSpacing
import com.plainsuite.plainkeep.ui.theme.PlainTheme

/**
 * Centers content within a responsive max-width column on tablets while spanning full width on phones.
 */
@Composable
fun PlainResponsiveContainer(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = PlainSpacing.maxContentWidth),
            content = content
        )
    }
}

@Composable
fun PlainFlatCard(
    modifier: Modifier = Modifier,
    borderColor: Color = PlainTheme.colors.border,
    backgroundColor: Color = PlainTheme.colors.surface,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(PlainSpacing.lg),
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = modifier
        .fillMaxWidth()
        .clip(PlainShapes.lg)
        .background(backgroundColor)
        .border(1.dp, borderColor, PlainShapes.lg)
        .then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        )
        .padding(contentPadding)

    Column(
        modifier = cardModifier,
        content = content
    )
}

@Composable
fun PlainIconBoxButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 16.dp,
    bordered: Boolean = true,
    tint: Color = PlainTheme.colors.onSurface
) {
    val colors = PlainTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(PlainShapes.md)
            .then(
                if (bordered) {
                    Modifier.border(1.dp, colors.border, PlainShapes.md)
                } else {
                    Modifier
                }
            )
            .clickable(
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun PlainPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val bgColor = if (enabled) colors.primary else colors.primary.copy(alpha = 0.4f)
    val fgColor = if (enabled) colors.onPrimary else colors.onPrimary.copy(alpha = 0.6f)

    Row(
        modifier = modifier
            .clip(PlainShapes.md)
            .background(bgColor)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(PlainSpacing.sm))
        }
        Text(
            text = text,
            style = typography.labelMd,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PlainSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    borderColor: Color = PlainTheme.colors.border,
    textColor: Color = PlainTheme.colors.onSurface
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Row(
        modifier = modifier
            .clip(PlainShapes.md)
            .background(colors.surface)
            .border(1.dp, borderColor, PlainShapes.md)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(PlainSpacing.sm))
        }
        Text(
            text = text,
            style = typography.labelMd,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PlainFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.border,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "pillBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.onSurface else colors.mutedText,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "pillText"
    )

    Box(
        modifier = modifier
            .clip(PlainShapes.full)
            .background(colors.surface)
            .border(1.dp, borderColor, PlainShapes.full)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = PlainSpacing.md, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = typography.labelMd,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun PlainSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = PlainTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.surface,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "switchTrack"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.onPrimary else colors.mutedText,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "switchThumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 4.dp,
        animationSpec = tween(PlainMotion.STATE_CHANGE_MS),
        label = "switchOffset"
    )

    Box(
        modifier = modifier
            .size(width = 44.dp, height = 24.dp)
            .clip(PlainShapes.full)
            .background(if (enabled) trackColor else trackColor.copy(alpha = 0.5f))
            .then(
                if (!checked) Modifier.border(1.dp, colors.border, PlainShapes.full) else Modifier
            )
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(16.dp)
                .clip(PlainShapes.full)
                .background(thumbColor)
        )
    }
}

@Composable
fun PlainTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = PlainTheme.typography.bodyMd,
    singleLine: Boolean = true,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val colors = PlainTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(PlainShapes.md)
            .background(colors.surface)
            .border(1.dp, colors.border, PlainShapes.md)
            .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.md),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
        }
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = textStyle,
                    color = colors.mutedText,
                    maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = textStyle.copy(color = colors.onSurface),
                singleLine = singleLine,
                minLines = minLines,
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (trailingContent != null) {
            trailingContent()
        }
    }
}

@Composable
fun ClipboardCountdownToast(
    remainingSeconds: Int,
    totalSeconds: Int,
    label: String = "Copied",
    modifier: Modifier = Modifier
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val progress = if (totalSeconds > 0) {
        (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PlainShapes.md,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (totalSeconds > 0) "$label · Clearing in ${remainingSeconds}s" else label,
                    style = typography.monoSm,
                    color = colors.onSurface
                )
                if (totalSeconds > 0) {
                    Text(
                        text = "${remainingSeconds}s",
                        style = typography.monoSm,
                        color = colors.primary
                    )
                }
            }
            if (totalSeconds > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(colors.border)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(2.dp)
                            .background(colors.primary)
                    )
                }
            }
        }
    }
}
