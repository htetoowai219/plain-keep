package com.plainsuite.plainkeep.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.plainsuite.plainkeep.security.ClipboardToastState
import com.plainsuite.plainkeep.security.GeneratorMode
import com.plainsuite.plainkeep.security.PassphraseOptions
import com.plainsuite.plainkeep.security.PassphraseSeparator
import com.plainsuite.plainkeep.security.PasswordGenerator
import com.plainsuite.plainkeep.security.PasswordOptions
import com.plainsuite.plainkeep.security.StrengthLevel
import com.plainsuite.plainkeep.ui.components.ClipboardCountdownToast
import com.plainsuite.plainkeep.ui.components.PlainFilterPill
import com.plainsuite.plainkeep.ui.components.PlainFlatCard
import com.plainsuite.plainkeep.ui.components.PlainIconBoxButton
import com.plainsuite.plainkeep.ui.components.PlainIcons
import com.plainsuite.plainkeep.ui.components.PlainPrimaryButton
import com.plainsuite.plainkeep.ui.components.PlainResponsiveContainer
import com.plainsuite.plainkeep.ui.components.PlainSecondaryButton
import com.plainsuite.plainkeep.ui.components.PlainSwitch
import com.plainsuite.plainkeep.ui.theme.PlainShapes
import com.plainsuite.plainkeep.ui.theme.PlainSpacing
import com.plainsuite.plainkeep.ui.theme.PlainTheme
import kotlin.math.roundToInt

