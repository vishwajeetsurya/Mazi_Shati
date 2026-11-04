package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Material 3 Tonal Card & Bento Grid Design System — Color Tokens
// ============================================================================

// Primary Brand Greens (Krushi 50..900) — Deep Agriculture Green & Soft Sage
val Krushi50 = Color(0xFFF1F8E9)
val Krushi100 = Color(0xFFDCEDC8) // Soft sage green container
val Krushi200 = Color(0xFFC5E1A5)
val Krushi500 = Color(0xFF4CAF50)
val Krushi600 = Color(0xFF388E3C)
val Krushi700 = Color(0xFF2E7D32) // Primary brand deep agriculture green
val Krushi800 = Color(0xFF1B5E20)
val Krushi900 = Color(0xFF0D3B10)

// Light Mode Surfaces & Typography
val StoneBackgroundLight = Color(0xFFF8FBF6)      // Main background "#F8FBF6"
val StoneSurfaceLight = Color(0xFFFFFFFF)         // Card background "#FFFFFF"
val StoneSurfaceVariantLight = Color(0xFFF5F5F4)  // Secondary surface: Warm off-white
val StoneBorderLight = Color(0xFFE7E5E4)          // Subtle 1dp outline
val StoneTextPrimaryLight = Color(0xFF1C1917)     // Main text: Dark charcoal
val StoneTextSecondaryLight = Color(0xFF78716C)   // Secondary text: Muted stone grey

// Dark Mode Surfaces & Typography (Stone-950 inspired)
val StoneBackgroundDark = Color(0xFF0C0A09)       // Main background "#0C0A09"
val StoneSurfaceDark = Color(0xFF1C1917)          // Cards: Dark tonal surfaces
val StoneSurfaceVariantDark = Color(0xFF292524)   // Secondary surfaces: Slightly elevated dark stone
val StoneBorderDark = Color(0xFF44403C)           // Subtle dark outlines
val StoneTextPrimaryDark = Color(0xFFF5F5F4)      // High-contrast white
val StoneTextSecondaryDark = Color(0xFFA8A29E)    // High-contrast muted grey

// Semantic Status Colors (Light Mode)
val StatusSuccessBgLight = Color(0xFFDCFCE7)
val StatusSuccessTextLight = Color(0xFF166534)
val StatusSuccessBorderLight = Color(0xFFBBF7D0)

val StatusWarningBgLight = Color(0xFFFEF3C7)
val StatusWarningTextLight = Color(0xFF92400E)
val StatusWarningBorderLight = Color(0xFFFDE68A)

val StatusErrorBgLight = Color(0xFFFEE2E2)
val StatusErrorTextLight = Color(0xFF991B1B)
val StatusErrorBorderLight = Color(0xFFFECACA)

val StatusInfoBgLight = Color(0xFFE0F2FE)
val StatusInfoTextLight = Color(0xFF075985)
val StatusInfoBorderLight = Color(0xFFBAE6FD)

// Semantic Status Colors (Dark Mode)
val StatusSuccessBgDark = Color(0xFF052E16)
val StatusSuccessTextDark = Color(0xFF86EFAC)
val StatusSuccessBorderDark = Color(0xFF14532D)

val StatusWarningBgDark = Color(0xFF451A03)
val StatusWarningTextDark = Color(0xFFFCD34D)
val StatusWarningBorderDark = Color(0xFF78350F)

val StatusErrorBgDark = Color(0xFF450A0A)
val StatusErrorTextDark = Color(0xFFFCA5A5)
val StatusErrorBorderDark = Color(0xFF7F1D1D)

val StatusInfoBgDark = Color(0xFF082F49)
val StatusInfoTextDark = Color(0xFF7DD3FC)
val StatusInfoBorderDark = Color(0xFF0C4A6E)

// Soft Pastel Bento Icon Containers & Tints (Light Mode)
val PastelAmberBgLight = Color(0xFFFEF3C7)
val PastelAmberIconLight = Color(0xFFB45309)

val PastelEmeraldBgLight = Color(0xFFD1FAE5)
val PastelEmeraldIconLight = Color(0xFF047857)

val PastelSkyBgLight = Color(0xFFE0F2FE)
val PastelSkyIconLight = Color(0xFF0369A1)

val PastelPurpleBgLight = Color(0xFFF3E8FF)
val PastelPurpleIconLight = Color(0xFF7E22CE)

