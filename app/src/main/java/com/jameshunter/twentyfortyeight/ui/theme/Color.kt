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
    // Grayscale tops out near-white at 2048, so end-game tiles take a deepening cool tint
    // to stay distinguishable while remaining calm.
    4096 -> Color(0xFFCDD7EA)
    8192 -> Color(0xFFAEC0E4)
    16384 -> Color(0xFF8FA8DE)
    32768 -> Color(0xFF6F90D8)
    else -> Color(0xFF5078D0) // 65536+
}

/** Dark digits on the bright/light tiles; light digits on dark and on the deep-blue end-game tiles. */
fun tileTextColor(value: Int): Color = if (value in 128..16384) TextDark else TextLight