@Composable
fun GeneratorScreen(
    clipboardToast: ClipboardToastState?,
    onOpenSettings: () -> Unit,
    onCopyGenerated: (String) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    var mode by remember { mutableStateOf(GeneratorMode.PASSWORD) }
    var passwordOptions by remember { mutableStateOf(PasswordOptions()) }
    var passphraseOptions by remember { mutableStateOf(PassphraseOptions()) }
    var generatedValue by remember {
        mutableStateOf(PasswordGenerator.generatePassword(passwordOptions))
    }

    fun regenerate(
        targetMode: GeneratorMode = mode,
        pwOpts: PasswordOptions = passwordOptions,
        ppOpts: PassphraseOptions = passphraseOptions
    ) {
        generatedValue = when (targetMode) {
            GeneratorMode.PASSWORD -> PasswordGenerator.generatePassword(pwOpts)
            GeneratorMode.PASSPHRASE -> PasswordGenerator.generatePassphrase(ppOpts)
        }
    }

    val strength = remember(mode, generatedValue, passphraseOptions) {
        when (mode) {
            GeneratorMode.PASSWORD -> PasswordGenerator.assessPassword(generatedValue)
            GeneratorMode.PASSPHRASE -> PasswordGenerator.assessPassphrase(passphraseOptions)
        }
    }
    val strengthColor = when (strength.level) {
        StrengthLevel.WEAK, StrengthLevel.FAIR -> colors.warning
        StrengthLevel.STRONG -> colors.primary
    }

    PlainResponsiveContainer {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = PlainSpacing.lg,
                            end = PlainSpacing.lg,
                            top = PlainSpacing.lg,
                            bottom = PlainSpacing.md
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Generator",
                        style = typography.headlineLg,
                        color = colors.onBackground
                    )
                    PlainIconBoxButton(
                        icon = PlainIcons.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                        size = 40.dp,
                        iconSize = 20.dp,
                        bordered = false,
                        tint = colors.mutedText
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = PlainSpacing.lg,
                            end = PlainSpacing.lg,
                            bottom = if (clipboardToast != null) 96.dp else PlainSpacing.xxl
                        ),
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.lg)
                ) {
                    // Display Card
                    PlainFlatCard {
                        Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)) {
                            Text(
                                text = generatedValue,
                                style = typography.monoTitle,
                                color = colors.onSurface
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .clip(PlainShapes.full)
                                        .background(colors.border)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(strength.level.progress)
                                            .height(2.dp)
                                            .background(strengthColor)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strength.level.label,
                                        style = typography.labelMd,
                                        color = strengthColor
                                    )
                                    Text(
                                        text = "${strength.entropyBits} bits",
                                        style = typography.monoSm,
                                        color = colors.mutedText
                                    )
                                }
                            }
                        }
                    }

                    // Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.md)
                    ) {
                        PlainPrimaryButton(
                            text = "Copy",
                            icon = PlainIcons.Copy,
                            onClick = { onCopyGenerated(generatedValue) },
                            modifier = Modifier.weight(1f)
                        )
                        PlainSecondaryButton(
                            text = "Regenerate",
                            icon = PlainIcons.Refresh,
                            onClick = { regenerate() },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Mode Toggle
                    Row(horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                        GeneratorMode.entries.forEach { target ->
                            PlainFilterPill(
                                label = target.label,
                                selected = mode == target,
                                onClick = {
                                    mode = target
                                    regenerate(targetMode = target)
                                }
                            )
                        }
                    }

                    // Options Card
                    PlainFlatCard {
                        if (mode == GeneratorMode.PASSWORD) {
                            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)) {
                                Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Length",
                                            style = typography.bodyMd,
                                            color = colors.onSurface
                                        )
                                        Text(
                                            text = passwordOptions.length.toString(),
                                            style = typography.monoMd,
                                            color = colors.primary
                                        )
                                    }
                                    Slider(
                                        value = passwordOptions.length.toFloat(),
                                        onValueChange = { raw ->
                                            val updated = passwordOptions.copy(
                                                length = raw.roundToInt().coerceIn(8, 64)
                                            )
                                            if (updated != passwordOptions) {
                                                passwordOptions = updated
                                                regenerate(pwOpts = updated)
                                            }
                                        },
                                        valueRange = 8f..64f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = colors.primary,
                                            activeTrackColor = colors.primary,
                                            inactiveTrackColor = colors.border
                                        )
                                    )
                                }

                                HorizontalDivider(thickness = 1.dp, color = colors.border)

                                val activeCount = listOf(
                                    passwordOptions.includeUppercase,
                                    passwordOptions.includeLowercase,
                                    passwordOptions.includeNumbers,
                                    passwordOptions.includeSymbols
                                ).count { it }

                                GeneratorToggleRow(
                                    label = "Uppercase (A-Z)",
                                    checked = passwordOptions.includeUppercase,
                                    onCheckedChange = { checked ->
                                        if (checked || activeCount > 1) {
                                            val updated = passwordOptions.copy(includeUppercase = checked)
                                            passwordOptions = updated
                                            regenerate(pwOpts = updated)
                                        }
                                    }
                                )
                                GeneratorToggleRow(
                                    label = "Lowercase (a-z)",
                                    checked = passwordOptions.includeLowercase,
                                    onCheckedChange = { checked ->
                                        if (checked || activeCount > 1) {
                                            val updated = passwordOptions.copy(includeLowercase = checked)
                                            passwordOptions = updated
                                            regenerate(pwOpts = updated)
                                        }
                                    }
                                )
                                GeneratorToggleRow(
                                    label = "Numbers (0-9)",
                                    checked = passwordOptions.includeNumbers,
                                    onCheckedChange = { checked ->
                                        if (checked || activeCount > 1) {
                                            val updated = passwordOptions.copy(includeNumbers = checked)
                                            passwordOptions = updated
                                            regenerate(pwOpts = updated)
                                        }
                                    }
                                )
                                GeneratorToggleRow(
                                    label = "Symbols (!@#$)",
                                    checked = passwordOptions.includeSymbols,
                                    onCheckedChange = { checked ->
                                        if (checked || activeCount > 1) {
                                            val updated = passwordOptions.copy(includeSymbols = checked)
                                            passwordOptions = updated
                                            regenerate(pwOpts = updated)
                                        }
                                    }
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)) {
                                Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Words",
                                            style = typography.bodyMd,
                                            color = colors.onSurface
                                        )
                                        Text(
                                            text = passphraseOptions.wordCount.toString(),
                                            style = typography.monoMd,
                                            color = colors.primary
                                        )
                                    }
                                    Slider(
                                        value = passphraseOptions.wordCount.toFloat(),
                                        onValueChange = { raw ->
                                            val updated = passphraseOptions.copy(
                                                wordCount = raw.roundToInt().coerceIn(3, 8)
                                            )
                                            if (updated != passphraseOptions) {
                                                passphraseOptions = updated
                                                regenerate(ppOpts = updated)
                                            }
                                        },
                                        valueRange = 3f..8f,
                                        steps = 4,
                                        colors = SliderDefaults.colors(
                                            thumbColor = colors.primary,
                                            activeTrackColor = colors.primary,
                                            inactiveTrackColor = colors.border
                                        )
                                    )
                                }

                                HorizontalDivider(thickness = 1.dp, color = colors.border)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Separator",
                                        style = typography.bodyMd,
                                        color = colors.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                        PassphraseSeparator.entries.forEach { sep ->
                                            PlainFilterPill(
                                                label = sep.label,
                                                selected = passphraseOptions.separator == sep,
                                                onClick = {
                                                    val updated = passphraseOptions.copy(separator = sep)
                                                    passphraseOptions = updated
                                                    regenerate(ppOpts = updated)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = clipboardToast != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(PlainSpacing.lg)
            ) {
                clipboardToast?.let { toast ->
                    ClipboardCountdownToast(
                        remainingSeconds = toast.remainingSeconds,
                        totalSeconds = toast.totalSeconds,
                        label = toast.label
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneratorToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = PlainSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = typography.bodyMd,
            color = colors.onSurface
        )
        PlainSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
