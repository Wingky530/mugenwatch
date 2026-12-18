package com.mugenwatch.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun MugenWatchTheme(
    incognito: Boolean = false,
    content: @Composable () -> Unit
) {
    val cerydra = if (incognito) IncognitoCerydraColors else DefaultCerydraColors

    val colorScheme = darkColorScheme(
        primary = cerydra.primary,
        onPrimary = cerydra.onPrimary,
        primaryContainer = cerydra.primaryContainer,
        onPrimaryContainer = cerydra.onPrimaryContainer,
        secondary = cerydra.secondary,
        onSecondary = cerydra.onSecondary,
        background = cerydra.background,
        onBackground = cerydra.onBackground,
        surface = cerydra.surface,
        onSurface = cerydra.onSurface,
        surfaceVariant = cerydra.surfaceContainerHighest,
        onSurfaceVariant = cerydra.onSurfaceVariant,
        outline = cerydra.outline,
        outlineVariant = cerydra.outlineVariant,
        error = cerydra.error
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = cerydra.background.toArgb()
            window.navigationBarColor = cerydra.surface.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    CompositionLocalProvider(LocalCerydraColors provides cerydra) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

object CerydraTheme {
    val colors: CerydraColors
        @Composable get() = LocalCerydraColors.current
}
