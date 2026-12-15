package com.example.materialalarm

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun clockFontFamily(style: Int): FontFamily = when (style) {
    1 -> FontFamily.Monospace
    2 -> FontFamily.Serif
    3 -> FontFamily.Cursive
    6 -> FontFamily.Monospace
    else -> FontFamily.SansSerif
}

fun clockFontWeight(style: Int): FontWeight = when (style) {
    4 -> FontWeight.Light
    5 -> FontWeight.Black
    6 -> FontWeight.Black
    else -> FontWeight.Bold
}

fun clockFontSizeSp(level: Int): TextUnit = when (level) {
    0 -> 40.sp
    2 -> 64.sp
    else -> 52.sp
}

@Composable
fun FlipClockText(
    text: String,
    fontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        text.forEach { ch ->
            if (ch.isDigit()) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .background(Color.Black.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ch.toString(),
                        fontSize = fontSize,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = color
                    )
                }
            } else {
                Text(
                    text = ch.toString(),
                    fontSize = fontSize,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = color
                )
            }
        }
    }
}
