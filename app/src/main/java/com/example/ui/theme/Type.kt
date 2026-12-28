package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val ForgeDisplayFamily = FontFamily(Font(R.font.cairo, FontWeight.Bold))
val ForgeBodyFamily = FontFamily(Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal))
val ForgeMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

val ForgeTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = ForgeDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        color = ForgeTextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = ForgeDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = ForgeTextPrimary
    ),
    titleSmall = TextStyle(
        fontFamily = ForgeDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = ForgeTextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = ForgeBodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = ForgeTextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = ForgeBodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        color = ForgeTextSecondary
    ),
    labelLarge = TextStyle(
        fontFamily = ForgeDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = ForgeTextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = ForgeBodyFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = ForgeTextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = ForgeBodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = ForgeTextSecondary
    )
)
