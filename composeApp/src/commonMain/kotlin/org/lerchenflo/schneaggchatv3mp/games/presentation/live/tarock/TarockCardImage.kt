package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockCard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockSuit
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_suit_herz
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_suit_karo
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_suit_pik
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_suit_treff
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.tarock_1
import schneaggchatv3mp.composeapp.generated.resources.tarock_10
import schneaggchatv3mp.composeapp.generated.resources.tarock_11
import schneaggchatv3mp.composeapp.generated.resources.tarock_12
import schneaggchatv3mp.composeapp.generated.resources.tarock_13
import schneaggchatv3mp.composeapp.generated.resources.tarock_14
import schneaggchatv3mp.composeapp.generated.resources.tarock_15
import schneaggchatv3mp.composeapp.generated.resources.tarock_16
import schneaggchatv3mp.composeapp.generated.resources.tarock_17
import schneaggchatv3mp.composeapp.generated.resources.tarock_18
import schneaggchatv3mp.composeapp.generated.resources.tarock_19
import schneaggchatv3mp.composeapp.generated.resources.tarock_2
import schneaggchatv3mp.composeapp.generated.resources.tarock_20
import schneaggchatv3mp.composeapp.generated.resources.tarock_21
import schneaggchatv3mp.composeapp.generated.resources.tarock_22
import schneaggchatv3mp.composeapp.generated.resources.tarock_3
import schneaggchatv3mp.composeapp.generated.resources.tarock_4
import schneaggchatv3mp.composeapp.generated.resources.tarock_5
import schneaggchatv3mp.composeapp.generated.resources.tarock_6
import schneaggchatv3mp.composeapp.generated.resources.tarock_7
import schneaggchatv3mp.composeapp.generated.resources.tarock_8
import schneaggchatv3mp.composeapp.generated.resources.tarock_9
import schneaggchatv3mp.composeapp.generated.resources.tarock_herz_1
import schneaggchatv3mp.composeapp.generated.resources.tarock_herz_2
import schneaggchatv3mp.composeapp.generated.resources.tarock_herz_3
import schneaggchatv3mp.composeapp.generated.resources.tarock_herz_4
import schneaggchatv3mp.composeapp.generated.resources.tarock_herz_bube
import schneaggchatv3mp.composeapp.generated.resources.tarock_herz_cavall
import schneaggchatv3mp.composeapp.generated.resources.tarock_herz_dame
import schneaggchatv3mp.composeapp.generated.resources.tarock_herz_koenig
import schneaggchatv3mp.composeapp.generated.resources.tarock_karo_1
import schneaggchatv3mp.composeapp.generated.resources.tarock_karo_2
import schneaggchatv3mp.composeapp.generated.resources.tarock_karo_3
import schneaggchatv3mp.composeapp.generated.resources.tarock_karo_4
import schneaggchatv3mp.composeapp.generated.resources.tarock_karo_bube
import schneaggchatv3mp.composeapp.generated.resources.tarock_karo_cavall
import schneaggchatv3mp.composeapp.generated.resources.tarock_karo_dame
import schneaggchatv3mp.composeapp.generated.resources.tarock_karo_koenig
import schneaggchatv3mp.composeapp.generated.resources.tarock_kreuz_10
import schneaggchatv3mp.composeapp.generated.resources.tarock_kreuz_7
import schneaggchatv3mp.composeapp.generated.resources.tarock_kreuz_8
import schneaggchatv3mp.composeapp.generated.resources.tarock_kreuz_9
import schneaggchatv3mp.composeapp.generated.resources.tarock_kreuz_bube
import schneaggchatv3mp.composeapp.generated.resources.tarock_kreuz_cavall
import schneaggchatv3mp.composeapp.generated.resources.tarock_kreuz_dame
import schneaggchatv3mp.composeapp.generated.resources.tarock_kreuz_koenig
import schneaggchatv3mp.composeapp.generated.resources.tarock_pik_10
import schneaggchatv3mp.composeapp.generated.resources.tarock_pik_7
import schneaggchatv3mp.composeapp.generated.resources.tarock_pik_8
import schneaggchatv3mp.composeapp.generated.resources.tarock_pik_9
import schneaggchatv3mp.composeapp.generated.resources.tarock_pik_bube
import schneaggchatv3mp.composeapp.generated.resources.tarock_pik_cavall
import schneaggchatv3mp.composeapp.generated.resources.tarock_pik_dame
import schneaggchatv3mp.composeapp.generated.resources.tarock_pik_koenig

/** Width to height of a card. */
internal const val TAROCK_CARD_RATIO = 200f / 384f