val PastelOrangeBgLight = Color(0xFFFFEDD5)
val PastelOrangeIconLight = Color(0xFFC2410C)

val PastelRoseBgLight = Color(0xFFFFE4E6)
val PastelRoseIconLight = Color(0xFFBE123C)

val PastelTealBgLight = Color(0xFFCCFBF1)
val PastelTealIconLight = Color(0xFF0F766E)

val PastelIndigoBgLight = Color(0xFFE0E7FF)
val PastelIndigoIconLight = Color(0xFF4338CA)

// Soft Pastel Bento Icon Containers & Tints (Dark Mode)
val PastelAmberBgDark = Color(0xFF451A03)
val PastelAmberIconDark = Color(0xFFFCD34D)

val PastelEmeraldBgDark = Color(0xFF064E3B)
val PastelEmeraldIconDark = Color(0xFF6EE7B7)

val PastelSkyBgDark = Color(0xFF082F49)
val PastelSkyIconDark = Color(0xFF7DD3FC)

val PastelPurpleBgDark = Color(0xFF3B0764)
val PastelPurpleIconDark = Color(0xFFD8B4FE)

val PastelOrangeBgDark = Color(0xFF431407)
val PastelOrangeIconDark = Color(0xFFFDBA74)

val PastelRoseBgDark = Color(0xFF4C0519)
val PastelRoseIconDark = Color(0xFFFDA4AF)

val PastelTealBgDark = Color(0xFF134E4A)
val PastelTealIconDark = Color(0xFF5EEAD4)

val PastelIndigoBgDark = Color(0xFF1E1B4B)
val PastelIndigoIconDark = Color(0xFFA5B4FC)

// Legacy aliases preserved for backward compatibility across screens
val FarmGreenPrimaryLight = Krushi700
val FarmGreenOnPrimaryLight = Color(0xFFFFFFFF)
val FarmGreenContainerLight = Krushi100
val FarmGreenOnContainerLight = Krushi900

val FarmEarthBrownLight = Color(0xFF8D5B4C)
val FarmEarthBrownOnLight = Color(0xFFFFFFFF)
val FarmEarthBrownContainerLight = Color(0xFFF5EBE0)
val FarmEarthBrownOnContainerLight = Color(0xFF381E15)

val FarmGoldAccentLight = Color(0xFFD97706)
val FarmGoldContainerLight = PastelAmberBgLight
val FarmGoldOnContainerLight = PastelAmberIconLight

val FarmBackgroundLight = StoneBackgroundLight
val FarmOnBackgroundLight = StoneTextPrimaryLight
val FarmSurfaceLight = StoneSurfaceLight
val FarmOnSurfaceLight = StoneTextPrimaryLight
val FarmSurfaceVariantLight = StoneSurfaceVariantLight
val FarmOnSurfaceVariantLight = StoneTextSecondaryLight
val FarmOutlineLight = StoneBorderLight

val FarmGreenPrimaryDark = Color(0xFF81C784)
val FarmGreenOnPrimaryDark = Krushi900
val FarmGreenContainerDark = Krushi800
val FarmGreenOnContainerDark = Krushi100

val FarmEarthBrownDark = Color(0xFFDDB892)
val FarmEarthBrownOnDark = Color(0xFF3F2117)
val FarmEarthBrownContainerDark = Color(0xFF5D392C)
val FarmEarthBrownOnContainerDark = Color(0xFFF5EBE0)

val FarmGoldAccentDark = Color(0xFFFBBF24)
val FarmGoldContainerDark = PastelAmberBgDark
val FarmGoldOnContainerDark = PastelAmberIconDark

val FarmBackgroundDark = StoneBackgroundDark
val FarmOnBackgroundDark = StoneTextPrimaryDark
val FarmSurfaceDark = StoneSurfaceDark
val FarmOnSurfaceDark = StoneTextPrimaryDark
val FarmSurfaceVariantDark = StoneSurfaceVariantDark
val FarmOnSurfaceVariantDark = StoneTextSecondaryDark
val FarmOutlineDark = StoneBorderDark

// Utility Functional Colors
val FarmSuccessGreen = Krushi700
val FarmErrorRed = Color(0xFFDC2626)
val FarmAlertAmber = Color(0xFFD97706)
val FarmInfoBlue = Color(0xFF0284C7)