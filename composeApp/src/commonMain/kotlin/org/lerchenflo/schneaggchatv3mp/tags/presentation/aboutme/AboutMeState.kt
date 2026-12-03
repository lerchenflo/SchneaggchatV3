package org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme

import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerContent
import org.lerchenflo.schneaggchatv3mp.tags.domain.OwnTags
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTagSection
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility

data class AboutMeState(
    /** The own tags as edited; every change is saved at once. */
    val ownTags: OwnTags = OwnTags(),
    /** [ownTags] resolved against the catalog, one section per group with who sees it. */
    val sections: List<ProfileTagSection> = emptyList(),
    val isLoading: Boolean = true,
    /** The full-screen tag picker while it is open; the dialogs show on top of it. */
    val picker: TagPickerContent? = null,
    val dialog: AboutMeDialog? = null,
) {
    val canAddMore: Boolean get() = ownTags.canAddMore
    val canStarMore: Boolean get() = ownTags.canStarMore
}

/** The one dialog the screen shows at a time, above the picker when that is open. */
sealed interface AboutMeDialog {

    /** Level (required when [needsLevel]: the group has levels), note and star for a picked [tag]. */
    data class AddTag(
        val tag: Tag,
        val needsLevel: Boolean = true,
        val level: TagLevel? = null,
        val note: String = "",
        val favourite: Boolean = false,
    ) : AboutMeDialog

    data class EditLevel(val tagId: String, val level: TagLevel) : AboutMeDialog

    /** Who sees [group] (user, 2026-12-03: one setting per group). */
    data class GroupVisibility(val group: Tag, val current: ProfilePicVisibility) : AboutMeDialog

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

    // Groups
    data class OnGroupVisibilityClick(val groupId: String) : AboutMeAction
    data class OnGroupVisibilitySelect(val visibility: ProfilePicVisibility) : AboutMeAction
    /** The "+" of a group: the picker opens on its tab. */
    data class OnGroupAddClick(val groupId: String) : AboutMeAction

    // Picker
    data object OnAddClick : AboutMeAction
    data object OnPickerDismiss : AboutMeAction
    data class OnQueryChange(val query: String) : AboutMeAction
    data class OnGroupSelect(val groupId: String?) : AboutMeAction
    /** A tag in the picker: a new one gets the add dialog, an own one its level. */
    data class OnPickerTagClick(val tag: Tag) : AboutMeAction

    // Adding
    data class OnAddLevelSelect(val level: TagLevel) : AboutMeAction
    data class OnAddNoteChange(val note: String) : AboutMeAction
    data object OnAddFavouriteToggle : AboutMeAction
    data object OnAddConfirm : AboutMeAction

    // "Add X"
    /** [groupId]: the group the picker had open, preselected in the form; null from a search. */
    data class OnCreateClick(val groupId: String?) : AboutMeAction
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
