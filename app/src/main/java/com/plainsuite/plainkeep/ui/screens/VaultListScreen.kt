package com.plainsuite.plainkeep.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.plainsuite.plainkeep.domain.EntryCategory
import com.plainsuite.plainkeep.domain.VaultEntry
import com.plainsuite.plainkeep.security.ClipboardToastState
import com.plainsuite.plainkeep.ui.components.ClipboardCountdownToast
import com.plainsuite.plainkeep.ui.components.PlainFilterPill
import com.plainsuite.plainkeep.ui.components.PlainFlatCard
import com.plainsuite.plainkeep.ui.components.PlainIconBoxButton
import com.plainsuite.plainkeep.ui.components.PlainIcons
import com.plainsuite.plainkeep.ui.components.PlainResponsiveContainer
import com.plainsuite.plainkeep.ui.components.PlainTextField
import com.plainsuite.plainkeep.ui.theme.PlainShapes
import com.plainsuite.plainkeep.ui.theme.PlainSpacing
import com.plainsuite.plainkeep.ui.theme.PlainTheme

private enum class VaultFilter(val label: String, val category: EntryCategory?) {
    ALL("All", null),
    LOGINS("Logins", EntryCategory.LOGINS),
    KEYS("Keys", EntryCategory.KEYS),
    NOTES("Notes", EntryCategory.NOTES)
}

@Composable
fun VaultListScreen(
    entries: List<VaultEntry>,
    clipboardToast: ClipboardToastState?,
    onLockNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEntry: (String) -> Unit,
    onAddEntry: () -> Unit,
    onCopyEntrySecret: (VaultEntry) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(VaultFilter.ALL) }

    val filteredEntries = remember(entries, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        entries.filter { entry ->
            val matchesCategory = selectedFilter.category == null || entry.category == selectedFilter.category
            val matchesQuery = q.isEmpty() ||
                entry.title.lowercase().contains(q) ||
                entry.username.lowercase().contains(q) ||
                entry.url.lowercase().contains(q) ||
                entry.notes.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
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
                        text = "Plain Keep",
                        style = typography.headlineLg,
                        color = colors.onBackground
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlainIconBoxButton(
                            icon = PlainIcons.Lock,
                            contentDescription = "Lock vault",
                            onClick = onLockNow,
                            size = 40.dp,
                            iconSize = 20.dp,
                            bordered = false,
                            tint = colors.mutedText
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
                }

                // Search bar + category pills
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PlainSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.lg)
                ) {
                    PlainTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search vault...",
                        textStyle = typography.bodyMd,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        leadingIcon = {
                            Icon(
                                imageVector = PlainIcons.Search,
                                contentDescription = null,
                                tint = colors.mutedText,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        trailingContent = if (searchQuery.isNotEmpty()) {
                            {
                                Icon(
                                    imageVector = PlainIcons.Close,
                                    contentDescription = "Clear search",
                                    tint = colors.mutedText,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable(role = Role.Button) { searchQuery = "" }
                                )
                            }
                        } else {
                            null
                        }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                    ) {
                        VaultFilter.entries.forEach { filter ->
                            PlainFilterPill(
                                label = filter.label,
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(PlainSpacing.lg))

                if (filteredEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = PlainSpacing.lg),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        PlainFlatCard {
                            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                Text(
                                    text = if (entries.isEmpty()) "Vault is empty" else "No matching entries",
                                    style = typography.titleMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = if (entries.isEmpty()) {
                                        "Tap + to add your first login, secret key, or secure note."
                                    } else {
                                        "Try adjusting your search or category filter."
                                    },
                                    style = typography.bodySm,
                                    color = colors.mutedText
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = PlainSpacing.lg,
                            end = PlainSpacing.lg,
                            bottom = if (clipboardToast != null) 144.dp else 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                    ) {
                        items(filteredEntries, key = { it.id }) { entry ->
                            VaultEntryCard(
                                entry = entry,
                                onClick = { onOpenEntry(entry.id) },
                                onCopyClick = { onCopyEntrySecret(entry) }
                            )
                        }
                    }
                }
            }

            // Bottom transient toast + Matcha FAB
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(PlainSpacing.md),
                horizontalAlignment = Alignment.End
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(PlainShapes.lg)
                        .background(colors.primary)
                        .clickable(role = Role.Button, onClick = onAddEntry),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = PlainIcons.Plus,
                        contentDescription = "Add vault entry",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                AnimatedVisibility(
                    visible = clipboardToast != null,
                    enter = fadeIn(),
                    exit = fadeOut()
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
private fun VaultEntryCard(
    entry: VaultEntry,
    onClick: () -> Unit,
    onCopyClick: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    PlainFlatCard(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = PlainSpacing.md),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.title,
                    style = typography.titleMd,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.subtitle(),
                    style = if (entry.category == EntryCategory.KEYS) {
                        typography.monoSm
                    } else {
                        typography.bodySm
                    },
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (entry.primaryCopySecret().isNotEmpty()) {
                PlainIconBoxButton(
                    icon = PlainIcons.Copy,
                    contentDescription = "Copy ${entry.title}",
                    onClick = onCopyClick,
                    size = 36.dp,
                    iconSize = 16.dp
                )
            }
        }
    }
}
