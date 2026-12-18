package com.plainsuite.plainkeep.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.plainsuite.plainkeep.di.AppContainer
import com.plainsuite.plainkeep.domain.AutoLockTimer
import com.plainsuite.plainkeep.domain.ClipboardTimeout
import com.plainsuite.plainkeep.domain.ThemeMode
import com.plainsuite.plainkeep.ui.components.PlainIcons
import com.plainsuite.plainkeep.ui.screens.EntryDetailScreen
import com.plainsuite.plainkeep.ui.screens.EntryEditScreen
import com.plainsuite.plainkeep.ui.screens.GeneratorScreen
import com.plainsuite.plainkeep.ui.screens.LockGateScreen
import com.plainsuite.plainkeep.ui.screens.SettingsScreen
import com.plainsuite.plainkeep.ui.screens.VaultListScreen
import com.plainsuite.plainkeep.ui.theme.PlainSpacing
import com.plainsuite.plainkeep.ui.theme.PlainTheme
import kotlinx.coroutines.launch

private object Routes {
    const val VAULT = "vault"
    const val GENERATOR = "generator"
    const val DETAIL = "detail/{entryId}"
    const val EDIT = "edit?entryId={entryId}"
    const val SETTINGS = "settings"

    fun detail(entryId: String) = "detail/$entryId"
    fun edit(entryId: String? = null) = if (entryId != null) "edit?entryId=$entryId" else "edit"
}

