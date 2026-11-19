package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Deep Emerald Fintech Dark Design System — Color Tokens
// ============================================================================

val EmeraldBackground = Color(0xFF071917)      // Deep Forest / Emerald Black
val EmeraldSurface = Color(0xFF0E2926)         // Elevated Card & BottomBar Surface
val EmeraldContainer = Color(0xFF153834)       // Icon Badge & Secondary Container
val EmeraldMintAccent = Color(0xFF2CE6B8)      // Primary Accent / Active State / Progress Fill
val EmeraldSecondaryAccent = Color(0xFF1AA382) // Secondary Accent
val EmeraldPrimaryText = Color(0xFFF2FBF9)     // Primary Text / Hero Numbers
val EmeraldSecondaryText = Color(0xFF88ABA4)   // Secondary Text / Labels / Subtitles
val EmeraldOutline = Color(0xFF1D4742)         // 1dp Card Outline / Divider Stroke
val EmeraldTrackDark = Color(0xFF061412)       // Progress Bar Track
val EmeraldOnMint = Color(0xFF00382B)          // High-contrast dark ink on #2CE6B8 buttons

// SmartKrushi Dark Emerald Expense & Upload Palette
val ExpenseDarkBg = Color(0xFF041E19)          // Deep dark emerald screen background
val ExpenseCardSurface = Color(0xFF0B2E26)     // Card & dropdown surface
val ExpenseEmeraldAccent = Color(0xFF00E699)   // Vibrant emerald border & accent
val ExpenseTileUnselectedBg = Color(0xFF09241E) // Unselected activity tile background
val ExpenseTileBorder = Color(0xFF184A3E)      // Subtle tile & input border

// Semantic Status Colors (Deep Emerald Dark-calibrated)
val StatusSuccessBgDark = Color(0xFF153834)
val StatusSuccessTextDark = Color(0xFF2CE6B8)
val StatusSuccessBorderDark = Color(0xFF1D4742)

val StatusWarningBgDark = Color(0xFF332611)
val StatusWarningTextDark = Color(0xFFFCD34D)
val StatusWarningBorderDark = Color(0xFF5C431B)

val StatusErrorBgDark = Color(0xFF381619)
val StatusErrorTextDark = Color(0xFFFF8A8A)
val StatusErrorBorderDark = Color(0xFF6B262B)

val StatusInfoBgDark = Color(0xFF0E303D)
val StatusInfoTextDark = Color(0xFF67E8F9)
val StatusInfoBorderDark = Color(0xFF1A4F63)

// Light status aliases mapped to dark emerald semantic tokens so dark theme stays cohesive globally
val StatusSuccessBgLight = StatusSuccessBgDark
val StatusSuccessTextLight = StatusSuccessTextDark
val StatusSuccessBorderLight = StatusSuccessBorderDark

val StatusWarningBgLight = StatusWarningBgDark
val StatusWarningTextLight = StatusWarningTextDark
val StatusWarningBorderLight = StatusWarningBorderDark

val StatusErrorBgLight = StatusErrorBgDark
val StatusErrorTextLight = StatusErrorTextDark
val StatusErrorBorderLight = StatusErrorBorderDark

val StatusInfoBgLight = StatusInfoBgDark
val StatusInfoTextLight = StatusInfoTextDark
val StatusInfoBorderLight = StatusInfoBorderDark

// Bento / Module Tonal Icon Containers (Dark Emerald Calibrated)
val PastelAmberBgDark = Color(0xFF2E2414)
val PastelAmberIconDark = Color(0xFFFBBF24)

val PastelEmeraldBgDark = EmeraldContainer
val PastelEmeraldIconDark = EmeraldMintAccent

val PastelSkyBgDark = Color(0xFF103038)
val PastelSkyIconDark = Color(0xFF5EEAD4)

val PastelPurpleBgDark = Color(0xFF251E38)
val PastelPurpleIconDark = Color(0xFFC4B5FD)

val PastelOrangeBgDark = Color(0xFF302016)
val PastelOrangeIconDark = Color(0xFFFDBA74)

val PastelRoseBgDark = Color(0xFF361920)
val PastelRoseIconDark = Color(0xFFFDA4AF)

val PastelTealBgDark = EmeraldContainer
val PastelTealIconDark = EmeraldMintAccent

val PastelIndigoBgDark = Color(0xFF18293A)
val PastelIndigoIconDark = Color(0xFF93C5FD)

// Mapped Light Pastel Aliases (ensuring no bright pastel white/cream boxes appear in dark theme)
val PastelAmberBgLight = PastelAmberBgDark
val PastelAmberIconLight = PastelAmberIconDark

