package org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.readableOn
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCall
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassRank
import org.lerchenflo.schneaggchatv3mp.games.domain.live.JassSuit
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards.CardBack
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.BadgeColor
import schneaggchatv3mp.composeapp.generated.resources.jass_eichel_10
import schneaggchatv3mp.composeapp.generated.resources.jass_eichel_6
import schneaggchatv3mp.composeapp.generated.resources.jass_eichel_7
import schneaggchatv3mp.composeapp.generated.resources.jass_eichel_8
import schneaggchatv3mp.composeapp.generated.resources.jass_eichel_9
import schneaggchatv3mp.composeapp.generated.resources.jass_eichel_koenig
import schneaggchatv3mp.composeapp.generated.resources.jass_eichel_ober
import schneaggchatv3mp.composeapp.generated.resources.jass_eichel_sau
import schneaggchatv3mp.composeapp.generated.resources.jass_eichel_unter
import schneaggchatv3mp.composeapp.generated.resources.jass_herz_10
import schneaggchatv3mp.composeapp.generated.resources.jass_herz_6
import schneaggchatv3mp.composeapp.generated.resources.jass_herz_7
import schneaggchatv3mp.composeapp.generated.resources.jass_herz_8
import schneaggchatv3mp.composeapp.generated.resources.jass_herz_9
import schneaggchatv3mp.composeapp.generated.resources.jass_herz_koenig
import schneaggchatv3mp.composeapp.generated.resources.jass_herz_ober
import schneaggchatv3mp.composeapp.generated.resources.jass_herz_sau
import schneaggchatv3mp.composeapp.generated.resources.jass_herz_unter
import schneaggchatv3mp.composeapp.generated.resources.jass_laub_10
import schneaggchatv3mp.composeapp.generated.resources.jass_laub_6
import schneaggchatv3mp.composeapp.generated.resources.jass_laub_7
import schneaggchatv3mp.composeapp.generated.resources.jass_laub_8
import schneaggchatv3mp.composeapp.generated.resources.jass_laub_9
import schneaggchatv3mp.composeapp.generated.resources.jass_laub_koenig
import schneaggchatv3mp.composeapp.generated.resources.jass_laub_ober
import schneaggchatv3mp.composeapp.generated.resources.jass_laub_sau
import schneaggchatv3mp.composeapp.generated.resources.jass_laub_unter
import schneaggchatv3mp.composeapp.generated.resources.jass_schellen_10
import schneaggchatv3mp.composeapp.generated.resources.jass_schellen_6
import schneaggchatv3mp.composeapp.generated.resources.jass_schellen_7
import schneaggchatv3mp.composeapp.generated.resources.jass_schellen_8
import schneaggchatv3mp.composeapp.generated.resources.jass_schellen_9
import schneaggchatv3mp.composeapp.generated.resources.jass_schellen_koenig
import schneaggchatv3mp.composeapp.generated.resources.jass_schellen_ober
import schneaggchatv3mp.composeapp.generated.resources.jass_schellen_sau
import schneaggchatv3mp.composeapp.generated.resources.jass_schellen_unter
import schneaggchatv3mp.composeapp.generated.resources.jass_sign_eichel
import schneaggchatv3mp.composeapp.generated.resources.jass_sign_herz
import schneaggchatv3mp.composeapp.generated.resources.jass_sign_laub
import schneaggchatv3mp.composeapp.generated.resources.jass_sign_schellen
import schneaggchatv3mp.composeapp.generated.resources.live_jass_call_bock
import schneaggchatv3mp.composeapp.generated.resources.live_jass_call_geiss
import schneaggchatv3mp.composeapp.generated.resources.live_jass_call_slalom_bock
import schneaggchatv3mp.composeapp.generated.resources.live_jass_call_slalom_geiss
import schneaggchatv3mp.composeapp.generated.resources.live_jass_suit_eichel
import schneaggchatv3mp.composeapp.generated.resources.live_jass_suit_herz
import schneaggchatv3mp.composeapp.generated.resources.live_jass_suit_laub
import schneaggchatv3mp.composeapp.generated.resources.live_jass_suit_schellen
import schneaggchatv3mp.composeapp.generated.resources.Res

/** Width to height of a card. */
internal const val JASS_CARD_RATIO = 200f / 360f

/** [shade] from 0 to 1 takes the light off a card. */
@Composable
internal fun JassCardImage(card: JassCard, width: Dp, modifier: Modifier = Modifier, shade: Float = 0f) {
    Image(
        painter = painterResource(card.picture),
        contentDescription = "${stringResource(card.suit.title)} ${card.rank.title}",
        colorFilter = if (shade > 0f) ColorFilter.tint(MaterialTheme.colorScheme.scrim.copy(alpha = shade), BlendMode.SrcAtop) else null,
        modifier = modifier.width(width).aspectRatio(JASS_CARD_RATIO),
    )
}

/** Sign of the trump suit, or an arrow for whether the high (green) or the low (red) cards win. */
@Composable
internal fun JassCallSign(call: JassCall, size: Dp, modifier: Modifier = Modifier) {
    val trump = call.trump
    if (trump != null) {
        Image(painter = painterResource(trump.sign), contentDescription = stringResource(call.title), modifier = modifier.size(size))
    } else {
        Icon(imageVector = call.arrow, contentDescription = stringResource(call.title), tint = call.arrowColor, modifier = modifier.size(size))
    }
}

private val JassCall.arrow: ImageVector
    get() = when (this) {
        JassCall.BOCK -> Icons.Default.ArrowUpward
        JassCall.GEISS -> Icons.Default.ArrowDownward
        else -> Icons.Default.SwapVert
    }

