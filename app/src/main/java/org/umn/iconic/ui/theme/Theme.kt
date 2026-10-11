package org.umn.iconic.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary            = PurplePrimary,
    onPrimary          = Color.White,
    primaryContainer   = PurplePrimaryLight,
    onPrimaryContainer = PurplePrimaryDark,
    secondary          = PurplePrimaryDark,
    background         = AppBackground,
    onBackground       = TextPrimary,
    surface            = AppSurface,
    onSurface          = TextPrimary,
    surfaceVariant     = PurplePrimaryLight,
    onSurfaceVariant   = TextSecondary,
    error              = ErrorRed,
)

private val DarkColors = darkColorScheme(
    primary            = PurplePrimary,
    onPrimary          = Color.White,
    primaryContainer   = PurplePrimaryDark,
    onPrimaryContainer = PurplePrimaryLight,
    secondary          = PurplePrimaryLight,
    background         = DarkBackground,
    onBackground       = DarkTextPrimary,
    surface            = DarkSurface,
    onSurface          = DarkTextPrimary,
    surfaceVariant     = PurplePrimaryDark,
    onSurfaceVariant   = DarkTextSecondary,
    error              = ErrorRed,
)

@Composable
fun IconicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        typography = IconicTypography,
        content = content
    )
}