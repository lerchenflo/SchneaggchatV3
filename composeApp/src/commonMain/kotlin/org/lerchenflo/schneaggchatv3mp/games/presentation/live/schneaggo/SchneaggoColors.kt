package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoColor
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_orange
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_pink
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_purple
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_teal
import schneaggchatv3mp.composeapp.generated.resources.Res

// The cards look the same in every theme: players talk about "the pink one". Two are bright and two are dark,
// so they differ without seeing colors too.

private val LIGHT_INK = Color(0xFFFFFFFF)
private val DARK_INK = Color(0xFF1D1A22)

internal val blackCardColor = Color(0xFF2A2631)
internal val onBlackCardColor = LIGHT_INK

internal val SchneaggoColor.cardColor: Color
    get() = when (this) {
        SchneaggoColor.ORANGE -> Color(0xFFF6A02D)
        SchneaggoColor.TEAL -> Color(0xFF0B7A75)
        SchneaggoColor.PURPLE -> Color(0xFF6B3FA0)
        SchneaggoColor.PINK -> Color(0xFFF58AB8)
    }

internal val SchneaggoColor.onCardColor: Color
    get() = when (this) {
        SchneaggoColor.ORANGE, SchneaggoColor.PINK -> DARK_INK
        SchneaggoColor.TEAL, SchneaggoColor.PURPLE -> LIGHT_INK
    }

/** For who can't tell the colors apart. */
internal val SchneaggoColor.sign: ImageVector
    get() = when (this) {
        SchneaggoColor.ORANGE -> Icons.Default.WbSunny
        SchneaggoColor.TEAL -> Icons.Default.WaterDrop
        SchneaggoColor.PURPLE -> Icons.Default.DarkMode
        SchneaggoColor.PINK -> Icons.Default.LocalFlorist
    }

internal val SchneaggoColor.title: StringResource
    get() = when (this) {
        SchneaggoColor.ORANGE -> Res.string.live_schneaggo_orange
        SchneaggoColor.TEAL -> Res.string.live_schneaggo_teal
        SchneaggoColor.PURPLE -> Res.string.live_schneaggo_purple
        SchneaggoColor.PINK -> Res.string.live_schneaggo_pink
    }
