package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo

import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SchneaggoColor
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_blue
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_green
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_pink
import schneaggchatv3mp.composeapp.generated.resources.live_schneaggo_red
import schneaggchatv3mp.composeapp.generated.resources.Res

// The cards look the same in every theme: players talk about "the pink one". Two are bright and two are dark,
// so they differ without seeing colors too.

private val LIGHT_INK = Color(0xFFFFFFFF)
private val DARK_INK = Color(0xFF1D1A22)

internal val blackCardColor = Color(0xFF2A2631)
internal val onBlackCardColor = LIGHT_INK

/** The Schneagg cards shine a little, from light to dark. */
internal val goldCardColors = listOf(Color(0xFFF6D77A), Color(0xFFE3B341), Color(0xFFC8922A))
internal val onGoldCardColor = DARK_INK

internal val SchneaggoColor.cardColor: Color
    get() = when (this) {
        SchneaggoColor.RED -> Color(0xFFC62828)
        SchneaggoColor.GREEN -> Color(0xFF4CC35A)
        SchneaggoColor.BLUE -> Color(0xFF1E5BC6)
        SchneaggoColor.PINK -> Color(0xFFF58AB8)
    }

internal val SchneaggoColor.onCardColor: Color
    get() = when (this) {
        SchneaggoColor.GREEN, SchneaggoColor.PINK -> DARK_INK
        SchneaggoColor.RED, SchneaggoColor.BLUE -> LIGHT_INK
    }

internal val SchneaggoColor.title: StringResource
    get() = when (this) {
        SchneaggoColor.RED -> Res.string.live_schneaggo_red
        SchneaggoColor.GREEN -> Res.string.live_schneaggo_green
        SchneaggoColor.BLUE -> Res.string.live_schneaggo_blue
        SchneaggoColor.PINK -> Res.string.live_schneaggo_pink
    }
