package com.grabbit.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val LightColors: ColorScheme = lightColorScheme()

val DarkColors: ColorScheme = darkColorScheme()

fun ColorScheme.pureBlack(): ColorScheme =
    copy(
        surface = Color.Black,
        background = Color.Black,
        surfaceDim = Color.Black,
        // Keep generated surfaceContainer* levels so cards, fields, lists and panels stay visible on pure black.
        surfaceContainerLowest = Color.Black,
        surfaceTint = Color.Black,
    )
