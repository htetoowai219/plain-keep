package com.plainsuite.plainkeep.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.plainsuite.plainkeep.domain.EntryCategory
import com.plainsuite.plainkeep.domain.VaultEntry
import com.plainsuite.plainkeep.security.ClipboardToastState
import com.plainsuite.plainkeep.ui.components.ClipboardCountdownToast
import com.plainsuite.plainkeep.ui.components.PlainFlatCard
import com.plainsuite.plainkeep.ui.components.PlainIconBoxButton
import com.plainsuite.plainkeep.ui.components.PlainIcons
import com.plainsuite.plainkeep.ui.components.PlainResponsiveContainer
import com.plainsuite.plainkeep.ui.theme.PlainShapes
import com.plainsuite.plainkeep.ui.theme.PlainSpacing
import com.plainsuite.plainkeep.ui.theme.PlainTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EntryDetailScreen(
    entry: VaultEntry?,
    clipboardToast: ClipboardToastState?,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onCopyField: (text: String, label: String) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val context = LocalContext.current

    var revealSecret by remember(entry?.id) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        PlainResponsiveContainer {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = PlainSpacing.sm,
                                end = PlainSpacing.lg,
                                top = PlainSpacing.lg,
                                bottom = PlainSpacing.md
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                        ) {
                            PlainIconBoxButton(
                                icon = PlainIcons.Back,
                                contentDescription = "Back to Vault",
                                onClick = onBack,
                                size = 40.dp,
                                iconSize = 20.dp,
                                bordered = false,
                                tint = colors.mutedText
                            )
                            Text(
                                text = entry?.title ?: "Entry",
                                style = typography.headlineLg,
                                color = colors.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (entry != null) {
                            Box(
                                modifier = Modifier
                                    .clip(PlainShapes.md)
                                    .background(colors.surface)
                                    .border(1.dp, colors.border, PlainShapes.md)
                                    .clickable(role = Role.Button) { onEdit(entry.id) }
                                    .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.sm),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Edit",
                                    style = typography.labelMd,
                                    color = colors.onSurface
                                )
                            }
                        }
                    }

                    if (entry == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(PlainSpacing.lg)
                        ) {
                            PlainFlatCard {
                                Text(
                                    text = "Entry not found.",
                                    style = typography.bodyMd,
                                    color = colors.mutedText
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = PlainSpacing.lg,
                                    end = PlainSpacing.lg,
                                    bottom = if (clipboardToast != null) 96.dp else PlainSpacing.xxl
                                ),
                            verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)
                        ) {
                            // Title + Category
                            PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                                    ) {
                                        Text(
                                            text = "Title",
                                            style = typography.labelMd,
                                            color = colors.mutedText
                                        )
                                        Text(
                                            text = entry.title,
                                            style = typography.titleMd,
                                            color = colors.onSurface
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(PlainShapes.full)
                                            .background(colors.background)
                                            .border(1.dp, colors.border, PlainShapes.full)
                                            .padding(horizontal = PlainSpacing.md, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = entry.category.label,
                                            style = typography.labelMd,
                                            color = colors.mutedText
                                        )
                                    }
                                }
                            }

                            // Username / Key Name
                            if (entry.username.isNotBlank()) {
                                val fieldLabel = when (entry.category) {
                                    EntryCategory.LOGINS -> "Username"
                                    EntryCategory.KEYS -> "Key Name"
                                    EntryCategory.NOTES -> "Label"
                                }
                                DetailActionCard(
                                    label = fieldLabel,
                                    value = entry.username,
                                    onCopy = { onCopyField(entry.username, "Copied $fieldLabel") }
                                )
                            }

                            // Password / Secret Value
                            if (entry.secret.isNotBlank()) {
                                val secretLabel = when (entry.category) {
                                    EntryCategory.LOGINS -> "Password"
                                    EntryCategory.KEYS -> "Secret Value"
                                    EntryCategory.NOTES -> "Secret"
                                }
                                PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = PlainSpacing.md),
                                            verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                                        ) {
                                            Text(
                                                text = secretLabel,
                                                style = typography.labelMd,
                                                color = colors.mutedText
                                            )
                                            Text(
                                                text = if (revealSecret) entry.secret else "••••••••••••••••",
                                                style = typography.monoMd,
                                                color = colors.onSurface
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                                            PlainIconBoxButton(
                                                icon = if (revealSecret) PlainIcons.EyeOff else PlainIcons.Eye,
                                                contentDescription = if (revealSecret) "Hide $secretLabel" else "Reveal $secretLabel",
                                                onClick = { revealSecret = !revealSecret }
                                            )
                                            PlainIconBoxButton(
                                                icon = PlainIcons.Copy,
                                                contentDescription = "Copy $secretLabel",
                                                onClick = { onCopyField(entry.secret, "Copied") }
                                            )
                                        }
                                    }
                                }
                            }

                            // URL
                            if (entry.category == EntryCategory.LOGINS && entry.url.isNotBlank()) {
                                PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = PlainSpacing.md),
                                            verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                                        ) {
                                            Text(
                                                text = "URL",
                                                style = typography.labelMd,
                                                color = colors.mutedText
                                            )
                                            Text(
                                                text = entry.url,
                                                style = typography.monoMd,
                                                color = colors.onSurface
                                            )
                                        }
                                        PlainIconBoxButton(
                                            icon = PlainIcons.ExternalLink,
                                            contentDescription = "Open URL",
                                            onClick = {
                                                val raw = entry.url.trim()
                                                val normalized = if (raw.startsWith("http://", true) ||
                                                    raw.startsWith("https://", true)
                                                ) {
                                                    raw
                                                } else {
                                                    "https://$raw"
                                                }
                                                runCatching {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
                                                    context.startActivity(intent)
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // Recovery Codes
                            if (entry.category == EntryCategory.LOGINS && entry.recoveryCodes.isNotBlank()) {
                                val codes = remember(entry.recoveryCodes) {
                                    entry.recoveryCodes
                                        .split(Regex("[\\r\\n,]+"))
                                        .flatMap { it.trim().split(Regex("\\s+")) }
                                        .filter { it.isNotBlank() }
                                }
                                PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Recovery Codes",
                                                style = typography.labelMd,
                                                color = colors.mutedText
                                            )
                                            PlainIconBoxButton(
                                                icon = PlainIcons.Copy,
                                                contentDescription = "Copy recovery codes",
                                                onClick = {
                                                    onCopyField(entry.recoveryCodes, "Copied recovery codes")
                                                }
                                            )
                                        }

                                        codes.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                                            ) {
                                                Text(
                                                    text = pair[0],
                                                    style = typography.monoSm,
                                                    color = colors.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (pair.size > 1) {
                                                    Text(
                                                        text = pair[1],
                                                        style = typography.monoSm,
                                                        color = colors.onSurface,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Notes / Secure Note
                            if (entry.notes.isNotBlank()) {
                                val notesLabel = if (entry.category == EntryCategory.NOTES) {
                                    "Secure Note"
                                } else {
                                    "Notes"
                                }
                                PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = notesLabel,
                                                style = typography.labelMd,
                                                color = colors.mutedText
                                            )
                                            PlainIconBoxButton(
                                                icon = PlainIcons.Copy,
                                                contentDescription = "Copy $notesLabel",
                                                onClick = { onCopyField(entry.notes, "Copied") }
                                            )
                                        }
                                        Text(
                                            text = entry.notes,
                                            style = typography.monoMd,
                                            color = colors.onSurface
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(PlainSpacing.xs))

                            Text(
                                text = "Updated ${formatUpdatedDate(entry.updatedAt)} · Local encrypted storage",
                                style = typography.monoSm,
                                color = colors.mutedText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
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
}

@Composable
private fun DetailActionCard(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = PlainSpacing.md),
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
            ) {
                Text(
                    text = label,
                    style = typography.labelMd,
                    color = colors.mutedText
                )
                Text(
                    text = value,
                    style = typography.monoMd,
                    color = colors.onSurface
                )
            }
            PlainIconBoxButton(
                icon = PlainIcons.Copy,
                contentDescription = "Copy $label",
                onClick = onCopy
            )
        }
    }
}

private fun formatUpdatedDate(epochMs: Long): String {
    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    return Instant.ofEpochMilli(epochMs)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(formatter)
}
