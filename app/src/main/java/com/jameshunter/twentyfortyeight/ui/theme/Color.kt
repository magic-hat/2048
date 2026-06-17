package com.jameshunter.twentyfortyeight.ui.theme

import androidx.compose.ui.graphics.Color

// Dark, minimal, OLED-friendly palette.
val Background = Color(0xFF0F0F10)
val BoardColor = Color(0xFF1A1A1C)
val EmptyCell = Color(0xFF232326)
val TextLight = Color(0xFFEDEDED)
val TextDark = Color(0xFF0F0F10)
val TextMuted = Color(0xFF8A8A92)

/** Grayscale tile background — brighter as the number grows. */
fun tileColor(value: Int): Color = when (value) {
    2 -> Color(0xFF2C2C30)
    4 -> Color(0xFF3A3A3F)
    8 -> Color(0xFF494950)
    16 -> Color(0xFF585860)
    32 -> Color(0xFF6A6A73)
    64 -> Color(0xFF7E7E88)
    128 -> Color(0xFF93939D)
    256 -> Color(0xFFAAAAB4)
    512 -> Color(0xFFC2C2CC)
    1024 -> Color(0xFFD8D8E0)
    2048 -> Color(0xFFEDEDF2)
    else -> Color(0xFFFFFFFF)
}

/** Flip digit color to dark once tiles get bright enough to keep contrast. */
fun tileTextColor(value: Int): Color = if (value >= 128) TextDark else TextLight
