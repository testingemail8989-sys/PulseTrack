package com.pulsetrack.app.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemeMode(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean
) {
    SOFT_DAYLIGHT(
        id = "soft_daylight",
        displayName = "Soft Daylight",
        subtitle = "Gentle off-white with slate & sage",
        isDark = false
    ),
    WARM_PAPER(
        id = "warm_paper",
        displayName = "Warm Paper",
        subtitle = "Eye-care cream with soft terracotta",
        isDark = false
    ),
    MIDNIGHT_CALM(
        id = "midnight_calm",
        displayName = "Midnight Calm",
        subtitle = "Muted charcoal with lavender & mint",
        isDark = true
    ),
    SAGE_FOREST(
        id = "sage_forest",
        displayName = "Sage Forest",
        subtitle = "Deep moss with soft eucalyptus",
        isDark = true
    ),
    OCEAN_DUSK(
        id = "ocean_dusk",
        displayName = "Ocean Dusk",
        subtitle = "Calm navy with seafoam & coral",
        isDark = true
    );

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: SOFT_DAYLIGHT
    }
}

data class PulsePalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceVariant: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val screenAccent: Color,
    val screenAccentSoft: Color,
    val networkAccent: Color,
    val networkAccentSoft: Color,
    val uploadAccent: Color,
    val downloadAccent: Color,
    val idleBlock: Color,
    val divider: Color,
    val warningSoft: Color,
    val warningText: Color,
    val widgetBgHex: Int,
    val widgetCardHex: Int,
    val widgetTextHex: Int,
    val widgetSubtextHex: Int,
    val widgetAccentHex: Int,
    val widgetSecondAccentHex: Int
)

