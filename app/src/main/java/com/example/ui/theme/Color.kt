package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemePalette(
    val arabicName: String,
    val darkPrimary: Color,
    val darkSecondary: Color,
    val darkBg: Color,
    val darkCard: Color,
    val darkCardLow: Color,
    val darkCardHigh: Color,
    val darkBorder: Color,
    val darkContainer: Color,
    val lightPrimary: Color,
    val lightContainer: Color
) {
    VIOLET(
        arabicName = "بنفسجي",
        darkPrimary = Color(0xFF8A4FFF),
        darkSecondary = Color(0xFF9D6BFF),
        darkBg = Color(0xFF0D0814),
        darkCard = Color(0xFF1A1026),
        darkCardLow = Color(0xFF140C1E),
        darkCardHigh = Color(0xFF231634),
        darkBorder = Color(0xFF34214E),
        darkContainer = Color(0xFF2C194A),
        lightPrimary = Color(0xFF7032E8),
        lightContainer = Color(0xFFECE2FF)
    ),
    EMERALD(
        arabicName = "أخضر",
        darkPrimary = Color(0xFF10B981),
        darkSecondary = Color(0xFF34D399),
        darkBg = Color(0xFF061310),
        darkCard = Color(0xFF0E211C),
        darkCardLow = Color(0xFF0A1915),
        darkCardHigh = Color(0xFF153029),
        darkBorder = Color(0xFF1E4439),
        darkContainer = Color(0xFF103B2F),
        lightPrimary = Color(0xFF0A855C),
        lightContainer = Color(0xFFD5F5E9)
    ),
    BLUE(
        arabicName = "أزرق",
        darkPrimary = Color(0xFF3B82F6),
        darkSecondary = Color(0xFF60A5FA),
        darkBg = Color(0xFF070D19),
        darkCard = Color(0xFF101A2E),
        darkCardLow = Color(0xFF0C1424),
        darkCardHigh = Color(0xFF182642),
        darkBorder = Color(0xFF22365E),
        darkContainer = Color(0xFF162C54),
        lightPrimary = Color(0xFF2160D6),
        lightContainer = Color(0xFFDDEAFF)
    ),
    GOLD(
        arabicName = "ذهبي",
        darkPrimary = Color(0xFFD4A13B),
        darkSecondary = Color(0xFFF0C665),
        darkBg = Color(0xFF120E06),
        darkCard = Color(0xFF211A0D),
        darkCardLow = Color(0xFF191309),
        darkCardHigh = Color(0xFF2E2412),
        darkBorder = Color(0xFF47371B),
        darkContainer = Color(0xFF3E2F11),
        lightPrimary = Color(0xFFA87815),
        lightContainer = Color(0xFFFAEEC9)
    ),
    PINK(
        arabicName = "وردي",
        darkPrimary = Color(0xFFEC4899),
        darkSecondary = Color(0xFFF472B6),
        darkBg = Color(0xFF140710),
        darkCard = Color(0xFF24101D),
        darkCardLow = Color(0xFF1C0C16),
        darkCardHigh = Color(0xFF33172A),
        darkBorder = Color(0xFF4B213D),
        darkContainer = Color(0xFF441734),
        lightPrimary = Color(0xFFC72676),
        lightContainer = Color(0xFFFCE0EF)
    ),
    RED(
        arabicName = "أحمر",
        darkPrimary = Color(0xFFEF4444),
        darkSecondary = Color(0xFFF87171),
        darkBg = Color(0xFF140708),
        darkCard = Color(0xFF241012),
        darkCardLow = Color(0xFF1C0B0D),
        darkCardHigh = Color(0xFF33171A),
        darkBorder = Color(0xFF4D2126),
        darkContainer = Color(0xFF46181C),
        lightPrimary = Color(0xFFC82828),
        lightContainer = Color(0xFFFDE2E2)
    )
}

// Legacy named tokens kept for smooth cross-file usage
val ObsidianBg = Color(0xFF0D0814)
val CardViolet = Color(0xFF1A1026)
val VioletAccent = Color(0xFF8A4FFF)
val VioletGlow = Color(0xFF9D6BFF)
val TextWhite = Color(0xFFF6F2FF)
val TextLavenderMuted = Color(0xFFB3A3CC)
val RoseDanger = Color(0xFFFF6B8A)
val RoseDangerLight = Color(0xFFD6365A)
val RoseContainerDark = Color(0xFF3D1422)
val RoseContainerLight = Color(0xFFFEE7EC)
val HeroScrimStart = Color(0xE00D0814)
val HeroScrimEnd = Color(0x380D0814)
