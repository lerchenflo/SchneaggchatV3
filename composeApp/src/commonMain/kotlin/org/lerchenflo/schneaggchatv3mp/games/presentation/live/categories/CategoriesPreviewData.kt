package org.lerchenflo.schneaggchatv3mp.games.presentation.live.categories

import org.lerchenflo.schneaggchatv3mp.games.domain.live.AnswerCategory
import org.lerchenflo.schneaggchatv3mp.games.domain.live.AnswerState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesReveal
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesScore
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoryPreset
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RatedAnswer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.VotedWord
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewLobbyState
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.previewUsers

// Sample data for the previews of Stadt-Land-Fluss only

private val previewCategories = listOf(
    AnswerCategory("c1", CategoryPreset.CITY, "CITY"),
    AnswerCategory("c2", CategoryPreset.RIVER, "RIVER"),
    AnswerCategory("c3", preset = null, text = "Things in a school bag"),
)

private val previewAnswers = listOf(
    RatedAnswer("c1", "anna", "Berlin", AnswerState.SHARED, points = 5, yes = 0, no = 0),
    RatedAnswer("c1", "ben", "Berlin", AnswerState.SHARED, points = 5, yes = 0, no = 0),
    RatedAnswer("c2", "anna", "Bregenzer Ach", AnswerState.ONLY, points = 20, yes = 1, no = 0),
    RatedAnswer("c2", "ben", "", AnswerState.EMPTY, points = 0, yes = 0, no = 0),
    RatedAnswer("c3", "anna", "Rubber", AnswerState.WRONG_LETTER, points = 0, yes = 0, no = 0),
    RatedAnswer("c3", "ben", "Bathtub", AnswerState.REFUSED, points = 0, yes = 0, no = 1),
)

internal fun previewCategoriesState(phase: CategoriesPhase) = CategoriesState(
    ownUserId = "anna",
    lobby = previewLobbyState().lobby,
    match = CategoriesMatch(
        phase = phase,
        rounds = 5,
        letter = "B",
        endsAt = 120_000,
        playerIds = listOf("anna", "ben"),
        categories = previewCategories,
        doneUserIds = setOf("ben"),
        hurryingUserId = "ben".takeIf { phase == CategoriesPhase.WRITE },
        words = listOf(VotedWord("w1", "c2", "Bregenzer Ach", "anna"), VotedWord("w2", "c3", "Bathtub", "ben")),
        reveal = CategoriesReveal(round = 1, letter = "B", answers = previewAnswers, nextAt = 15_000),
        scores = listOf(CategoriesScore("anna", points = 25, gained = 25), CategoriesScore("ben", points = 5, gained = 5)),
    ),
    users = previewUsers,
    typedCategory = "Pizza topping",
    answers = mapOf("c1" to "Berlin", "c3" to "Rubber"),
    votes = mapOf("w2" to false),
)
