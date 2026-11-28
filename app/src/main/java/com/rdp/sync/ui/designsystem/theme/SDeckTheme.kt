package com.rdp.sync.ui.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.rdp.sync.ui.designsystem.tokens.SDeckColors
import com.rdp.sync.ui.designsystem.tokens.SDeckDark
import com.rdp.sync.ui.designsystem.tokens.SDeckLight

val LocalSDeckColors = staticCompositionLocalOf { SDeckDark }

object SDeckTheme {
    val colors: SDeckColors
        @Composable get() = LocalSDeckColors.current
}

private fun SDeckColors.toMaterialColorScheme(): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = accentPrimary,
            onPrimary = canvas,
            primaryContainer = accentPrimary,
            onPrimaryContainer = onAccentPrimary,
            secondary = textSecondary,
            onSecondary = canvas,
            background = canvas,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = textSecondary,
            error = danger,
            onError = canvas,
        )
    } else {
        lightColorScheme(
            primary = accentPrimary,
            onPrimary = canvas,
            primaryContainer = accentPrimary,
            onPrimaryContainer = onAccentPrimary,
            secondary = textSecondary,
            onSecondary = canvas,
            background = canvas,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = textSecondary,
            error = danger,
            onError = canvas,
        )
    }
}

@Composable
fun SDeckTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (useDarkTheme) SDeckDark else SDeckLight
    CompositionLocalProvider(LocalSDeckColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toMaterialColorScheme(),
            content = content,
        )
    }
}
