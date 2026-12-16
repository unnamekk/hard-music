package com.example.hardemusic.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.hardemusic.ui.theme.MusicDesign as M

private fun palette() = darkColorScheme(
    primary = M.Accent, onPrimary = M.Black, primaryContainer = M.Active, onPrimaryContainer = M.Primary,
    secondary = M.Primary, onSecondary = M.Black, secondaryContainer = M.Raised, onSecondaryContainer = M.Primary,
    background = M.Black, onBackground = M.Primary, surface = M.Panel, onSurface = M.Primary,
    surfaceVariant = M.Raised, onSurfaceVariant = M.Secondary, outline = M.Secondary,
    outlineVariant = M.Line, error = M.Danger, surfaceTint = M.Secondary,
    surfaceContainerLowest = M.Black, surfaceContainerLow = M.Panel, surfaceContainer = M.Panel,
    surfaceContainerHigh = M.Raised, surfaceContainerHighest = M.Raised
)

private val corners = Shapes(
    extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HardeMusicTheme(content: @Composable () -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val light = M.light
    androidx.compose.runtime.SideEffect {
        val activity = view.context as? android.app.Activity
        if (activity != null && !view.isInEditMode) {
            androidx.core.view.WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = light
                isAppearanceLightNavigationBars = light
            }
        }
    }
    MaterialTheme(colorScheme = palette(), typography = Typography, shapes = corners) {
        androidx.compose.runtime.CompositionLocalProvider(LocalContentColor provides M.Primary, content = content)
    }
}
