package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val KrushiFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
    Font(R.font.noto_sans, FontWeight.Normal),
    Font(R.font.noto_sans, FontWeight.Medium),
    Font(R.font.noto_sans, FontWeight.SemiBold),
    Font(R.font.noto_sans, FontWeight.Bold)
)

// Section 1.3 Typography Hierarchy:
// - KPI numbers: 28–34sp bold (displaySmall / displayMedium / headlineLarge)
// - Screen titles: 24sp bold (headlineMedium)
// - Dashboard greeting: 22–24sp semibold (headlineSmall)
// - Section headings: 17–18sp semibold (titleMedium / titleLarge)
// - Card titles: 15–16sp semibold (titleSmall / labelLarge)
// - Body text: 14sp (bodyMedium)
// - Input labels: 13–14sp medium (labelMedium)
// - Supporting labels: 12–13sp (bodySmall / labelSmall)
val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.25).sp
    ),
    displaySmall = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp
    ),
    // Screen titles: 24sp bold
    headlineMedium = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp
    ),
    // Dashboard greeting: 22-24sp semibold
    headlineSmall = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.15).sp
    ),
    // Large section heading: 18sp semibold
    titleLarge = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    // Section headings: 17sp semibold
    titleMedium = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp
    ),
    // Card titles: 15-16sp semibold
    titleSmall = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp
    ),
    // Body text: 14sp
    bodyMedium = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp
    ),
    // Supporting labels: 12-13sp
    bodySmall = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.2.sp
    ),
    // Prominent button / card label: 15sp semibold
    labelLarge = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    // Input labels: 13-14sp medium
    labelMedium = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    // Supporting badges / micro labels: 12sp medium
    labelSmall = TextStyle(
        fontFamily = KrushiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp
    )
)

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
