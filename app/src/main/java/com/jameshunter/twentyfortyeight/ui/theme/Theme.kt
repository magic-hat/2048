package com.jameshunter.twentyfortyeight.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColors = darkColorScheme(
    background = Background,
    surface = BoardColor,
    primary = TextLight,
    onPrimary = TextDark,
    onBackground = TextLight,
    onSurface = TextLight,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
