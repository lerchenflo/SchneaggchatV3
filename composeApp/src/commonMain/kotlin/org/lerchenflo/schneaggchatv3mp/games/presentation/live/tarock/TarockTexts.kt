package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockContract
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockSeat
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTable
import org.lerchenflo.schneaggchatv3mp.games.domain.live.TarockTarget
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.botName
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_bettler
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_bettler_ouvert
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_dreier
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_farbendreier
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_farbensolo
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_kakadurufer
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_pagatrufer
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_piccolo
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_piccolo_ouvert
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_quapilrufer
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_rufer
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_sechserdreier
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_solodreier
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_solorufer
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_trischaken
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_uhurufer
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_zwiccolo
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_game_zwiccolo_ouvert
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_target_game
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_target_kings
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_target_ultimo
import schneaggchatv3mp.composeapp.generated.resources.Res

// Names of the games and birds are the same in every language
internal val TarockContract.title: String
    get() = when (this) {
        TarockContract.RUFER -> "Rufer"
        TarockContract.TRISCHAKEN -> "Trischaken"
        TarockContract.SECHSERDREIER -> "Sechserdreier"
        TarockContract.PICCOLO -> "Piccolo"
        TarockContract.ZWICCOLO -> "Zwiccolo"
        TarockContract.SOLORUFER -> "Solorufer"
        TarockContract.PAGATRUFER -> "Pagatrufer"
        TarockContract.BETTLER -> "Bettler"
        TarockContract.UHURUFER -> "Uhurufer"
        TarockContract.FARBENDREIER -> "Farbendreier"
        TarockContract.DREIER -> "Dreier"
        TarockContract.PICCOLO_OUVERT -> "Piccolo ouvert"
        TarockContract.ZWICCOLO_OUVERT -> "Zwiccolo ouvert"
        TarockContract.KAKADURUFER -> "Kakadurufer"
        TarockContract.BETTLER_OUVERT -> "Bettler ouvert"
        TarockContract.QUAPILRUFER -> "Quapilrufer"
        TarockContract.FARBENSOLO -> "Farbensolo"
        TarockContract.SOLODREIER -> "Solodreier"
    }

/** What it is about, for everybody who doesn't know all the names. */
internal val TarockContract.explanation: StringResource
    get() = when (this) {
        TarockContract.RUFER -> Res.string.live_tarock_game_rufer
        TarockContract.TRISCHAKEN -> Res.string.live_tarock_game_trischaken
        TarockContract.SECHSERDREIER -> Res.string.live_tarock_game_sechserdreier
        TarockContract.PICCOLO -> Res.string.live_tarock_game_piccolo
        TarockContract.ZWICCOLO -> Res.string.live_tarock_game_zwiccolo
        TarockContract.SOLORUFER -> Res.string.live_tarock_game_solorufer
        TarockContract.PAGATRUFER -> Res.string.live_tarock_game_pagatrufer
        TarockContract.BETTLER -> Res.string.live_tarock_game_bettler
        TarockContract.UHURUFER -> Res.string.live_tarock_game_uhurufer
        TarockContract.FARBENDREIER -> Res.string.live_tarock_game_farbendreier
        TarockContract.DREIER -> Res.string.live_tarock_game_dreier
        TarockContract.PICCOLO_OUVERT -> Res.string.live_tarock_game_piccolo_ouvert
        TarockContract.ZWICCOLO_OUVERT -> Res.string.live_tarock_game_zwiccolo_ouvert
        TarockContract.KAKADURUFER -> Res.string.live_tarock_game_kakadurufer
        TarockContract.BETTLER_OUVERT -> Res.string.live_tarock_game_bettler_ouvert
        TarockContract.QUAPILRUFER -> Res.string.live_tarock_game_quapilrufer
        TarockContract.FARBENSOLO -> Res.string.live_tarock_game_farbensolo
        TarockContract.SOLODREIER -> Res.string.live_tarock_game_solodreier
    }

internal val TarockTarget.title: String
    @Composable get() = when (this) {
        TarockTarget.GAME -> stringResource(Res.string.live_tarock_target_game)
        TarockTarget.PAGAT -> "Pagat"
        TarockTarget.UHU -> "Uhu"
        TarockTarget.KAKADU -> "Kakadu"
        TarockTarget.QUAPIL -> "Quapil"
        TarockTarget.KOENIG_ULTIMO -> stringResource(Res.string.live_tarock_target_ultimo)
        TarockTarget.TRULL -> "Trull"
        TarockTarget.VIER_KOENIGE -> stringResource(Res.string.live_tarock_target_kings)
        TarockTarget.VALAT -> "Valat"
    }

/** Points in cards, given in thirds: 107 is "35 ⅔". */
internal fun thirdsText(thirds: Int): String {
    val whole = thirds / 3
    return when (thirds % 3) {
        1 -> "$whole ⅓"
        2 -> "$whole ⅔"
        else -> whole.toString()
    }
}

internal fun signed(points: Int): String = if (points > 0) "+$points" else points.toString()

/** Name of a person or of the computer player. */
@Composable
internal fun TarockSeat.name(state: TarockState): String =
    if (userId == null) botName(1 + state.seats.count { it.userId == null && it.seat < seat }) else state.users[userId]?.name.text()

@Composable
internal fun nameOfSeat(state: TarockState, table: TarockTable, seat: Int?): String =
    table.seats.find { it.seat == seat }?.name(state).orEmpty()
