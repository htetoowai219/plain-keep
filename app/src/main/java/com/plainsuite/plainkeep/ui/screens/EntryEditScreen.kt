package com.plainsuite.plainkeep.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.plainsuite.plainkeep.domain.EntryCategory
import com.plainsuite.plainkeep.domain.VaultEntry
import com.plainsuite.plainkeep.security.PasswordGenerator
import com.plainsuite.plainkeep.security.PasswordOptions
import com.plainsuite.plainkeep.ui.components.PlainFilterPill
import com.plainsuite.plainkeep.ui.components.PlainFlatCard
import com.plainsuite.plainkeep.ui.components.PlainIconBoxButton
import com.plainsuite.plainkeep.ui.components.PlainIcons
import com.plainsuite.plainkeep.ui.components.PlainPrimaryButton
import com.plainsuite.plainkeep.ui.components.PlainResponsiveContainer
import com.plainsuite.plainkeep.ui.components.PlainSecondaryButton
import com.plainsuite.plainkeep.ui.components.PlainTextField
import com.plainsuite.plainkeep.ui.theme.PlainShapes
import com.plainsuite.plainkeep.ui.theme.PlainSpacing
import com.plainsuite.plainkeep.ui.theme.PlainTheme
import java.util.UUID

@Composable
fun EntryEditScreen(
    existingEntry: VaultEntry?,
    onBack: () -> Unit,
    onSave: (VaultEntry) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val isEditMode = existingEntry != null

    var category by remember(existingEntry?.id) {
        mutableStateOf(existingEntry?.category ?: EntryCategory.LOGINS)
    }
    var title by remember(existingEntry?.id) { mutableStateOf(existingEntry?.title.orEmpty()) }
    var username by remember(existingEntry?.id) { mutableStateOf(existingEntry?.username.orEmpty()) }
    var secret by remember(existingEntry?.id) { mutableStateOf(existingEntry?.secret.orEmpty()) }
    var url by remember(existingEntry?.id) { mutableStateOf(existingEntry?.url.orEmpty()) }
    var recoveryCodes by remember(existingEntry?.id) {
        mutableStateOf(existingEntry?.recoveryCodes.orEmpty())
    }
    var notes by remember(existingEntry?.id) { mutableStateOf(existingEntry?.notes.orEmpty()) }
    var revealSecret by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun attemptSave() {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) {
            validationError = "Title is required"
            return
        }
        val now = System.currentTimeMillis()
        val entry = VaultEntry(
            id = existingEntry?.id ?: UUID.randomUUID().toString(),
            category = category,
            title = trimmedTitle,
            username = if (category == EntryCategory.NOTES) "" else username.trim(),
            secret = if (category == EntryCategory.NOTES) "" else secret,
            url = if (category == EntryCategory.LOGINS) url.trim() else "",
            recoveryCodes = if (category == EntryCategory.LOGINS) recoveryCodes.trim() else "",
            notes = notes.trim(),
            createdAt = existingEntry?.createdAt ?: now,
            updatedAt = now
        )
        onSave(entry)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        PlainResponsiveContainer {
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                    ) {
                        PlainIconBoxButton(
                            icon = PlainIcons.Back,
                            contentDescription = "Cancel",
                            onClick = onBack,
                            size = 40.dp,
                            iconSize = 20.dp,
                            bordered = false,
                            tint = colors.mutedText
                        )
                        Text(
                            text = if (isEditMode) "Edit Entry" else "New Entry",
                            style = typography.headlineLg,
                            color = colors.onBackground
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(PlainShapes.md)
                            .background(colors.primary)
                            .clickable(role = Role.Button) { attemptSave() }
                            .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.sm),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Save",
                            style = typography.labelMd,
                            color = colors.onPrimary
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = PlainSpacing.lg,
                            end = PlainSpacing.lg,
                            bottom = PlainSpacing.xxl
                        ),
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)
                ) {
                    // Category Selector
                    Row(horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                        EntryCategory.entries.forEach { cat ->
                            PlainFilterPill(
                                label = cat.label,
                                selected = category == cat,
                                onClick = { category = cat }
                            )
                        }
                    }

                    // Title
                    PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
                        Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                            Text(
                                text = "Title",
                                style = typography.labelMd,
                                color = colors.mutedText
                            )
                            PlainTextField(
                                value = title,
                                onValueChange = {
                                    title = it
                                    validationError = null
                                },
                                placeholder = when (category) {
                                    EntryCategory.LOGINS -> "e.g. GitHub"
                                    EntryCategory.KEYS -> "e.g. AWS Access Key"
                                    EntryCategory.NOTES -> "e.g. Hardware Recovery"
                                },
                                textStyle = typography.titleMd,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                            )
                        }
                    }

                    if (category != EntryCategory.NOTES) {
                        // Username / Key Name
                        val userLabel = if (category == EntryCategory.LOGINS) "Username" else "Key Name"
                        PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
                            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                Text(
                                    text = userLabel,
                                    style = typography.labelMd,
                                    color = colors.mutedText
                                )
                                PlainTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    placeholder = if (category == EntryCategory.LOGINS) {
                                        "email@example.com"
                                    } else {
                                        "iam-deploy-token"
                                    },
                                    textStyle = typography.monoMd,
                                    keyboardOptions = KeyboardOptions(
                                        imeAction = ImeAction.Next,
                                        autoCorrectEnabled = false
                                    )
                                )
                            }
                        }

                        // Password / Secret Value with inline Generate
                        val secretLabel = if (category == EntryCategory.LOGINS) "Password" else "Secret Value"
                        PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
                            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                Text(
                                    text = secretLabel,
                                    style = typography.labelMd,
                                    color = colors.mutedText
                                )
                                PlainTextField(
                                    value = secret,
                                    onValueChange = { secret = it },
                                    placeholder = "Enter or generate secret",
                                    textStyle = typography.monoMd,
                                    visualTransformation = if (revealSecret) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next,
                                        autoCorrectEnabled = false
                                    ),
                                    trailingContent = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(PlainShapes.sm)
                                                    .background(colors.background)
                                                    .border(1.dp, colors.primary, PlainShapes.sm)
                                                    .clickable(role = Role.Button) {
                                                        secret = PasswordGenerator.generatePassword(
                                                            PasswordOptions(length = 18)
                                                        )
                                                        revealSecret = true
                                                    }
                                                    .padding(horizontal = PlainSpacing.sm, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "Generate",
                                                    style = typography.labelMd,
                                                    color = colors.primary
                                                )
                                            }
                                            Icon(
                                                imageVector = if (revealSecret) PlainIcons.EyeOff else PlainIcons.Eye,
                                                contentDescription = "Reveal $secretLabel",
                                                tint = colors.mutedText,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable(role = Role.Button) {
                                                        revealSecret = !revealSecret
                                                    }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (category == EntryCategory.LOGINS) {
                        // URL
                        PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
                            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                Text(
                                    text = "URL",
                                    style = typography.labelMd,
                                    color = colors.mutedText
                                )
                                PlainTextField(
                                    value = url,
                                    onValueChange = { url = it },
                                    placeholder = "github.com",
                                    textStyle = typography.monoMd,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Uri,
                                        imeAction = ImeAction.Next,
                                        autoCorrectEnabled = false
                                    )
                                )
                            }
                        }

                        // Recovery Codes
                        PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
                            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                Text(
                                    text = "Recovery Codes",
                                    style = typography.labelMd,
                                    color = colors.mutedText
                                )
                                PlainTextField(
                                    value = recoveryCodes,
                                    onValueChange = { recoveryCodes = it },
                                    placeholder = "4k9m-82pq  7r2x-19nz",
                                    textStyle = typography.monoSm,
                                    singleLine = false,
                                    minLines = 3
                                )
                            }
                        }
                    }

                    // Notes / Secure Note
                    PlainFlatCard(contentPadding = PaddingValues(PlainSpacing.md)) {
                        Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                            Text(
                                text = if (category == EntryCategory.NOTES) "Secure Note" else "Notes",
                                style = typography.labelMd,
                                color = colors.mutedText
                            )
                            PlainTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                placeholder = if (category == EntryCategory.NOTES) {
                                    "Enter confidential note..."
                                } else {
                                    "Optional notes..."
                                },
                                textStyle = typography.monoMd,
                                singleLine = false,
                                minLines = if (category == EntryCategory.NOTES) 6 else 3
                            )
                        }
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            style = typography.bodySm,
                            color = colors.warning
                        )
                    }

                    Spacer(modifier = Modifier.height(PlainSpacing.xs))

                    PlainPrimaryButton(
                        text = if (isEditMode) "Save Changes" else "Save Entry",
                        onClick = { attemptSave() },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (existingEntry != null) {
                        PlainSecondaryButton(
                            text = "Delete Entry",
                            icon = PlainIcons.Trash,
                            borderColor = colors.warning,
                            textColor = colors.warning,
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog && existingEntry != null) {
        Dialog(onDismissRequest = { showDeleteDialog = false }) {
            PlainFlatCard(
                borderColor = colors.warning,
                backgroundColor = colors.surface
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)) {
                    Text(
                        text = "Delete Entry",
                        style = typography.headlineMd,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Remove \"${existingEntry.title}\" permanently from local encrypted storage.",
                        style = typography.bodySm,
                        color = colors.mutedText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                    ) {
                        PlainSecondaryButton(
                            text = "Cancel",
                            onClick = { showDeleteDialog = false },
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(PlainShapes.md)
                                .background(colors.warning)
                                .clickable(role = Role.Button) {
                                    showDeleteDialog = false
                                    onDelete(existingEntry.id)
                                }
                                .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Delete",
                                style = typography.labelMd,
                                color = colors.onWarning
                            )
                        }
                    }
                }
            }
        }
    }
}
