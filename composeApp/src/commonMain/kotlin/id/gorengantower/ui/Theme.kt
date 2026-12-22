package id.gorengantower.ui

import androidx.compose.ui.graphics.Color

object Palette {
    val ink = Color(0xFF3B2314)
    val inkSoft = Color(0xFF6E4A33)
    val cream = Color(0xFFFFF6E5)
    val panel = Color(0xFFFFF1D6)
    val chili = Color(0xFFD9482B)
    val chiliDark = Color(0xFFA5321C)
    val leaf = Color(0xFF4E9A45)
    val leafDark = Color(0xFF2F6B2A)
    val gold = Color(0xFFF2B33D)
    val goldDark = Color(0xFFC0841B)
    val sambal = Color(0xFF8E2A1A)
    val dim = Color(0x99000000)
}

fun Long.argb() = Color(this.toInt())
