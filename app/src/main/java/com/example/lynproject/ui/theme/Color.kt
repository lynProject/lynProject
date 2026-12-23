package com.example.lynproject.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.lynproject.data.SongStatus

// Two palettes: "Midnight Lavender" (dark) and "Soft Lavender" (light).
// Screens use them through MaterialTheme.colorScheme (see Theme.kt). The few colours Material 3
// has no slot for (status colours, muted text) are in AppColors, read with LocalAppColors.current.

// ---------- Dark: Midnight Lavender ----------
val DarkBackground = Color(0xFF100E18)
val DarkSurface = Color(0xFF191522)
val DarkCard = Color(0xFF241E30)
val DarkElevated = Color(0xFF2D263A)
val DarkPrimary = Color(0xFFB9A0F8)       // main buttons
val DarkHighlight = Color(0xFFD0BFFA)     // text on tinted backgrounds, secondary buttons
val DarkDeep = Color(0xFF785BB4)          // secondary button borders (a touch lighter than #7055A8 for 3:1)
val DarkTint = Color(0xFF342B47)          // subtle tinted backgrounds and card borders
val DarkOnPrimary = Color(0xFF21182E)     // dark text on the lavender buttons
val DarkTextPrimary = Color(0xFFF5F2FA)
val DarkTextSecondary = Color(0xFFD3CCDD)   // brighter than #C5BDCF so second lines don't fade
val DarkTextMuted = Color(0xFFA49AAF)
val DarkSuccess = Color(0xFF72C9A5)
val DarkWarning = Color(0xFFE9B86C)
val DarkError = Color(0xFFE58B96)
val DarkStatusPracticing = Color(0xFF93AAE6) // muted blue

// ---------- Light: Soft Lavender ----------
val LightBackground = Color(0xFFF7F5FB)
val LightSurface = Color(0xFFFFFFFF)
val LightCard = Color(0xFFF0ECF7)
val LightElevated = Color(0xFFE8E2F1)
val LightPrimary = Color(0xFF7358A6)      // main buttons (one step darker than #8062B8 so lavender text on cards passes 4.5:1)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightHighlight = Color(0xFF5E4396)    // lavender text that stays readable on white
val LightTint = Color(0xFFE6DDF7)         // subtle tinted backgrounds
val LightDeep = Color(0xFF957CC8)         // secondary button borders (3:1 against the card)
val LightBorder = Color(0xFFDAD3E3)       // card borders, so cards stand out from the page
val LightTextPrimary = Color(0xFF292333)
val LightTextSecondary = Color(0xFF524B5F)  // darker than #625B70 for the same reason
val LightTextMuted = Color(0xFF7A7287)
// Status and semantic colours are darker in light mode so they keep enough contrast on white
val LightSuccess = Color(0xFF276B50)
val LightWarning = Color(0xFF855610)
val LightError = Color(0xFFAD3F4C)
val LightStatusPracticing = Color(0xFF425E9E)

/** Colours Material 3 has no slot for. */
@Immutable
data class AppColors(
    val statusLearning: Color,   // muted amber
    val statusPracticing: Color, // muted blue
    val statusReady: Color,      // muted sage green
    val mutedText: Color         // disabled and least important text only
)

val DarkAppColors = AppColors(DarkWarning, DarkStatusPracticing, DarkSuccess, DarkTextMuted)
val LightAppColors = AppColors(LightWarning, LightStatusPracticing, LightSuccess, LightTextMuted)

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

/** One colour per song status, so the three chips are easy to tell apart and none looks like a button. */
@Composable
@ReadOnlyComposable
fun statusColor(status: SongStatus): Color {
    val colors = LocalAppColors.current
    return when (status) {
        SongStatus.LEARNING -> colors.statusLearning
        SongStatus.PRACTICING -> colors.statusPracticing
        SongStatus.READY -> colors.statusReady
    }
}
