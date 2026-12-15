package com.example.materialalarm

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

fun clockFontFamily(style: Int): FontFamily = when (style) {
    1 -> FontFamily.Monospace
    2 -> FontFamily.Serif
    3 -> FontFamily.Cursive
    else -> FontFamily.SansSerif
}

fun clockFontWeight(style: Int): FontWeight = when (style) {
    4 -> FontWeight.Light
    5 -> FontWeight.Black
    else -> FontWeight.Bold
}

fun clockFontSizeSp(level: Int): TextUnit = when (level) {
    0 -> 40.sp
    2 -> 64.sp
    else -> 52.sp
}
