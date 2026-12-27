package org.lerchenflo.schneaggchatv3mp.games.presentation.live.categories

import androidx.compose.runtime.Stable
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.AnswerCategory
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoriesPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.CategoryPreset
import org.lerchenflo.schneaggchatv3mp.games.domain.live.FEWEST_CATEGORIES
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.MOST_CATEGORIES

@Stable
data class CategoriesState(
    val ownUserId: String = "",
    val lobby: LiveLobby? = null,
    /** Null until the match starts. */
    val match: CategoriesMatch? = null,
    val users: Map<String, UserIdentity> = emptyMap(),
    val typedCategory: String = "",
    /** Category id to text. */
    val answers: Map<String, String> = emptyMap(),
    /** Word id to yes or no. */
    val votes: Map<String, Boolean> = emptyMap(),
    /** With the answers or the votes, whatever is on. */
    val isDone: Boolean = false,
    /** After the last round everybody looks at the answers as long as they like. */
    val hasReadAnswers: Boolean = false,
) {
    val isPlayer: Boolean get() = ownUserId in match?.playerIds.orEmpty()

    val isHost: Boolean get() = lobby?.hostId == ownUserId

    val categories: List<AnswerCategory> get() = match?.categories.orEmpty()

    val canAddCategory: Boolean get() = isPlayer && categories.size < MOST_CATEGORIES

    val canRemoveCategory: Boolean get() = isPlayer && categories.size > FEWEST_CATEGORIES

    val offeredPresets: List<CategoryPreset> get() = CategoryPreset.entries - categories.mapNotNull { it.preset }.toSet()

    val isTypedCategoryNew: Boolean
        get() = typedCategory.isNotBlank() && categories.none { it.text.equals(typedCategory.trim(), ignoreCase = true) }

    val canWrite: Boolean get() = isPlayer && match?.phase == CategoriesPhase.WRITE && !isDone

    val canVote: Boolean get() = isPlayer && match?.phase == CategoriesPhase.VOTE && !isDone
}

sealed interface CategoriesAction {
    data class OnCategoryTextChange(val text: String) : CategoriesAction
    data object OnAddOwnClick : CategoriesAction
    data class OnPresetClick(val preset: CategoryPreset) : CategoriesAction
    data class OnRemoveClick(val categoryId: String) : CategoriesAction
    data object OnStartClick : CategoriesAction
    data class OnAnswerChange(val categoryId: String, val text: String) : CategoriesAction
    data class OnVoteClick(val wordId: String, val isAccepted: Boolean) : CategoriesAction
    data class OnDoneClick(val isDone: Boolean) : CategoriesAction
    data object OnNextClick : CategoriesAction
    data object OnPlayAgainClick : CategoriesAction
    data object OnBackToLobbyClick : CategoriesAction
}
