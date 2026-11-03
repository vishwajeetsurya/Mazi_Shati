package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Material 3 Tonal Card & Bento Grid Palette (Matches Interactive Preview)
// ============================================================================

// Primary Brand Greens (Krushi 50..900)
val Krushi50 = Color(0xFFF1F8E9)
val Krushi100 = Color(0xFFDCEDC8)
val Krushi200 = Color(0xFFC5E1A5)
val Krushi500 = Color(0xFF4CAF50)
val Krushi600 = Color(0xFF388E3C)
val Krushi700 = Color(0xFF2E7D32)
val Krushi800 = Color(0xFF1B5E20)
val Krushi900 = Color(0xFF0D3B10)

// Warm Off-White & Stone Surfaces (Light & Dark Mode)
val StoneBackgroundLight = Color(0xFFF8FBF6) // #F8FBF6 warm off-white canvas
val StoneSurfaceLight = Color(0xFFFFFFFF)    // Pure white 16dp tonal cards
val StoneSurfaceVariantLight = Color(0xFFF5F5F4) // Stone-100
val StoneBorderLight = Color(0xFFE7E5E4)     // Stone-200 crisp 1dp border
val StoneTextPrimaryLight = Color(0xFF1C1917) // Stone-900
val StoneTextSecondaryLight = Color(0xFF78716C) // Stone-500

val StoneBackgroundDark = Color(0xFF0C0A09)  // Stone-950 deep dark canvas
val StoneSurfaceDark = Color(0xFF1C1917)     // Stone-900 dark card surface
val StoneSurfaceVariantDark = Color(0xFF292524) // Stone-800
val StoneBorderDark = Color(0xFF44403C)      // Stone-700 crisp 1dp border
val StoneTextPrimaryDark = Color(0xFFF5F5F4) // Stone-100
val StoneTextSecondaryDark = Color(0xFFA8A29E) // Stone-400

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