fun paletteFor(mode: ThemeMode): PulsePalette = when (mode) {
    ThemeMode.SOFT_DAYLIGHT -> PulsePalette(
        background = Color(0xFFF4F6FA),
        surface = Color(0xFFFAFBFD),
        surfaceElevated = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE9EEF5),
        textPrimary = Color(0xFF1F2937),
        textSecondary = Color(0xFF4B5563),
        textMuted = Color(0xFF7B8594),
        screenAccent = Color(0xFF5A6AD8),
        screenAccentSoft = Color(0xFFE7EAFA),
        networkAccent = Color(0xFF3A9679),
        networkAccentSoft = Color(0xFFE1F3EC),
        uploadAccent = Color(0xFFC97B53),
        downloadAccent = Color(0xFF3A9679),
        idleBlock = Color(0xFFDDE3EC),
        divider = Color(0xFFE2E8F0),
        warningSoft = Color(0xFFFAF0E1),
        warningText = Color(0xFF8C5A2B),
        widgetBgHex = 0xFFF6F8FC.toInt(),
        widgetCardHex = 0xFFE9EEF6.toInt(),
        widgetTextHex = 0xFF1F2937.toInt(),
        widgetSubtextHex = 0xFF5B6575.toInt(),
        widgetAccentHex = 0xFF5A6AD8.toInt(),
        widgetSecondAccentHex = 0xFF3A9679.toInt()
    )

    ThemeMode.WARM_PAPER -> PulsePalette(
        background = Color(0xFFF5EFE6),
        surface = Color(0xFFFAF6F0),
        surfaceElevated = Color(0xFFFFFCF7),
        surfaceVariant = Color(0xFFEBE2D5),
        textPrimary = Color(0xFF2D251E),
        textSecondary = Color(0xFF5C4F44),
        textMuted = Color(0xFF88796B),
        screenAccent = Color(0xFFB5694D),
        screenAccentSoft = Color(0xFFF3E3DA),
        networkAccent = Color(0xFF547E65),
        networkAccentSoft = Color(0xFFE2EDE6),
        uploadAccent = Color(0xFFB5694D),
        downloadAccent = Color(0xFF547E65),
        idleBlock = Color(0xFFE2D7C7),
        divider = Color(0xFFE5DACB),
        warningSoft = Color(0xFFF4E6D0),
        warningText = Color(0xFF7E522B),
        widgetBgHex = 0xFFF5EFE6.toInt(),
        widgetCardHex = 0xFFEBE2D5.toInt(),
        widgetTextHex = 0xFF2D251E.toInt(),
        widgetSubtextHex = 0xFF6B5D51.toInt(),
        widgetAccentHex = 0xFFB5694D.toInt(),
        widgetSecondAccentHex = 0xFF547E65.toInt()
    )

    ThemeMode.MIDNIGHT_CALM -> PulsePalette(
        background = Color(0xFF131720),
        surface = Color(0xFF1A202C),
        surfaceElevated = Color(0xFF222A3A),
        surfaceVariant = Color(0xFF252E3F),
        textPrimary = Color(0xFFE3E8F2),
        textSecondary = Color(0xFFA9B4C7),
        textMuted = Color(0xFF768299),
        screenAccent = Color(0xFF8FA6F9),
        screenAccentSoft = Color(0xFF252D47),
        networkAccent = Color(0xFF73CBA6),
        networkAccentSoft = Color(0xFF1D352E),
        uploadAccent = Color(0xFFE3A17B),
        downloadAccent = Color(0xFF73CBA6),
        idleBlock = Color(0xFF2A3242),
        divider = Color(0xFF283142),
        warningSoft = Color(0xFF332B22),
        warningText = Color(0xFFE0B482),
        widgetBgHex = 0xFF171D28.toInt(),
        widgetCardHex = 0xFF222A3A.toInt(),
        widgetTextHex = 0xFFE3E8F2.toInt(),
        widgetSubtextHex = 0xFFA2AEC2.toInt(),
        widgetAccentHex = 0xFF8FA6F9.toInt(),
        widgetSecondAccentHex = 0xFF73CBA6.toInt()
    )

    ThemeMode.SAGE_FOREST -> PulsePalette(
        background = Color(0xFF111A18),
        surface = Color(0xFF182421),
        surfaceElevated = Color(0xFF202F2B),
        surfaceVariant = Color(0xFF243530),
        textPrimary = Color(0xFFDFEAE4),
        textSecondary = Color(0xFFA4BCB2),
        textMuted = Color(0xFF6F887E),
        screenAccent = Color(0xFFD6BE8F),
        screenAccentSoft = Color(0xFF312E22),
        networkAccent = Color(0xFF7BC8A6),
        networkAccentSoft = Color(0xFF1B362C),
        uploadAccent = Color(0xFFD6BE8F),
        downloadAccent = Color(0xFF7BC8A6),
        idleBlock = Color(0xFF283833),
        divider = Color(0xFF263631),
        warningSoft = Color(0xFF312B20),
        warningText = Color(0xFFD6BE8F),
        widgetBgHex = 0xFF16211E.toInt(),
        widgetCardHex = 0xFF202F2B.toInt(),
        widgetTextHex = 0xFFDFEAE4.toInt(),
        widgetSubtextHex = 0xFF9DB5AB.toInt(),
        widgetAccentHex = 0xFFD6BE8F.toInt(),
        widgetSecondAccentHex = 0xFF7BC8A6.toInt()
    )

    ThemeMode.OCEAN_DUSK -> PulsePalette(
        background = Color(0xFF0F1824),
        surface = Color(0xFF162232),
        surfaceElevated = Color(0xFF1D2C40),
        surfaceVariant = Color(0xFF22334A),
        textPrimary = Color(0xFFE0EAF4),
        textSecondary = Color(0xFFA4B8CC),
        textMuted = Color(0xFF70859C),
        screenAccent = Color(0xFF72C6D6),
        screenAccentSoft = Color(0xFF1B333D),
        networkAccent = Color(0xFF7FCFA8),
        networkAccentSoft = Color(0xFF1C352E),
        uploadAccent = Color(0xFFE29B8E),
        downloadAccent = Color(0xFF72C6D6),
        idleBlock = Color(0xFF25354B),
        divider = Color(0xFF223146),
        warningSoft = Color(0xFF332828),
        warningText = Color(0xFFE29B8E),
        widgetBgHex = 0xFF142030.toInt(),
        widgetCardHex = 0xFF1D2C40.toInt(),
        widgetTextHex = 0xFFE0EAF4.toInt(),
        widgetSubtextHex = 0xFF9EB3C7.toInt(),
        widgetAccentHex = 0xFF72C6D6.toInt(),
        widgetSecondAccentHex = 0xFF7FCFA8.toInt()
    )
}
