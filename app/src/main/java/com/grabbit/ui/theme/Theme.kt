package com.grabbit.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.grabbit.data.settings.ThemeMode
import com.materialkolor.PaletteStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GrabbitTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    pureBlack: Boolean = false,
    seedColor: Color = DefaultThemeColor,
    paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    contrastLevel: Double = 0.0,
    content: @Composable () -> Unit,
) {
    val darkTheme =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.BLACK -> true
        }
    val applyPureBlack = pureBlack || themeMode == ThemeMode.BLACK

    val context = LocalContext.current
    val baseScheme =
        remember(themeMode, darkTheme, dynamicColor, seedColor, paletteStyle, contrastLevel) {
            when {
                dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

                darkTheme -> themeColorScheme(seedColor, true, paletteStyle, contrastLevel)
                else -> themeColorScheme(seedColor, false, paletteStyle, contrastLevel)
            }
        }
    val rawScheme =
        remember(baseScheme, darkTheme, applyPureBlack) {
            if (darkTheme && applyPureBlack) baseScheme.pureBlack() else baseScheme
        }
    val motionScheme = remember { MotionScheme.expressive() }
    val colorScheme = animateColorScheme(rawScheme, motionScheme)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = motionScheme,
        shapes = GrabbitShapes,
        typography = GrabbitTypography,
        content = content,
    )
}