@Composable
fun PlainNavHost(container: AppContainer) {
    val hasVault by container.vaultRepository.hasVault.collectAsStateWithLifecycle()
    val isUnlocked by container.vaultRepository.isUnlocked.collectAsStateWithLifecycle()
    val hasBiometricWrap by container.vaultRepository.hasBiometricWrap.collectAsStateWithLifecycle()
    val entries by container.vaultRepository.entries.collectAsStateWithLifecycle()
    val clipboardToast by container.clipboardSafetyManager.toastState.collectAsStateWithLifecycle()

    val themeMode by container.preferencesRepository.themeMode
        .collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)
    val biometricEnabled by container.preferencesRepository.biometricEnabled
        .collectAsStateWithLifecycle(initialValue = false)
    val autoLockTimer by container.preferencesRepository.autoLockTimer
        .collectAsStateWithLifecycle(initialValue = AutoLockTimer.ONE_MINUTE)
    val clipboardTimeout by container.preferencesRepository.clipboardTimeout
        .collectAsStateWithLifecycle(initialValue = ClipboardTimeout.THIRTY_SECONDS)
    val blockScreenshots by container.preferencesRepository.blockScreenshots
        .collectAsStateWithLifecycle(initialValue = true)

    var isOnboardingFlow by remember { mutableStateOf(!hasVault) }

    if (!hasVault || !isUnlocked || isOnboardingFlow) {
        LockGateScreen(
            isOnboarding = !hasVault || isOnboardingFlow,
            biometricEnabled = biometricEnabled,
            hasBiometricWrap = hasBiometricWrap,
            vaultRepository = container.vaultRepository,
            preferencesRepository = container.preferencesRepository,
            onOnboardingComplete = { isOnboardingFlow = false }
        )
        return
    }

    val colors = PlainTheme.colors
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == Routes.VAULT || currentRoute == Routes.GENERATOR
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (showBottomBar) Modifier.statusBarsPadding() else Modifier)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.VAULT,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None }
            ) {
                composable(Routes.VAULT) {
                    VaultListScreen(
                        entries = entries,
                        clipboardToast = clipboardToast,
                        onLockNow = {
                            scope.launch { container.vaultRepository.lock() }
                        },
                        onOpenSettings = {
                            navController.navigate(Routes.SETTINGS)
                        },
                        onOpenEntry = { entryId ->
                            navController.navigate(Routes.detail(entryId))
                        },
                        onAddEntry = {
                            navController.navigate(Routes.edit(null))
                        },
                        onCopyEntrySecret = { entry ->
                            container.clipboardSafetyManager.copySecret(
                                text = entry.primaryCopySecret(),
                                timeout = clipboardTimeout,
                                label = "Copied"
                            )
                        }
                    )
                }

                composable(Routes.GENERATOR) {
                    GeneratorScreen(
                        clipboardToast = clipboardToast,
                        onOpenSettings = {
                            navController.navigate(Routes.SETTINGS)
                        },
                        onCopyGenerated = { value ->
                            container.clipboardSafetyManager.copySecret(
                                text = value,
                                timeout = clipboardTimeout,
                                label = "Copied"
                            )
                        }
                    )
                }

                composable(
                    route = Routes.DETAIL,
                    arguments = listOf(navArgument("entryId") { type = NavType.StringType })
                ) { entryBackStack ->
                    val entryId = entryBackStack.arguments?.getString("entryId")
                    val entry = remember(entries, entryId) {
                        entries.firstOrNull { it.id == entryId }
                    }
                    EntryDetailScreen(
                        entry = entry,
                        clipboardToast = clipboardToast,
                        onBack = { navController.popBackStack() },
                        onEdit = { id -> navController.navigate(Routes.edit(id)) },
                        onCopyField = { text, label ->
                            container.clipboardSafetyManager.copySecret(
                                text = text,
                                timeout = clipboardTimeout,
                                label = label
                            )
                        }
                    )
                }

                composable(
                    route = Routes.EDIT,
                    arguments = listOf(
                        navArgument("entryId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entryBackStack ->
                    val entryId = entryBackStack.arguments?.getString("entryId")
                    val existing = remember(entries, entryId) {
                        if (entryId == null) null else entries.firstOrNull { it.id == entryId }
                    }
                    EntryEditScreen(
                        existingEntry = existing,
                        onBack = { navController.popBackStack() },
                        onSave = { updated ->
                            scope.launch {
                                container.vaultRepository.upsertEntry(updated)
                                navController.popBackStack()
                            }
                        },
                        onDelete = { id ->
                            scope.launch {
                                container.vaultRepository.deleteEntry(id)
                                navController.popBackStack(Routes.VAULT, inclusive = false)
                            }
                        }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        themeMode = themeMode,
                        biometricEnabled = biometricEnabled,
                        autoLockTimer = autoLockTimer,
                        clipboardTimeout = clipboardTimeout,
                        blockScreenshots = blockScreenshots,
                        vaultRepository = container.vaultRepository,
                        preferencesRepository = container.preferencesRepository,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }

        if (showBottomBar) {
            PlainBottomNavBar(
                currentRoute = currentRoute,
                onSelectTab = { route ->
                    if (currentRoute != route) {
                        navController.navigate(route) {
                            popUpTo(Routes.VAULT) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun PlainBottomNavBar(
    currentRoute: String?,
    onSelectTab: (String) -> Unit
) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.navSurface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = colors.border)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = PlainSpacing.maxContentWidth)
                    .padding(horizontal = PlainSpacing.md, vertical = PlainSpacing.sm),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = "Vault",
                    icon = PlainIcons.Shield,
                    selected = currentRoute == Routes.VAULT,
                    onClick = { onSelectTab(Routes.VAULT) },
                    modifier = Modifier.weight(1f),
                    labelStyle = typography.labelMd
                )
                BottomNavItem(
                    label = "Generator",
                    icon = PlainIcons.Refresh,
                    selected = currentRoute == Routes.GENERATOR,
                    onClick = { onSelectTab(Routes.GENERATOR) },
                    modifier = Modifier.weight(1f),
                    labelStyle = typography.labelMd
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelStyle: androidx.compose.ui.text.TextStyle
) {
    val colors = PlainTheme.colors
    val tint = if (selected) colors.primary else colors.mutedText

    Column(
        modifier = modifier
            .clickable(
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = PlainSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = labelStyle,
            color = tint
        )
    }
}
