package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// SICS Contemporary Premium Cooperative Fintech Palette
// Light Mode: Crisp Pearl-Mist canvas + Snow-White elevated cards + high-contrast
// distinct identities for Primary / Secondary / Success / Warning / Danger.
// Dark Mode: Obsidian Lagoon + Luminous Mint Teal + Champagne Gold + Sapphire.
// =========================================================================

// --- Light Mode Palette (Redesigned: Premium, Futuristic, High-Contrast) ---
val EmeraldPrimary = Color(0xFF0A6B62)             // Crisp Deep Teal-Emerald (Primary Button)
val OnEmeraldPrimary = Color(0xFFFFFFFF)
val EmeraldPrimaryContainer = Color(0xFFD0F0EB)    // Clear Seafoam Tint
val OnEmeraldPrimaryContainer = Color(0xFF04342F)

val GoldSecondary = Color(0xFFB47812)              // Rich Burnished Amber-Gold (Secondary/Highlight)
val OnGoldSecondary = Color(0xFFFFFFFF)
val GoldSecondaryContainer = Color(0xFFFEF0CF)     // Luminous Cream Gold
val OnGoldSecondaryContainer = Color(0xFF3E2600)

val JadeTertiary = Color(0xFF1558B0)               // Distinct Royal Sapphire (Info / Investments)
val OnJadeTertiary = Color(0xFFFFFFFF)
val JadeTertiaryContainer = Color(0xFFD8E9FF)
val OnJadeTertiaryContainer = Color(0xFF072B5E)

// Semantic Status & Button Colors (Light Mode)
val SuccessGreenLight = Color(0xFF0F7A4D)          // Crisp Forest Emerald (Success Button/Badge)
val OnSuccessLight = Color(0xFFFFFFFF)
val SuccessContainerLight = Color(0xFFD4F4E5)
val OnSuccessContainerLight = Color(0xFF053821)

val ExpenseCrimson = Color(0xFFC62839)             // Vivid Ruby Crimson (Danger Button/Expense)
val OnExpenseLight = Color(0xFFFFFFFF)
val ExpenseContainer = Color(0xFFFDE3E6)
val OnExpenseContainer = Color(0xFF520812)

val SlateWarning = Color(0xFFC26408)               // Crisp Amber Ochre (Warning Button/Alert)
val OnWarningLight = Color(0xFFFFFFFF)
val SlateWarningContainer = Color(0xFFFFEBD1)
val OnWarningContainerLight = Color(0xFF472100)

val WhatsAppGreenLight = Color(0xFF0E7C5B)         // High-contrast WhatsApp green on light surface
val WhatsAppGreenDark = Color(0xFF25D366)          // Vibrant legible WhatsApp green on dark surface
val WhatsAppOnGreenDark = Color(0xFF052412)

// Light Mode Surfaces & Crisp Structural Borders
val IvoryBackground = Color(0xFFEDF2F7)            // Refined Cool Pearl-Mist Canvas
val OnIvoryBackground = Color(0xFF0F1B24)          // Deep Slate-Ink (high contrast)
val IvorySurface = Color(0xFFEDF2F7)
val SurfaceCardWhite = Color(0xFFFFFFFF)           // Crisp Elevated Snow-White Card
val SurfaceContainerLow = Color(0xFFE5ECF3)        // Distinct Soft Steel Pill/Input Surface
val SurfaceContainerHigh = Color(0xFFD8E2EC)       // Distinct Track/Chip Surface
val OutlineSubtle = Color(0xFFC5D3E0)              // Clear Visible Card Hairline
val OutlineDefault = Color(0xFF6B7F92)             // Crisp Control Border
val OnSurfaceVariantText = Color(0xFF415466)       // Readable Slate Subtitle

// --- Hero Gradient & Chart Accents ---
val HeroObsidianStart = Color(0xFF072128)
val HeroObsidianMid = Color(0xFF0C3A42)
val HeroObsidianEnd = Color(0xFF0E5C53)
val HeroChampagne = Color(0xFFF0C969)
val HeroMintMuted = Color(0xFF4EE0BE)
val HeroRoseMuted = Color(0xFFF47B86)
val HeroAmberMuted = Color(0xFFF5B642)
val HeroSapphire = Color(0xFF5FB0F5)
val HeroViolet = Color(0xFFA28DF5)

// --- Ranking Podium Luxury Metals ---
val PodiumGoldBright = Color(0xFFF3C64E)
val PodiumGoldDeep = Color(0xFFBA8418)
val PodiumGoldBgLight = Color(0xFFFFF8E5)
val PodiumGoldBgDark = Color(0xFF2B2210)
val PodiumSilverBright = Color(0xFFCFD8E3)
val PodiumSilverDeep = Color(0xFF7B8C9E)
val PodiumBronzeBright = Color(0xFFE3A171)
val PodiumBronzeDeep = Color(0xFFA15C2F)

// --- Dark Theme Palette (Obsidian Lagoon - Default Auto Dark) ---
val DarkEmeraldPrimary = Color(0xFF4ED4BC)         // Luminous Mint Teal
val OnDarkEmeraldPrimary = Color(0xFF042B24)
val DarkEmeraldPrimaryContainer = Color(0xFF10423B)
val OnDarkEmeraldPrimaryContainer = Color(0xFFC7F7EE)

val DarkGoldSecondary = Color(0xFFEBC86D)          // Luminous Champagne Gold
val OnDarkGoldSecondary = Color(0xFF332304)
val DarkGoldSecondaryContainer = Color(0xFF443312)
val OnDarkGoldSecondaryContainer = Color(0xFFFBEBC2)

val DarkSapphireTertiary = Color(0xFF6FB8F5)       // Luminous Sapphire Blue
val OnDarkSapphireTertiary = Color(0xFF052845)
val DarkSapphireContainer = Color(0xFF113554)
val OnDarkSapphireContainer = Color(0xFFD2E9FD)

val DarkSuccessGreen = Color(0xFF4CE09B)
val OnDarkSuccess = Color(0xFF052D19)
val DarkSuccessContainer = Color(0xFF113C27)
val OnDarkSuccessContainer = Color(0xFFC6F7DD)

val DarkWarningAmber = Color(0xFFF7B955)
val OnDarkWarning = Color(0xFF3A2200)
val DarkWarningContainer = Color(0xFF47300C)
val OnDarkWarningContainer = Color(0xFFFFE5B8)

val DarkExpenseCoral = Color(0xFFF47F89)
val OnDarkExpense = Color(0xFF40070E)
val DarkExpenseContainer = Color(0xFF4A1B21)
val OnDarkExpenseContainer = Color(0xFFFFD8DB)

val DarkBackground = Color(0xFF091115)             // Deep Midnight Slate
val OnDarkBackground = Color(0xFFEAF1F3)
val DarkSurfaceCard = Color(0xFF111C21)            // Elevated Obsidian Card
val DarkSurfaceContainerHigh = Color(0xFF192830)
val DarkOutlineSubtle = Color(0xFF283B44)
val DarkOutlineDefault = Color(0xFF49626E)
val DarkOnSurfaceVariant = Color(0xFF9EB4BC)

// Liquid Glass Navigation Tokens
val GlassLightSurface = Color(0xEBF7FAFC)
val GlassLightBorder = Color(0xD9C8D6E3)
val GlassDarkSurface = Color(0xD6111D23)
val GlassDarkBorder = Color(0x42FFFFFF)
