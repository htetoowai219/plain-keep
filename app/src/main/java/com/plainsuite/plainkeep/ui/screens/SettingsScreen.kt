package com.plainsuite.plainkeep.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.FragmentActivity
import com.plainsuite.plainkeep.R
import com.plainsuite.plainkeep.data.PreferencesRepository
import com.plainsuite.plainkeep.data.VaultRepository
import com.plainsuite.plainkeep.domain.AutoLockTimer
import com.plainsuite.plainkeep.domain.ClipboardTimeout
import com.plainsuite.plainkeep.domain.ThemeMode
import com.plainsuite.plainkeep.security.BackupException
import com.plainsuite.plainkeep.security.BiometricKeystoreManager
import com.plainsuite.plainkeep.ui.components.BiometricPromptHelper
import com.plainsuite.plainkeep.ui.components.PlainFilterPill
import com.plainsuite.plainkeep.ui.components.PlainFlatCard
import com.plainsuite.plainkeep.ui.components.PlainIconBoxButton
import com.plainsuite.plainkeep.ui.components.PlainIcons
import com.plainsuite.plainkeep.ui.components.PlainPrimaryButton
import com.plainsuite.plainkeep.ui.components.PlainResponsiveContainer
import com.plainsuite.plainkeep.ui.components.PlainSecondaryButton
import com.plainsuite.plainkeep.ui.components.PlainSwitch
import com.plainsuite.plainkeep.ui.components.PlainTextField
import com.plainsuite.plainkeep.ui.theme.PlainShapes
import com.plainsuite.plainkeep.ui.theme.PlainSpacing
import com.plainsuite.plainkeep.ui.theme.PlainTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    biometricEnabled: Boolean,
    autoLockTimer: AutoLockTimer,
    clipboardTimeout: ClipboardTimeout,
    blockScreenshots: Boolean,
    vaultRepository: VaultRepository,
    preferencesRepository: PreferencesRepository,
    onBack: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    val biometricAvailable = remember(context) {
        BiometricKeystoreManager.isBiometricAvailable(context)
    }

    var showAutoLockPicker by remember { mutableStateOf(false) }
    var showClipboardPicker by remember { mutableStateOf(false) }
    var showExportPassphraseDialog by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<CharArray?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var backupStatusMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val passphrase = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri == null || passphrase == null) {
            passphrase?.fill('\u0000')
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            runCatching {
                val bytes = vaultRepository.exportBackup(passphrase)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(bytes)
                        stream.flush()
                    } ?: error("Unable to open destination file")
                }
            }.onSuccess {
                backupStatusMessage = "Encrypted backup exported." to false
            }.onFailure { err ->
                backupStatusMessage = (err.message ?: "Export failed") to true
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
        }
    }

    fun toggleBiometric(enable: Boolean) {
        if (!enable) {
            scope.launch {
                vaultRepository.clearBiometrics()
                preferencesRepository.setBiometricEnabled(false)
            }
            return
        }
        val hostActivity = activity ?: return
        val cipher = runCatching { BiometricKeystoreManager.createEncryptCipher() }.getOrNull()
        if (cipher == null) {
            backupStatusMessage = "Biometric hardware unavailable." to true
            return
        }
        BiometricPromptHelper.authenticateWithCrypto(
            activity = hostActivity,
            cipher = cipher,
            title = "Enable Biometric Unlock",
            subtitle = "Confirm biometrics to wrap your vault key",
            negativeButtonText = "Cancel",
            onSuccess = { authenticatedCipher ->
                scope.launch {
                    val enrolled = vaultRepository.enrollBiometrics(authenticatedCipher)
                    preferencesRepository.setBiometricEnabled(enrolled)
                    if (!enrolled) {
                        backupStatusMessage = "Could not enroll biometric key." to true
                    }
                }
            },
            onError = { msg ->
                backupStatusMessage = msg to true
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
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
                        text = "Settings",
                        style = typography.headlineLg,
                        color = colors.onBackground
                    )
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
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.xl)
                ) {
                    // About Plain Keep
                    PlainFlatCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(PlainSpacing.lg)
                        ) {
                            Image(
                                painter = painterResource(
                                    id = if (colors.isDark) {
                                        R.drawable.ic_app_icon_dark
                                    } else {
                                        R.drawable.ic_app_icon_light
                                    }
                                ),
                                contentDescription = "Plain Keep app icon",
                                modifier = Modifier.size(48.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                Text(
                                    text = "Plain Keep",
                                    style = typography.titleMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "v0.1.0 · Plain Suite · Offline",
                                    style = typography.bodySm,
                                    color = colors.mutedText
                                )
                            }
                        }
                    }

                    // Appearance
                    Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                        Text(
                            text = "Appearance",
                            style = typography.labelMd,
                            color = colors.mutedText,
                            modifier = Modifier.padding(horizontal = PlainSpacing.xs)
                        )
                        PlainFlatCard(
                            contentPadding = PaddingValues(
                                horizontal = PlainSpacing.lg,
                                vertical = PlainSpacing.md
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Theme",
                                    style = typography.titleMd,
                                    color = colors.onSurface
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(PlainShapes.full)
                                        .background(colors.background)
                                        .border(1.dp, colors.border, PlainShapes.full)
                                        .padding(PlainSpacing.xs),
                                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                                ) {
                                    ThemeMode.entries.forEach { mode ->
                                        val selected = themeMode == mode
                                        Box(
                                            modifier = Modifier
                                                .clip(PlainShapes.full)
                                                .then(
                                                    if (selected) {
                                                        Modifier
                                                            .background(colors.surface)
                                                            .border(1.dp, colors.primary, PlainShapes.full)
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .clickable(role = Role.Tab) {
                                                    scope.launch { preferencesRepository.setThemeMode(mode) }
                                                }
                                                .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.xs)
                                        ) {
                                            Text(
                                                text = mode.label,
                                                style = typography.labelMd,
                                                color = if (selected) colors.onSurface else colors.mutedText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Security
                    Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                        Text(
                            text = "Security",
                            style = typography.labelMd,
                            color = colors.mutedText,
                            modifier = Modifier.padding(horizontal = PlainSpacing.xs)
                        )

                        PlainFlatCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Biometric Unlock",
                                        style = typography.bodyMd,
                                        color = colors.onSurface
                                    )
                                    if (!biometricAvailable) {
                                        Text(
                                            text = "Unavailable on this device",
                                            style = typography.bodySm,
                                            color = colors.mutedText
                                        )
                                    }
                                }
                                PlainSwitch(
                                    checked = biometricEnabled && biometricAvailable,
                                    enabled = biometricAvailable,
                                    onCheckedChange = { toggleBiometric(it) }
                                )
                            }
                        }

                        PlainFlatCard(onClick = { showAutoLockPicker = true }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Auto-Lock Timer",
                                    style = typography.bodyMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = autoLockTimer.label,
                                    style = typography.monoSm,
                                    color = colors.mutedText
                                )
                            }
                        }

                        PlainFlatCard(onClick = { showClipboardPicker = true }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Clear Clipboard",
                                    style = typography.bodyMd,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = clipboardTimeout.label,
                                    style = typography.monoSm,
                                    color = colors.mutedText
                                )
                            }
                        }

                        PlainFlatCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Block Screenshots (FLAG_SECURE)",
                                    style = typography.bodyMd,
                                    color = colors.onSurface,
                                    modifier = Modifier.weight(1f).padding(end = PlainSpacing.md)
                                )
                                PlainSwitch(
                                    checked = blockScreenshots,
                                    onCheckedChange = { checked ->
                                        scope.launch { preferencesRepository.setBlockScreenshots(checked) }
                                    }
                                )
                            }
                        }
                    }

                    // Encrypted Local Backup
                    Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                        Text(
                            text = "Encrypted Local Backup",
                            style = typography.labelMd,
                            color = colors.mutedText,
                            modifier = Modifier.padding(horizontal = PlainSpacing.xs)
                        )

                        PlainFlatCard(onClick = {
                            backupStatusMessage = null
                            showExportPassphraseDialog = true
                        }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Export Encrypted Backup (.enc)",
                                    style = typography.bodyMd,
                                    color = colors.onSurface
                                )
                                Icon(
                                    imageVector = PlainIcons.Download,
                                    contentDescription = null,
                                    tint = colors.mutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        PlainFlatCard(onClick = {
                            backupStatusMessage = null
                            openBackupLauncher.launch(arrayOf("*/*"))
                        }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Import Backup",
                                    style = typography.bodyMd,
                                    color = colors.onSurface
                                )
                                Icon(
                                    imageVector = PlainIcons.Upload,
                                    contentDescription = null,
                                    tint = colors.mutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (backupStatusMessage != null) {
                            val (msg, isError) = backupStatusMessage!!
                            PlainFlatCard(
                                borderColor = if (isError) colors.warning else colors.primary,
                                contentPadding = PaddingValues(PlainSpacing.md)
                            ) {
                                Text(
                                    text = msg,
                                    style = typography.bodySm,
                                    color = if (isError) colors.warning else colors.primary
                                )
                            }
                        }

                        Text(
                            text = "Plain Keep stores everything locally. Export regularly to keep your backup safe.",
                            style = typography.bodySm,
                            color = colors.mutedText,
                            modifier = Modifier.padding(
                                top = PlainSpacing.xs,
                                start = PlainSpacing.xs,
                                end = PlainSpacing.xs
                            )
                        )
                    }
                }
            }
        }
    }

    if (showAutoLockPicker) {
        OptionPickerDialog(
            title = "Auto-Lock Timer",
            options = AutoLockTimer.entries.map { it to it.label },
            selected = autoLockTimer,
            onSelect = { timer ->
                showAutoLockPicker = false
                scope.launch { preferencesRepository.setAutoLockTimer(timer) }
            },
            onDismiss = { showAutoLockPicker = false }
        )
    }

    if (showClipboardPicker) {
        OptionPickerDialog(
            title = "Clear Clipboard",
            options = ClipboardTimeout.entries.map { it to it.label },
            selected = clipboardTimeout,
            onSelect = { timeout ->
                showClipboardPicker = false
                scope.launch { preferencesRepository.setClipboardTimeout(timeout) }
            },
            onDismiss = { showClipboardPicker = false }
        )
    }

    if (showExportPassphraseDialog) {
        ExportBackupDialog(
            onDismiss = { showExportPassphraseDialog = false },
            onConfirm = { passphrase ->
                showExportPassphraseDialog = false
                pendingExportPassphrase = passphrase
                val date = LocalDate.now().toString()
                createBackupLauncher.launch("plainkeep-backup-$date.enc")
            }
        )
    }

    if (pendingImportUri != null) {
        val importUri = pendingImportUri!!
        ImportBackupDialog(
            onDismiss = { pendingImportUri = null },
            onConfirm = { passphrase, replaceExisting ->
                pendingImportUri = null
                scope.launch {
                    runCatching {
                        val bytes = withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(importUri)?.use { it.readBytes() }
                                ?: error("Unable to read backup file")
                        }
                        vaultRepository.importBackup(bytes, passphrase, replaceExisting)
                    }.onSuccess { count ->
                        val verb = if (replaceExisting) "Replaced vault with" else "Imported"
                        backupStatusMessage = "$verb $count entries." to false
                    }.onFailure { err ->
                        val message = when (err) {
                            is BackupException -> err.message ?: "Invalid backup or passphrase"
                            else -> err.message ?: "Import failed"
                        }
                        backupStatusMessage = message to true
                    }
                }
            }
        )
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Dialog(onDismissRequest = onDismiss) {
        PlainFlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                Text(
                    text = title,
                    style = typography.headlineMd,
                    color = colors.onSurface,
                    modifier = Modifier.padding(bottom = PlainSpacing.xs)
                )
                options.forEach { (value, label) ->
                    val isSelected = value == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PlainShapes.md)
                            .background(colors.background)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) colors.primary else colors.border,
                                shape = PlainShapes.md
                            )
                            .clickable(role = Role.RadioButton) { onSelect(value) }
                            .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = typography.monoMd,
                            color = colors.onSurface
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = PlainIcons.Check,
                                contentDescription = "Selected",
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportBackupDialog(
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var passphrase by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        PlainFlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)) {
                Text(
                    text = "Export Encrypted Backup",
                    style = typography.headlineMd,
                    color = colors.onSurface
                )
                Text(
                    text = "Encrypt the .enc file with your master passphrase or a dedicated backup passphrase.",
                    style = typography.bodySm,
                    color = colors.mutedText
                )
                PlainTextField(
                    value = passphrase,
                    onValueChange = {
                        passphrase = it
                        error = null
                    },
                    placeholder = "Backup passphrase",
                    textStyle = typography.monoMd,
                    visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                        autoCorrectEnabled = false
                    ),
                    trailingContent = {
                        Icon(
                            imageVector = if (reveal) PlainIcons.EyeOff else PlainIcons.Eye,
                            contentDescription = "Reveal passphrase",
                            tint = colors.mutedText,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(role = Role.Button) { reveal = !reveal }
                        )
                    }
                )
                PlainTextField(
                    value = confirm,
                    onValueChange = {
                        confirm = it
                        error = null
                    },
                    placeholder = "Confirm passphrase",
                    textStyle = typography.monoMd,
                    visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        autoCorrectEnabled = false
                    )
                )
                if (error != null) {
                    Text(
                        text = error!!,
                        style = typography.bodySm,
                        color = colors.warning
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                ) {
                    PlainSecondaryButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    PlainPrimaryButton(
                        text = "Choose File",
                        onClick = {
                            when {
                                passphrase.length < 6 -> error = "Use at least 6 characters"
                                passphrase != confirm -> error = "Passphrases do not match"
                                else -> {
                                    val chars = passphrase.toCharArray()
                                    passphrase = ""
                                    confirm = ""
                                    onConfirm(chars)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportBackupDialog(
    onDismiss: () -> Unit,
    onConfirm: (passphrase: CharArray, replaceExisting: Boolean) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    var passphrase by remember { mutableStateOf("") }
    var replaceExisting by remember { mutableStateOf(false) }
    var reveal by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        PlainFlatCard {
            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)) {
                Text(
                    text = "Import Encrypted Backup",
                    style = typography.headlineMd,
                    color = colors.onSurface
                )
                PlainTextField(
                    value = passphrase,
                    onValueChange = {
                        passphrase = it
                        error = null
                    },
                    placeholder = "Backup passphrase",
                    textStyle = typography.monoMd,
                    visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        autoCorrectEnabled = false
                    ),
                    trailingContent = {
                        Icon(
                            imageVector = if (reveal) PlainIcons.EyeOff else PlainIcons.Eye,
                            contentDescription = "Reveal passphrase",
                            tint = colors.mutedText,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(role = Role.Button) { reveal = !reveal }
                        )
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                ) {
                    PlainFilterPill(
                        label = "Merge",
                        selected = !replaceExisting,
                        onClick = { replaceExisting = false },
                        modifier = Modifier.weight(1f)
                    )
                    PlainFilterPill(
                        label = "Replace",
                        selected = replaceExisting,
                        onClick = { replaceExisting = true },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (error != null) {
                    Text(
                        text = error!!,
                        style = typography.bodySm,
                        color = colors.warning
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(PlainSpacing.sm)
                ) {
                    PlainSecondaryButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    PlainPrimaryButton(
                        text = "Import",
                        onClick = {
                            if (passphrase.isEmpty()) {
                                error = "Enter backup passphrase"
                            } else {
                                val chars = passphrase.toCharArray()
                                passphrase = ""
                                onConfirm(chars, replaceExisting)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
