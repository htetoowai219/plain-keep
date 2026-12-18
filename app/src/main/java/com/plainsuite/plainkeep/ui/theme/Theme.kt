package com.plainsuite.plainkeep.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
object PlainSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val maxContentWidth = 560.dp
}

@Immutable
object PlainShapes {
    val sm = RoundedCornerShape(6.dp)
    val md = RoundedCornerShape(12.dp)
    val lg = RoundedCornerShape(16.dp)
    val full = CircleShape
}

@Immutable
object PlainMotion {
    const val STATE_CHANGE_MS = 100
    const val SURFACE_ENTER_MS = 180
}

object PlainTheme {
    val colors: PlainColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPlainColors.current

    val typography: PlainTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalPlainTypography.current
}

@Composable
fun PlainKeepTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val plainColors = if (darkTheme) DarkPlainColors else LightPlainColors
    val plainTypography = PlainTypography()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val materialColorScheme = if (darkTheme) {
        darkColorScheme(
            primary = plainColors.primary,
            onPrimary = plainColors.onPrimary,
            secondary = plainColors.secondary,
            onSecondary = plainColors.onSecondary,
            background = plainColors.background,
            onBackground = plainColors.onBackground,
            surface = plainColors.surface,
            onSurface = plainColors.onSurface,
            surfaceVariant = plainColors.navSurface,
            onSurfaceVariant = plainColors.mutedText,
            outline = plainColors.border,
            error = plainColors.warning,
            onError = plainColors.onWarning
        )
    } else {
        lightColorScheme(
            primary = plainColors.primary,
            onPrimary = plainColors.onPrimary,
            secondary = plainColors.secondary,
            onSecondary = plainColors.onSecondary,
            background = plainColors.background,
            onBackground = plainColors.onBackground,
            surface = plainColors.surface,
            onSurface = plainColors.onSurface,
            surfaceVariant = plainColors.navSurface,
            onSurfaceVariant = plainColors.mutedText,
            outline = plainColors.border,
            error = plainColors.warning,
            onError = plainColors.onWarning
        )
    }

    val materialTypography = Typography(
        headlineLarge = plainTypography.headlineLg,
        headlineMedium = plainTypography.headlineMd,
        titleMedium = plainTypography.titleMd,
        bodyLarge = plainTypography.bodyMd,
        bodyMedium = plainTypography.bodyMd,
        bodySmall = plainTypography.bodySm,
        labelMedium = plainTypography.labelMd,
        labelSmall = plainTypography.labelSm
    )

    val materialShapes = Shapes(
        small = PlainShapes.sm,
        medium = PlainShapes.md,
        large = PlainShapes.lg
    )

    CompositionLocalProvider(
        LocalPlainColors provides plainColors,
        LocalPlainTypography provides plainTypography
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = materialTypography,
            shapes = materialShapes,
            content = content
        )
    }
}
