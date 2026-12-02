package com.example.choghadiya.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** App-specific colour roles used by every screen (light and dark variants below). */
@Immutable
data class AppPalette(
    val isDark: Boolean,
    /** Top app bar. */
    val header: Color,
    val onHeader: Color,
    /** Olive "< date >" bar. */
    val dateBar: Color,
    val dateBarDivider: Color,
    /** Orange weekday tab strip. */
    val bar: Color,
    val tabSelected: Color,
    val tabText: Color,
    val background: Color,
    val surface: Color,
    /** Choghadiya list rows and the "now" banner cells. */
    val rowBackground: Color,
    val currentRow: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    /** "Sunrise - 07:02" / "Sunset - 17:20" text. */
    val sunText: Color,
    /** Amrit (best). */
    val best: Color,
    /** Shubh / Labh (good, gain). */
    val good: Color,
    val neutral: Color,
    val bad: Color,
    val onBadge: Color,
    val warning: Color,
    val rahu: Color,
    val fab: Color
)

val LightPalette = AppPalette(
    isDark = false,
    header = Color(0xFFB48030),
    onHeader = Color(0xFFFFFFFF),
    dateBar = Color(0xFF8A861F),
    dateBarDivider = Color(0xFF6E6A12),
    bar = Color(0xFFD89228),
    tabSelected = Color(0xFFFFFFFF),
    tabText = Color(0xFFFFE7C4),
    background = Color(0xFFF6DE92),
    surface = Color(0xFFFCF0C4),
    rowBackground = Color(0xFFF8E5A4),
    currentRow = Color(0xFFFFD878),
    border = Color(0xFFCBA458),
    textPrimary = Color(0xFF5A2E08),
    textSecondary = Color(0xFF7D552A),
    accent = Color(0xFF9C5418),
    sunText = Color(0xFFD0531C),
    best = Color(0xFF417A1E),
    good = Color(0xFF7D8E22),
    neutral = Color(0xFF4A4A4A),
    bad = Color(0xFFC92A2A),
    onBadge = Color(0xFFFFFFFF),
    warning = Color(0xFFC62828),
    rahu = Color(0xFF283593),
    fab = Color(0xFFC48B2B)
)

val DarkPalette = AppPalette(
    isDark = true,
    header = Color(0xFF3E2614),
    onHeader = Color(0xFFFFF3E0),
    dateBar = Color(0xFF555214),
    dateBarDivider = Color(0xFF3B390C),
    bar = Color(0xFF7A4414),
    tabSelected = Color(0xFFFFFFFF),
    tabText = Color(0xFFE9C9A0),
    background = Color(0xFF16100B),
    surface = Color(0xFF211811),
    rowBackground = Color(0xFF1E160F),
    currentRow = Color(0xFF4A3214),
    border = Color(0xFF4A3622),
    textPrimary = Color(0xFFF5EAD7),
    textSecondary = Color(0xFFBFA98D),
    accent = Color(0xFFF0A350),
    sunText = Color(0xFFFF9A5C),
    best = Color(0xFF3F8A22),
    good = Color(0xFF7F8F25),
    neutral = Color(0xFF5F6B70),
    bad = Color(0xFFD03A3A),
    onBadge = Color(0xFFFFFFFF),
    warning = Color(0xFFFF8A80),
    rahu = Color(0xFF5C6BC0),
    fab = Color(0xFFE0652B)
)

// Colour themes. Badge colours (best/good/neutral/bad) stay the same in every theme so the
// meaning of a Choghadiya never changes; only the frame colours change.

val RedPalette = LightPalette.copy(
    header = Color(0xFFA31F1F),
    dateBar = Color(0xFF7E1A1A),
    dateBarDivider = Color(0xFF5E1010),
    bar = Color(0xFFD9473F),
    tabText = Color(0xFFFFE0DC),
    background = Color(0xFFFCEAE6),
    surface = Color(0xFFFFF6F4),
    rowBackground = Color(0xFFFDEDEA),
    currentRow = Color(0xFFFFD0C8),
    border = Color(0xFFE3A9A1),
    textPrimary = Color(0xFF4A1212),
    textSecondary = Color(0xFF8A4F4A),
    accent = Color(0xFFB71C1C),
    sunText = Color(0xFFC62828),
    fab = Color(0xFFB71C1C)
)

val GreenPalette = LightPalette.copy(
    header = Color(0xFF2E6B30),
    dateBar = Color(0xFF3F5F1A),
    dateBarDivider = Color(0xFF2C4510),
    bar = Color(0xFF4C9A4F),
    tabText = Color(0xFFE2F3DA),
    background = Color(0xFFEDF5E5),
    surface = Color(0xFFF7FBF3),
    rowBackground = Color(0xFFF0F7E9),
    currentRow = Color(0xFFD5EBC4),
    border = Color(0xFFA9C99A),
    textPrimary = Color(0xFF1E3A14),
    textSecondary = Color(0xFF52704A),
    accent = Color(0xFF2E7D32),
    sunText = Color(0xFF33691E),
    fab = Color(0xFF2E7D32)
)

val BluePalette = LightPalette.copy(
    header = Color(0xFF1F4E8C),
    dateBar = Color(0xFF234873),
    dateBarDivider = Color(0xFF173253),
    bar = Color(0xFF3B78C9),
    tabText = Color(0xFFDDE9F8),
    background = Color(0xFFE9F0FA),
    surface = Color(0xFFF5F8FD),
    rowBackground = Color(0xFFEDF3FC),
    currentRow = Color(0xFFCFE0F7),
    border = Color(0xFFA8C0E0),
    textPrimary = Color(0xFF14284A),
    textSecondary = Color(0xFF4E6385),
    accent = Color(0xFF1E5AA8),
    sunText = Color(0xFF1565C0),
    rahu = Color(0xFF1A237E),
    fab = Color(0xFF1E5AA8)
)