val PastelEmeraldBgLight = PastelEmeraldBgDark
val PastelEmeraldIconLight = PastelEmeraldIconDark

val PastelSkyBgLight = PastelSkyBgDark
val PastelSkyIconLight = PastelSkyIconDark

val PastelPurpleBgLight = PastelPurpleBgDark
val PastelPurpleIconLight = PastelPurpleIconDark

val PastelOrangeBgLight = PastelOrangeBgDark
val PastelOrangeIconLight = PastelOrangeIconDark

val PastelRoseBgLight = PastelRoseBgDark
val PastelRoseIconLight = PastelRoseIconDark

val PastelTealBgLight = PastelTealBgDark
val PastelTealIconLight = PastelTealIconDark

val PastelIndigoBgLight = PastelIndigoBgDark
val PastelIndigoIconLight = PastelIndigoIconDark

// Legacy Krushi palette aliases mapped to Deep Emerald Fintech Dark tokens for seamless compatibility
val Krushi50 = EmeraldPrimaryText
val Krushi100 = EmeraldMintAccent
val Krushi200 = Color(0xFF6FF0D0)
val Krushi500 = EmeraldMintAccent
val Krushi600 = EmeraldSecondaryAccent
val Krushi700 = EmeraldMintAccent
val Krushi800 = EmeraldContainer
val Krushi900 = EmeraldBackground

// Legacy Surfaces
val StoneBackgroundLight = EmeraldBackground
val StoneSurfaceLight = EmeraldSurface
val StoneSurfaceVariantLight = EmeraldContainer
val StoneBorderLight = EmeraldOutline
val StoneTextPrimaryLight = EmeraldPrimaryText
val StoneTextSecondaryLight = EmeraldSecondaryText

val StoneBackgroundDark = EmeraldBackground
val StoneSurfaceDark = EmeraldSurface
val StoneSurfaceVariantDark = EmeraldContainer
val StoneBorderDark = EmeraldOutline
val StoneTextPrimaryDark = EmeraldPrimaryText
val StoneTextSecondaryDark = EmeraldSecondaryText

val FarmGreenPrimaryLight = EmeraldMintAccent
val FarmGreenOnPrimaryLight = EmeraldOnMint
val FarmGreenContainerLight = EmeraldContainer
val FarmGreenOnContainerLight = EmeraldMintAccent

val FarmEarthBrownLight = EmeraldSecondaryAccent
val FarmEarthBrownOnLight = EmeraldOnMint
val FarmEarthBrownContainerLight = EmeraldContainer
val FarmEarthBrownOnContainerLight = EmeraldPrimaryText

val FarmGoldAccentLight = PastelAmberIconDark
val FarmGoldContainerLight = PastelAmberBgDark
val FarmGoldOnContainerLight = PastelAmberIconDark

val FarmBackgroundLight = EmeraldBackground
val FarmOnBackgroundLight = EmeraldPrimaryText
val FarmSurfaceLight = EmeraldSurface
val FarmOnSurfaceLight = EmeraldPrimaryText
val FarmSurfaceVariantLight = EmeraldContainer
val FarmOnSurfaceVariantLight = EmeraldSecondaryText
val FarmOutlineLight = EmeraldOutline

val FarmGreenPrimaryDark = EmeraldMintAccent
val FarmGreenOnPrimaryDark = EmeraldOnMint
val FarmGreenContainerDark = EmeraldContainer
val FarmGreenOnContainerDark = EmeraldMintAccent

val FarmEarthBrownDark = EmeraldSecondaryAccent
val FarmEarthBrownOnDark = EmeraldOnMint
val FarmEarthBrownContainerDark = EmeraldContainer
val FarmEarthBrownOnContainerDark = EmeraldPrimaryText

val FarmGoldAccentDark = PastelAmberIconDark
val FarmGoldContainerDark = PastelAmberBgDark
val FarmGoldOnContainerDark = PastelAmberIconDark

val FarmBackgroundDark = EmeraldBackground
val FarmOnBackgroundDark = EmeraldPrimaryText
val FarmSurfaceDark = EmeraldSurface
val FarmOnSurfaceDark = EmeraldPrimaryText
val FarmSurfaceVariantDark = EmeraldContainer
val FarmOnSurfaceVariantDark = EmeraldSecondaryText
val FarmOutlineDark = EmeraldOutline

// Utility Functional Colors
val FarmSuccessGreen = EmeraldMintAccent
val FarmErrorRed = StatusErrorTextDark
val FarmAlertAmber = PastelAmberIconDark
val FarmInfoBlue = StatusInfoTextDark