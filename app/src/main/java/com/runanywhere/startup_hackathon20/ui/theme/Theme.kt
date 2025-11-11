package com.runanywhere.startup_hackathon20.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// AURA Golden Color Scheme - PRD Section 17.1
// This is a dark-only theme with golden accents
private val AuraColorScheme = darkColorScheme(
    // Primary Colors (Golden)
    primary = GoldAuraLight,              // #FFD86B - Primary accent
    onPrimary = TextOnGold,               // #070707 - Text on golden backgrounds
    primaryContainer = DeepGold,          // #D4AF37 - Primary container
    onPrimaryContainer = OffWhite,        // #FAFAFA - Text on primary container

    // Secondary Colors (Golden variants)
    secondary = DeepGold,                 // #D4AF37 - Secondary accent
    onSecondary = TextOnGold,             // #070707 - Text on secondary
    secondaryContainer = BurnishedGold,   // #B8860B - Secondary container
    onSecondaryContainer = OffWhite,      // #FAFAFA - Text on secondary container

    // Tertiary Colors (Muted golden)
    tertiary = MutedGold,                 // #A0824A - Tertiary accent
    onTertiary = OffWhite,                // #FAFAFA - Text on tertiary
    tertiaryContainer = DarkGold,         // #8B6914 - Tertiary container
    onTertiaryContainer = OffWhite,       // #FAFAFA - Text on tertiary container

    // Error Colors (Dark golden)
    error = DarkGold,                     // #8B6914 - Error color
    onError = OffWhite,                   // #FAFAFA - Text on error
    errorContainer = DarkGold,            // #8B6914 - Error container
    onErrorContainer = OffWhite,          // #FAFAFA - Text on error container

    // Background Colors (Jet black and charcoal)
    background = JetBlack,                // #070707 - Main background
    onBackground = OffWhite,              // #FAFAFA - Text on background

    // Surface Colors (Charcoal variations)
    surface = Charcoal,                   // #0F0F0F - Surface color
    onSurface = OffWhite,                 // #FAFAFA - Text on surface
    surfaceVariant = CharcoalGlass,       // #0F0F0F with 60% opacity - Glass surfaces
    onSurfaceVariant = TextMuted,         // #A0A0A0 - Muted text

    // Outline and other colors
    outline = GlassBorder,                // Glass border color
    outlineVariant = MutedGold,           // Muted golden outline
    scrim = JetBlack,                     // Scrim color

    // Inverse colors
    inverseSurface = OffWhite,            // Inverse surface
    inverseOnSurface = JetBlack,          // Inverse text
    inversePrimary = DarkGold,            // Inverse primary

    // Surface tints
    surfaceTint = GoldAuraLight,          // Surface tint (golden)
)

@Composable
fun Startup_hackathon20Theme(
    darkTheme: Boolean = true,  // AURA is dark-only theme (PRD requirement)
    dynamicColor: Boolean = false,  // Disable dynamic color for consistent branding
    content: @Composable () -> Unit
) {
    // AURA uses only the dark golden color scheme
    val colorScheme = AuraColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}