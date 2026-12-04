package org.lerchenflo.schneaggchatv3mp.settings.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.ShieldMoon
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.anna_theme
import schneaggchatv3mp.composeapp.generated.resources.dark_theme
import schneaggchatv3mp.composeapp.generated.resources.flos_theme
import schneaggchatv3mp.composeapp.generated.resources.light_theme
import schneaggchatv3mp.composeapp.generated.resources.neon_pulse_theme
import schneaggchatv3mp.composeapp.generated.resources.system_theme
import schneaggchatv3mp.composeapp.generated.resources.terracotta_dark_theme
import schneaggchatv3mp.composeapp.generated.resources.terracotta_theme
import schneaggchatv3mp.composeapp.generated.resources.variant1
import schneaggchatv3mp.composeapp.generated.resources.variant2

enum class ThemeSetting {
    SYSTEM,     // Follow system setting
    LIGHT,      // Always light
    DARK,       // Always dark
    VARIANT1,   // dark Variant 1
    VARIANT2,   // dark Variant 1
    NEONPULSE,  // dark Neon Colors
    ANNATHEME,  // Anna Theme from SchneaggchatV2
    FLOSTHEME,  // Flos Theme - dark blue + white
    TERRACOTTA_LIGHT, // Terracotta (light) - original Claude colors. New entries go at the end: the ordinal is stored
    TERRACOTTA_DARK; // Terracotta (dark) - same Claude colors on a dark background
    //PHTHEME;    // Anderes Theme ganz sicher ned klaut
    fun toUiText(): UiText = when (this) {
        SYSTEM -> UiText.StringResourceText(Res.string.system_theme)
        LIGHT -> UiText.StringResourceText(Res.string.light_theme)
        DARK   -> UiText.StringResourceText(Res.string.dark_theme)
        VARIANT1   -> UiText.StringResourceText(Res.string.variant1)
        VARIANT2   -> UiText.StringResourceText(Res.string.variant2)
        NEONPULSE   -> UiText.StringResourceText(Res.string.neon_pulse_theme)
        ANNATHEME   -> UiText.StringResourceText(Res.string.anna_theme)
        FLOSTHEME   -> UiText.StringResourceText(Res.string.flos_theme)
        TERRACOTTA_LIGHT  -> UiText.StringResourceText(Res.string.terracotta_theme)
        TERRACOTTA_DARK -> UiText.StringResourceText(Res.string.terracotta_dark_theme)
        //PHTHEME -> UiText.StringResourceText(Res.string.ph_theme)
    }
    fun getIcon(): ImageVector = when (this) {
        SYSTEM -> Icons.Default.Contrast
        LIGHT -> Icons.Default.LightMode
        DARK   -> Icons.Default.DarkMode
        VARIANT1 -> Icons.Default.ShieldMoon
        VARIANT2 -> Icons.Default.Lightbulb
        NEONPULSE -> Icons.Default.ElectricBolt
        ANNATHEME -> Icons.Default.Favorite
        FLOSTHEME -> Icons.Default.WaterDrop
        TERRACOTTA_LIGHT -> Icons.Default.AutoAwesome
        TERRACOTTA_DARK -> Icons.Default.AutoAwesome
        //PHTHEME -> Icons.Default.Male
    }
}