/** [shade] from 0 to 1 takes the light off a card. */
@Composable
internal fun TarockCardImage(card: TarockCard, width: Dp, modifier: Modifier = Modifier, shade: Float = 0f) {
    Image(
        painter = painterResource(card.picture),
        contentDescription = card.title,
        colorFilter = if (shade > 0f) ColorFilter.tint(MaterialTheme.colorScheme.scrim.copy(alpha = shade), BlendMode.SrcAtop) else null,
        modifier = modifier.width(width).aspectRatio(TAROCK_CARD_RATIO),
    )
}

internal val TarockCard.title: String
    @Composable get() = when (suit) {
        TarockSuit.TAROCK -> tarockNames.getOrElse(rank - 1) { "" }
        TarockSuit.HERZ -> "${stringResource(Res.string.live_tarock_suit_herz)} ${redRanks.getOrElse(rank - 1) { "" }}"
        TarockSuit.KARO -> "${stringResource(Res.string.live_tarock_suit_karo)} ${redRanks.getOrElse(rank - 1) { "" }}"
        TarockSuit.PIK -> "${stringResource(Res.string.live_tarock_suit_pik)} ${blackRanks.getOrElse(rank - 1) { "" }}"
        TarockSuit.TREFF -> "${stringResource(Res.string.live_tarock_suit_treff)} ${blackRanks.getOrElse(rank - 1) { "" }}"
    }

// Card names are the same in every language
private val pictureRanks = listOf("Bub", "Reiter", "Dame", "König")
private val redRanks = listOf("4", "3", "2", "1") + pictureRanks
private val blackRanks = listOf("7", "8", "9", "10") + pictureRanks
private val tarockNames = listOf("I", "II", "III", "IIII", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII", "XIII", "XIV", "XV", "XVI", "XVII", "XVIII", "XIX", "XX", "XXI", "Sküs")

private val TarockCard.picture: DrawableResource
    get() = when (suit) {
        TarockSuit.HERZ -> herzPictures
        TarockSuit.KARO -> karoPictures
        TarockSuit.PIK -> pikPictures
        TarockSuit.TREFF -> treffPictures
        TarockSuit.TAROCK -> tarockPictures
    }[rank - 1]

// From the lowest rank to the highest
private val herzPictures = listOf(Res.drawable.tarock_herz_4, Res.drawable.tarock_herz_3, Res.drawable.tarock_herz_2, Res.drawable.tarock_herz_1, Res.drawable.tarock_herz_bube, Res.drawable.tarock_herz_cavall, Res.drawable.tarock_herz_dame, Res.drawable.tarock_herz_koenig)
private val karoPictures = listOf(Res.drawable.tarock_karo_4, Res.drawable.tarock_karo_3, Res.drawable.tarock_karo_2, Res.drawable.tarock_karo_1, Res.drawable.tarock_karo_bube, Res.drawable.tarock_karo_cavall, Res.drawable.tarock_karo_dame, Res.drawable.tarock_karo_koenig)
private val pikPictures = listOf(Res.drawable.tarock_pik_7, Res.drawable.tarock_pik_8, Res.drawable.tarock_pik_9, Res.drawable.tarock_pik_10, Res.drawable.tarock_pik_bube, Res.drawable.tarock_pik_cavall, Res.drawable.tarock_pik_dame, Res.drawable.tarock_pik_koenig)
private val treffPictures = listOf(Res.drawable.tarock_kreuz_7, Res.drawable.tarock_kreuz_8, Res.drawable.tarock_kreuz_9, Res.drawable.tarock_kreuz_10, Res.drawable.tarock_kreuz_bube, Res.drawable.tarock_kreuz_cavall, Res.drawable.tarock_kreuz_dame, Res.drawable.tarock_kreuz_koenig)
private val tarockPictures = listOf(
    Res.drawable.tarock_1,
    Res.drawable.tarock_2,
    Res.drawable.tarock_3,
    Res.drawable.tarock_4,
    Res.drawable.tarock_5,
    Res.drawable.tarock_6,
    Res.drawable.tarock_7,
    Res.drawable.tarock_8,
    Res.drawable.tarock_9,
    Res.drawable.tarock_10,
    Res.drawable.tarock_11,
    Res.drawable.tarock_12,
    Res.drawable.tarock_13,
    Res.drawable.tarock_14,
    Res.drawable.tarock_15,
    Res.drawable.tarock_16,
    Res.drawable.tarock_17,
    Res.drawable.tarock_18,
    Res.drawable.tarock_19,
    Res.drawable.tarock_20,
    Res.drawable.tarock_21,
    Res.drawable.tarock_22,
)

@Preview
@Composable
private fun TarockCardImagePreview() {
    SchneaggchatTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarockCardImage(TarockCard(TarockSuit.TAROCK, 22), width = 80.dp)
            TarockCardImage(TarockCard(TarockSuit.TAROCK, 1), width = 80.dp)
            TarockCardImage(TarockCard(TarockSuit.HERZ, 8), width = 80.dp)
            TarockCardImage(TarockCard(TarockSuit.TREFF, 1), width = 80.dp)
        }
    }
}
