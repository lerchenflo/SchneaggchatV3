package org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme

import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagCategoryGroup
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagSuggestion
import org.lerchenflo.schneaggchatv3mp.tags.domain.OwnTags
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTag

data class AboutMeState(
    /** The own tags as edited; every change is saved at once. */
    val ownTags: OwnTags = OwnTags(),
    /** [ownTags] resolved against the catalog, in showing order (starred first). */
    val rows: List<ProfileTag> = emptyList(),
    val isLoading: Boolean = true,
    val dialog: AboutMeDialog? = null,
) {
    val canAddMore: Boolean get() = ownTags.canAddMore
    val canStarMore: Boolean get() = ownTags.canStarMore
}

/** The one dialog the screen shows at a time. */
sealed interface AboutMeDialog {

    /** Search and pick a tag to add. */
    data class Picker(
        val query: String = "",
        /** The offered tags friends have, most friends first: an open block above the categories. */
        val friendSuggestions: List<TagSuggestion> = emptyList(),
        /** Every offered tag under its collapsible category. */
        val categories: List<TagCategoryGroup> = emptyList(),
        /** Nothing in the catalog has exactly this name: "Add X" is offered. */
        val canCreate: Boolean = false,
    ) : AboutMeDialog

    /** Level (required), note and star for a picked [tag] before it is added. */
    data class AddTag(
        val tag: Tag,
        val level: TagLevel? = null,
        val note: String = "",
        val favourite: Boolean = false,
    ) : AboutMeDialog

    data class EditLevel(val tagId: String, val level: TagLevel) : AboutMeDialog

    data class EditNote(
        val tagId: String,
        val storedNote: String?,
        val draft: String,
    ) : AboutMeDialog {
        val canSave: Boolean get() = draft.trim() != storedNote.orEmpty() && OwnTags.isNoteAllowed(old = storedNote, new = draft)
    }

    /** "Add X": a new tag with its names and the category it goes below. */
    data class CreateTag(
        val categories: List<Tag>,
        val categoryId: String? = null,
        val nameEnglish: String = "",
        val nameGerman: String = "",
        val nameItalian: String = "",
        val nameVori: String = "",
        val isSaving: Boolean = false,
    ) : AboutMeDialog {
        /** English and a category are required; an Austrian name only with a German one. */
        val canSave: Boolean
            get() = !isSaving && categoryId != null && nameEnglish.isNotBlank() &&
                (nameVori.isBlank() || nameGerman.isNotBlank())
    }
}

sealed interface AboutMeAction {
    data object OnBackClick : AboutMeAction
    data object OnDialogDismiss : AboutMeAction

    // Adding
    data object OnAddClick : AboutMeAction
    data class OnQueryChange(val query: String) : AboutMeAction
    data class OnSuggestionClick(val tag: Tag) : AboutMeAction
    data class OnAddLevelSelect(val level: TagLevel) : AboutMeAction
    data class OnAddNoteChange(val note: String) : AboutMeAction
    data object OnAddFavouriteToggle : AboutMeAction
    data object OnAddConfirm : AboutMeAction

    // "Add X"
    data object OnCreateClick : AboutMeAction
    data class OnCreateCategorySelect(val categoryId: String) : AboutMeAction
    data class OnCreateNameChange(val field: CreateNameField, val value: String) : AboutMeAction
    data object OnCreateConfirm : AboutMeAction

    // One own tag
    data class OnFavouriteToggle(val tagId: String) : AboutMeAction
    data class OnLevelClick(val tagId: String) : AboutMeAction
    data class OnLevelSelect(val level: TagLevel) : AboutMeAction
    data class OnNoteClick(val tagId: String) : AboutMeAction
    data class OnNoteDraftChange(val draft: String) : AboutMeAction
    data object OnNoteConfirm : AboutMeAction
    data class OnRemoveClick(val tagId: String) : AboutMeAction
}

enum class CreateNameField { ENGLISH, GERMAN, ITALIAN, VORI }
