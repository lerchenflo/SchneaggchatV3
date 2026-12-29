package org.lerchenflo.schneaggchatv3mp.games.presentation.live.cards

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Long enough to see what the others played and that it is the own turn. */
private const val ONLY_CARD_DELAY_MS = 1_000L

/**
 * Follows the state of a card game and calls [play] a moment after [onlyCardOf] finds the only card the player can play.
 * Tries every card once: when the server refuses it, the player goes on by hand. Null means there is a choice, or nothing to do.
 * Keywords: auto play, automatic, only card, last card, forced, single, turn
 */
internal suspend fun <S, C : Any> Flow<S>.playOnlyCard(onlyCardOf: (S) -> C?, play: (C) -> Unit) =
    map(onlyCardOf).distinctUntilChanged().collectLatest { card ->
        if (card == null) return@collectLatest
        delay(ONLY_CARD_DELAY_MS)
        play(card)
    }
