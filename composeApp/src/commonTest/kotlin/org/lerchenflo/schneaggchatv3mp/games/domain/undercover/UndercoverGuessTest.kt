package org.lerchenflo.schneaggchatv3mp.games.domain.undercover

import assertk.assertThat
import assertk.assertions.isEqualTo
import kotlin.test.Test

class UndercoverGuessTest {

    @Test
    fun `capitals, spaces and ss for ß do not matter`() {
        listOf("Fußball", " FUSSBALL ", "Fuss-Ball").forEach { assertThat(isRight(it)).isEqualTo(true) }
    }

    @Test
    fun `another word is wrong`() {
        listOf("Handball", "").forEach { assertThat(isRight(it)).isEqualTo(false) }
    }

    private fun isRight(guess: String): Boolean? {
        val engine = UndercoverEngine()
        val round = engine.deal(UndercoverSetup(players = listOf("Anna", "Ben", "Clara", "David")))
        return engine.apply(round.copy(phase = UndercoverPhase.MR_WHITE_GUESS), UndercoverMove.GuessWord(guess, civilianWord = "Fußball")).mrWhiteGuessWasCorrect
    }
}
