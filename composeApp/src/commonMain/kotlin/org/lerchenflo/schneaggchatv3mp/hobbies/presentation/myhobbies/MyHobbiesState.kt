package org.lerchenflo.schneaggchatv3mp.hobbies.presentation.myhobbies

import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyLevel
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbySuggestion
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.OwnHobbies
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.ProfileHobby

data class MyHobbiesState(
    /** The own hobbies as edited; every change is saved at once. */
    val ownHobbies: OwnHobbies = OwnHobbies(),
    /** [ownHobbies] resolved against the catalog, in showing order (starred first). */
    val rows: List<ProfileHobby> = emptyList(),
    val isLoading: Boolean = true,
    val dialog: MyHobbiesDialog? = null,
) {
    val canAddMore: Boolean get() = ownHobbies.canAddMore
    val canStarMore: Boolean get() = ownHobbies.canStarMore
}

/** The one dialog the screen shows at a time. */
sealed interface MyHobbiesDialog {

    /** Search and pick a hobby to add. */
    data class Picker(
        val query: String = "",
        val suggestions: List<HobbySuggestion> = emptyList(),
        /** Nothing in the catalog has exactly this name: "Add X" is offered. */
        val canCreate: Boolean = false,
    ) : MyHobbiesDialog

    /** Level (required), note and star for a picked [hobby] before it is added. */
    data class AddHobby(
        val hobby: Hobby,
        val level: HobbyLevel? = null,
        val note: String = "",
        val favourite: Boolean = false,
    ) : MyHobbiesDialog

    data class EditLevel(val hobbyId: String, val level: HobbyLevel) : MyHobbiesDialog

    data class EditNote(
        val hobbyId: String,
        val storedNote: String?,
        val draft: String,
    ) : MyHobbiesDialog {
        val canSave: Boolean get() = draft.trim() != storedNote.orEmpty() && OwnHobbies.isNoteAllowed(old = storedNote, new = draft)
    }

    /** "Add X": a new hobby with its names and the category it goes below. */
    data class CreateHobby(
        val categories: List<Hobby>,
        val categoryId: String? = null,
        val nameEnglish: String = "",
        val nameGerman: String = "",
        val nameItalian: String = "",
        val nameVori: String = "",
        val isSaving: Boolean = false,
    ) : MyHobbiesDialog {
        /** English and a category are required; an Austrian name only with a German one. */
        val canSave: Boolean
            get() = !isSaving && categoryId != null && nameEnglish.isNotBlank() &&
                (nameVori.isBlank() || nameGerman.isNotBlank())
    }
}

sealed interface MyHobbiesAction {
    data object OnBackClick : MyHobbiesAction
    data object OnDialogDismiss : MyHobbiesAction

    // Adding
    data object OnAddClick : MyHobbiesAction
    data class OnQueryChange(val query: String) : MyHobbiesAction
    data class OnSuggestionClick(val hobby: Hobby) : MyHobbiesAction
    data class OnAddLevelSelect(val level: HobbyLevel) : MyHobbiesAction
    data class OnAddNoteChange(val note: String) : MyHobbiesAction
    data object OnAddFavouriteToggle : MyHobbiesAction
    data object OnAddConfirm : MyHobbiesAction

    // "Add X"
    data object OnCreateClick : MyHobbiesAction
    data class OnCreateCategorySelect(val categoryId: String) : MyHobbiesAction
    data class OnCreateNameChange(val field: CreateNameField, val value: String) : MyHobbiesAction
    data object OnCreateConfirm : MyHobbiesAction

    // One own hobby
    data class OnFavouriteToggle(val hobbyId: String) : MyHobbiesAction
    data class OnLevelClick(val hobbyId: String) : MyHobbiesAction
    data class OnLevelSelect(val level: HobbyLevel) : MyHobbiesAction
    data class OnNoteClick(val hobbyId: String) : MyHobbiesAction
    data class OnNoteDraftChange(val draft: String) : MyHobbiesAction
    data object OnNoteConfirm : MyHobbiesAction
    data class OnRemoveClick(val hobbyId: String) : MyHobbiesAction
}

enum class CreateNameField { ENGLISH, GERMAN, ITALIAN, VORI }
