package com.grabbit.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme

val DefaultThemeColor: Color = Color(0xFF6750A4)

fun themeColorScheme(
    seedColor: Color = DefaultThemeColor,
    isDark: Boolean,
    paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    contrastLevel: Double = 0.0,
): ColorScheme =
    dynamicColorScheme(
        seedColor = seedColor,
        isDark = isDark,
        style = paletteStyle,
        contrastLevel = contrastLevel.coerceIn(0.0, 1.0),
        isAmoled = false,
    )

val MetrolistPaletteStyles: List<PaletteStyle> = PaletteStyle.entries.toList()
