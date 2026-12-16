package com.example.hardemusic.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.sp
import com.example.hardemusic.R

private val inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold)
)

private fun style(size: Int, height: Int, weight: FontWeight = FontWeight.Normal, spacing: Float = 0f) =
    TextStyle(fontFamily = inter, fontSize = size.sp, lineHeight = height.sp,
        fontWeight = weight, letterSpacing = spacing.sp)

val Typography = Typography(
    displayLarge = style(56, 64, FontWeight.SemiBold, -1.6f),
    displayMedium = style(44, 52, FontWeight.SemiBold, -1.2f),
    displaySmall = style(36, 44, FontWeight.SemiBold, -1f),
    headlineLarge = style(32, 40, FontWeight.SemiBold, -.9f),
    headlineMedium = style(28, 35, FontWeight.SemiBold, -.8f),
    headlineSmall = style(24, 31, FontWeight.SemiBold, -.6f),
    titleLarge = style(22, 29, FontWeight.SemiBold, -.5f),
    titleMedium = style(17, 23, FontWeight.SemiBold, -.25f),
    titleSmall = style(15, 21, FontWeight.SemiBold, -.15f),
    bodyLarge = style(16, 23, spacing = -.1f),
    bodyMedium = style(14, 20),
    bodySmall = style(13, 18),
    labelLarge = style(14, 19, FontWeight.SemiBold),
    labelMedium = style(12, 16, FontWeight.SemiBold, .15f),
    labelSmall = style(11, 15, FontWeight.SemiBold, .2f)
)