/** Checked against the background of the call buttons, the plain surface of the other places has more contrast. */
private val JassCall.arrowColor: Color
    @Composable get() {
        val color = when (this) {
            JassCall.BOCK -> BadgeColor.GREEN.container
            JassCall.GEISS -> BadgeColor.CORAL.container
            else -> return LocalContentColor.current
        }
        return color.readableOn(MaterialTheme.colorScheme.surfaceVariant, textColor = MaterialTheme.colorScheme.onSurfaceVariant)
    }

internal val JassCall.title: StringResource
    get() = when (this) {
        JassCall.EICHEL -> Res.string.live_jass_suit_eichel
        JassCall.LAUB -> Res.string.live_jass_suit_laub
        JassCall.HERZ -> Res.string.live_jass_suit_herz
        JassCall.SCHELLEN -> Res.string.live_jass_suit_schellen
        JassCall.BOCK -> Res.string.live_jass_call_bock
        JassCall.GEISS -> Res.string.live_jass_call_geiss
        JassCall.SLALOM_BOCK -> Res.string.live_jass_call_slalom_bock
        JassCall.SLALOM_GEISS -> Res.string.live_jass_call_slalom_geiss
    }

private val JassSuit.title: StringResource
    get() = when (this) {
        JassSuit.EICHEL -> Res.string.live_jass_suit_eichel
        JassSuit.LAUB -> Res.string.live_jass_suit_laub
        JassSuit.HERZ -> Res.string.live_jass_suit_herz
        JassSuit.SCHELLEN -> Res.string.live_jass_suit_schellen
    }

private val JassSuit.sign: DrawableResource
    get() = when (this) {
        JassSuit.EICHEL -> Res.drawable.jass_sign_eichel
        JassSuit.LAUB -> Res.drawable.jass_sign_laub
        JassSuit.HERZ -> Res.drawable.jass_sign_herz
        JassSuit.SCHELLEN -> Res.drawable.jass_sign_schellen
    }

/** Card names are the same in every language. */
private val JassRank.title: String
    get() = when (this) {
        JassRank.SIX -> "6"
        JassRank.SEVEN -> "7"
        JassRank.EIGHT -> "8"
        JassRank.NINE -> "9"
        JassRank.TEN -> "10"
        JassRank.UNTER -> "Unter"
        JassRank.OBER -> "Ober"
        JassRank.KOENIG -> "König"
        JassRank.SAU -> "Sau"
    }

private val JassCard.picture: DrawableResource
    get() = when (suit) {
        JassSuit.EICHEL -> eichelPictures
        JassSuit.LAUB -> laubPictures
        JassSuit.HERZ -> herzPictures
        JassSuit.SCHELLEN -> schellenPictures
    }.getValue(rank)

private val eichelPictures = mapOf(
    JassRank.SIX to Res.drawable.jass_eichel_6,
    JassRank.SEVEN to Res.drawable.jass_eichel_7,
    JassRank.EIGHT to Res.drawable.jass_eichel_8,
    JassRank.NINE to Res.drawable.jass_eichel_9,
    JassRank.TEN to Res.drawable.jass_eichel_10,
    JassRank.UNTER to Res.drawable.jass_eichel_unter,
    JassRank.OBER to Res.drawable.jass_eichel_ober,
    JassRank.KOENIG to Res.drawable.jass_eichel_koenig,
    JassRank.SAU to Res.drawable.jass_eichel_sau,
)

private val laubPictures = mapOf(
    JassRank.SIX to Res.drawable.jass_laub_6,
    JassRank.SEVEN to Res.drawable.jass_laub_7,
    JassRank.EIGHT to Res.drawable.jass_laub_8,
    JassRank.NINE to Res.drawable.jass_laub_9,
    JassRank.TEN to Res.drawable.jass_laub_10,
    JassRank.UNTER to Res.drawable.jass_laub_unter,
    JassRank.OBER to Res.drawable.jass_laub_ober,
    JassRank.KOENIG to Res.drawable.jass_laub_koenig,
    JassRank.SAU to Res.drawable.jass_laub_sau,
)

private val herzPictures = mapOf(
    JassRank.SIX to Res.drawable.jass_herz_6,
    JassRank.SEVEN to Res.drawable.jass_herz_7,
    JassRank.EIGHT to Res.drawable.jass_herz_8,
    JassRank.NINE to Res.drawable.jass_herz_9,
    JassRank.TEN to Res.drawable.jass_herz_10,
    JassRank.UNTER to Res.drawable.jass_herz_unter,
    JassRank.OBER to Res.drawable.jass_herz_ober,
    JassRank.KOENIG to Res.drawable.jass_herz_koenig,
    JassRank.SAU to Res.drawable.jass_herz_sau,
)

private val schellenPictures = mapOf(
    JassRank.SIX to Res.drawable.jass_schellen_6,
    JassRank.SEVEN to Res.drawable.jass_schellen_7,
    JassRank.EIGHT to Res.drawable.jass_schellen_8,
    JassRank.NINE to Res.drawable.jass_schellen_9,
    JassRank.TEN to Res.drawable.jass_schellen_10,
    JassRank.UNTER to Res.drawable.jass_schellen_unter,
    JassRank.OBER to Res.drawable.jass_schellen_ober,
    JassRank.KOENIG to Res.drawable.jass_schellen_koenig,
    JassRank.SAU to Res.drawable.jass_schellen_sau,
)

@Preview
@Composable
private fun JassCardImagePreview() {
    SchneaggchatTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            JassCardImage(JassCard(JassSuit.HERZ, JassRank.KOENIG), width = 80.dp)
            JassCardImage(JassCard(JassSuit.SCHELLEN, JassRank.SIX), width = 80.dp)
            CardBack(width = 80.dp)
            JassCallSign(JassCall.LAUB, size = 48.dp)
            JassCallSign(JassCall.GEISS, size = 48.dp)
        }
    }
}
