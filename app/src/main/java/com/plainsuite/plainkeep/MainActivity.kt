package com.plainsuite.plainkeep

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.plainsuite.plainkeep.domain.ThemeMode
import com.plainsuite.plainkeep.ui.navigation.PlainNavHost
import com.plainsuite.plainkeep.ui.theme.PlainKeepTheme
import com.plainsuite.plainkeep.ui.theme.PlainMotion
import com.plainsuite.plainkeep.ui.theme.PlainSpacing
import com.plainsuite.plainkeep.ui.theme.PlainTheme
import kotlinx.coroutines.delay

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as PlainKeepApplication).container

        setContent {
            val themeMode by appContainer.preferencesRepository.themeMode
                .collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)
            val blockScreenshots by appContainer.preferencesRepository.blockScreenshots
                .collectAsStateWithLifecycle(initialValue = true)

            LaunchedEffect(blockScreenshots) {
                if (blockScreenshots) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val darkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            var showBootSplash by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(420L)
                showBootSplash = false
            }

            PlainKeepTheme(darkTheme = darkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PlainNavHost(container = appContainer)

                    AnimatedVisibility(
                        visible = showBootSplash,
                        exit = fadeOut(animationSpec = tween(PlainMotion.SURFACE_ENTER_MS))
                    ) {
                        BootSplashOverlay(isDarkTheme = darkTheme)
                    }
                }
            }
        }
    }
}

@Composable
private fun BootSplashOverlay(isDarkTheme: Boolean) {
    val colors = PlainTheme.colors
    val typography = PlainTheme.typography

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = PlainSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.padding(top = 48.dp))

        Image(
            painter = painterResource(
                id = if (isDarkTheme) {
                    R.drawable.ic_boot_splash_dark
                } else {
                    R.drawable.ic_boot_splash_light
                }
            ),
            contentDescription = "Plain Keep shield logo",
            modifier = Modifier.size(88.dp)
        )

        Column(
            modifier = Modifier.padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PlainSpacing.xs)
        ) {
            Text(
                text = "Plain Keep",
                style = typography.titleMd,
                color = colors.onBackground
            )
            Text(
                text = "Plain Suite",
                style = typography.labelSm,
                color = colors.mutedText
            )
            Text(
                text = "Offline · AES-256",
                style = typography.monoSm,
                color = colors.mutedText,
                modifier = Modifier.padding(top = PlainSpacing.xs)
            )
        }
    }
}
