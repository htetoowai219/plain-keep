package com.plainsuite.plainkeep.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.plainsuite.plainkeep.R
import com.plainsuite.plainkeep.data.PreferencesRepository
import com.plainsuite.plainkeep.data.VaultRepository
import com.plainsuite.plainkeep.security.BiometricKeystoreManager
import com.plainsuite.plainkeep.security.PasswordGenerator
import com.plainsuite.plainkeep.security.StrengthLevel
import com.plainsuite.plainkeep.ui.components.BiometricPromptHelper
import com.plainsuite.plainkeep.ui.components.PlainFlatCard
import com.plainsuite.plainkeep.ui.components.PlainIcons
import com.plainsuite.plainkeep.ui.components.PlainPrimaryButton
import com.plainsuite.plainkeep.ui.components.PlainResponsiveContainer
import com.plainsuite.plainkeep.ui.components.PlainSwitch
import com.plainsuite.plainkeep.ui.components.PlainTextField
import com.plainsuite.plainkeep.ui.theme.PlainShapes
import com.plainsuite.plainkeep.ui.theme.PlainSpacing
import com.plainsuite.plainkeep.ui.theme.PlainTheme
import kotlinx.coroutines.launch

@Composable
fun LockGateScreen(
    isOnboarding: Boolean,
    biometricEnabled: Boolean,
    hasBiometricWrap: Boolean,
    vaultRepository: VaultRepository,
    preferencesRepository: PreferencesRepository,
    onOnboardingComplete: () -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    val biometricAvailable = remember(context) {
        BiometricKeystoreManager.isBiometricAvailable(context)
    }
    val canUnlockWithBiometrics = !isOnboarding && biometricEnabled && hasBiometricWrap && biometricAvailable

    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var showPassphrase by remember { mutableStateOf(false) }
    var showConfirmPassphrase by remember { mutableStateOf(false) }
    var passphraseExpanded by remember(canUnlockWithBiometrics) {
        mutableStateOf(!canUnlockWithBiometrics)
    }
    var enrollBiometricsOnSetup by remember { mutableStateOf(biometricAvailable) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun triggerBiometricUnlock() {
        val hostActivity = activity ?: return
        val cipher = vaultRepository.getBiometricDecryptCipherOrNull()
        if (cipher == null) {
            scope.launch {
                vaultRepository.clearBiometrics()
                preferencesRepository.setBiometricEnabled(false)
            }
            passphraseExpanded = true
            errorMessage = "Biometrics changed on device. Unlock with your master passphrase."
            return
        }
        BiometricPromptHelper.authenticateWithCrypto(
            activity = hostActivity,
            cipher = cipher,
            title = "Unlock Plain Keep",
            subtitle = "Verify biometrics to decrypt your local vault",
            negativeButtonText = "Use Master Passphrase",
            onSuccess = { unlockedCipher ->
                scope.launch {
                    isBusy = true
                    val ok = vaultRepository.unlockWithBiometricCipher(unlockedCipher)
                    isBusy = false
                    if (!ok) {
                        passphraseExpanded = true
                        errorMessage = "Biometric key could not decrypt vault. Use Master Passphrase."
                    }
                }
            },
            onError = { msg ->
                passphraseExpanded = true
                errorMessage = msg
            },
            onCancel = {
                passphraseExpanded = true
            }
        )
    }

    LaunchedEffect(canUnlockWithBiometrics) {
        if (canUnlockWithBiometrics) {
            triggerBiometricUnlock()
        }
    }

    fun submitUnlock() {
        if (isBusy) return
        if (passphrase.isEmpty()) {
            errorMessage = "Enter your master passphrase"
            return
        }
        val chars = passphrase.toCharArray()
        passphrase = ""
        errorMessage = null
        isBusy = true
        scope.launch {
            val ok = runCatching { vaultRepository.unlockWithPassphrase(chars) }
                .getOrElse {
                    errorMessage = it.message ?: "Failed to unlock vault"
                    false
                }
            isBusy = false
            if (!ok && errorMessage == null) {
                errorMessage = "Incorrect master passphrase"
            }
        }
    }

    fun submitOnboarding() {
        if (isBusy) return
        if (passphrase.length < 8) {
            errorMessage = "Use at least 8 characters for your master passphrase"
            return
        }
        if (passphrase != confirmPassphrase) {
            errorMessage = "Passphrases do not match"
            return
        }
        val chars = passphrase.toCharArray()
        val wantBiometric = enrollBiometricsOnSetup && biometricAvailable && activity != null
        passphrase = ""
        confirmPassphrase = ""
        errorMessage = null
        isBusy = true
        scope.launch {
            val created = runCatching { vaultRepository.createVault(chars) }
            if (created.isFailure) {
                isBusy = false
                errorMessage = created.exceptionOrNull()?.message ?: "Failed to create vault"
                return@launch
            }
            if (wantBiometric) {
                val cipher = runCatching { BiometricKeystoreManager.createEncryptCipher() }.getOrNull()
                if (cipher != null) {
                    BiometricPromptHelper.authenticateWithCrypto(
                        activity = activity,
                        cipher = cipher,
                        title = "Enable Biometric Unlock",
                        subtitle = "Confirm biometrics to protect your vault key",
                        negativeButtonText = "Skip",
                        onSuccess = { authenticatedCipher ->
                            scope.launch {
                                val enrolled = vaultRepository.enrollBiometrics(authenticatedCipher)
                                preferencesRepository.setBiometricEnabled(enrolled)
                                isBusy = false
                                onOnboardingComplete()
                            }
                        },
                        onError = {
                            scope.launch {
                                preferencesRepository.setBiometricEnabled(false)
                                isBusy = false
                                onOnboardingComplete()
                            }
                        },
                        onCancel = {
                            scope.launch {
                                preferencesRepository.setBiometricEnabled(false)
                                isBusy = false
                                onOnboardingComplete()
                            }
                        }
                    )
                    return@launch
                }
            }
            isBusy = false
            onOnboardingComplete()
        }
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PlainSpacing.lg, vertical = PlainSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = PlainIcons.Lock,
                            contentDescription = "Vault locked",
                            tint = colors.mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = PlainSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(PlainSpacing.xl)
                ) {
                    Image(
                        painter = painterResource(
                            id = if (colors.isDark) {
                                R.drawable.ic_boot_splash_dark
                            } else {
                                R.drawable.ic_boot_splash_light
                            }
                        ),
                        contentDescription = "Plain Keep shield logo",
                        modifier = Modifier.size(64.dp)
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
                    ) {
                        Text(
                            text = if (isOnboarding) "Create Master Vault" else "Vault Locked",
                            style = typography.headlineMd,
                            color = colors.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isOnboarding) {
                                "Set a master passphrase for local AES-256 encryption"
                            } else {
                                "Unlock to access your secure keys"
                            },
                            style = typography.bodySm,
                            color = colors.mutedText,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (isOnboarding) {
                        val strength = remember(passphrase) {
                            PasswordGenerator.assessPassword(passphrase)
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                Text(
                                    text = "Master Passphrase",
                                    style = typography.labelMd,
                                    color = colors.mutedText
                                )
                                PlainTextField(
                                    value = passphrase,
                                    onValueChange = {
                                        passphrase = it
                                        errorMessage = null
                                    },
                                    placeholder = "[ •••••••• ]",
                                    textStyle = typography.monoMd,
                                    visualTransformation = if (showPassphrase) {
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
                                        Icon(
                                            imageVector = if (showPassphrase) PlainIcons.EyeOff else PlainIcons.Eye,
                                            contentDescription = "Reveal master passphrase",
                                            tint = colors.mutedText,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable(role = Role.Button) {
                                                    showPassphrase = !showPassphrase
                                                }
                                        )
                                    }
                                )

                                if (passphrase.isNotEmpty()) {
                                    val barColor = when (strength.level) {
                                        StrengthLevel.WEAK, StrengthLevel.FAIR -> colors.warning
                                        StrengthLevel.STRONG -> colors.primary
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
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
                                                .background(barColor)
                                        )
                                    }
                                    Text(
                                        text = strength.level.label,
                                        style = typography.labelMd,
                                        color = barColor
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)) {
                                Text(
                                    text = "Confirm Passphrase",
                                    style = typography.labelMd,
                                    color = colors.mutedText
                                )
                                PlainTextField(
                                    value = confirmPassphrase,
                                    onValueChange = {
                                        confirmPassphrase = it
                                        errorMessage = null
                                    },
                                    placeholder = "[ •••••••• ]",
                                    textStyle = typography.monoMd,
                                    visualTransformation = if (showConfirmPassphrase) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done,
                                        autoCorrectEnabled = false
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submitOnboarding() }),
                                    trailingContent = {
                                        Icon(
                                            imageVector = if (showConfirmPassphrase) PlainIcons.EyeOff else PlainIcons.Eye,
                                            contentDescription = "Reveal confirm passphrase",
                                            tint = colors.mutedText,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable(role = Role.Button) {
                                                    showConfirmPassphrase = !showConfirmPassphrase
                                                }
                                        )
                                    }
                                )
                            }

                            if (biometricAvailable) {
                                PlainFlatCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Enable Biometric Unlock",
                                            style = typography.bodyMd,
                                            color = colors.onSurface
                                        )
                                        PlainSwitch(
                                            checked = enrollBiometricsOnSetup,
                                            onCheckedChange = { enrollBiometricsOnSetup = it }
                                        )
                                    }
                                }
                            }

                            if (errorMessage != null) {
                                Text(
                                    text = errorMessage!!,
                                    style = typography.bodySm,
                                    color = colors.warning
                                )
                            }

                            PlainPrimaryButton(
                                text = if (isBusy) "Creating Vault..." else "Create Vault",
                                onClick = { submitOnboarding() },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(PlainSpacing.md)
                        ) {
                            if (canUnlockWithBiometrics) {
                                PlainPrimaryButton(
                                    text = "Unlock with Biometrics",
                                    icon = PlainIcons.Fingerprint,
                                    onClick = { triggerBiometricUnlock() },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(PlainShapes.md)
                                        .clickable(role = Role.Button) {
                                            passphraseExpanded = !passphraseExpanded
                                        }
                                        .padding(vertical = PlainSpacing.md),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Use Master Passphrase",
                                        style = typography.labelMd,
                                        color = colors.mutedText
                                    )
                                }
                            }

                            AnimatedVisibility(visible = passphraseExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(PlainSpacing.sm)) {
                                    PlainTextField(
                                        value = passphrase,
                                        onValueChange = {
                                            passphrase = it
                                            errorMessage = null
                                        },
                                        placeholder = "[ •••••••• ]",
                                        textStyle = typography.monoMd,
                                        visualTransformation = if (showPassphrase) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done,
                                            autoCorrectEnabled = false
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { submitUnlock() }),
                                        trailingContent = {
                                            Icon(
                                                imageVector = if (showPassphrase) PlainIcons.EyeOff else PlainIcons.Eye,
                                                contentDescription = "Reveal master passphrase",
                                                tint = colors.mutedText,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clickable(role = Role.Button) {
                                                        showPassphrase = !showPassphrase
                                                    }
                                            )
                                        }
                                    )

                                    PlainPrimaryButton(
                                        text = if (isBusy) "Unlocking..." else "Unlock Vault",
                                        onClick = { submitUnlock() },
                                        enabled = !isBusy,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (errorMessage != null) {
                                Text(
                                    text = errorMessage!!,
                                    style = typography.bodySm,
                                    color = colors.warning,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                Text(
                    text = if (isOnboarding) "Offline · AES-256" else "Offline · Local Vault",
                    style = typography.monoSm,
                    color = colors.mutedText
                )
            }
        }
    }
}
