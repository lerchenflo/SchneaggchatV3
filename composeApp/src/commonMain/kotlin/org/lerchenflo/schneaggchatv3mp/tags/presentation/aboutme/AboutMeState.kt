package org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLimits
import org.lerchenflo.schneaggchatv3mp.tags.domain.LookingForStatus
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLevel
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerContent
import org.lerchenflo.schneaggchatv3mp.tags.domain.OwnTags
import org.lerchenflo.schneaggchatv3mp.tags.domain.ProfileTagSection
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag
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
    /** The partner linked to the own relationship tag, null when there is none. */
    val partner: PartnerInfo? = null,
    /** The picker for a looking-for entry's linked tags while it is open (instead of [picker]). */
    val linkPicker: LinkPicker? = null,
    /** Days left and "renew" per own looking-for entry (tag id), once the server gave it an end. */
    val lookingFor: Map<String, LookingForStatus> = emptyMap(),
    /** A dating entry ("Partner*in", "Date") that strangers can't find yet: offer "Show to everyone". */
    val showFindableHint: Boolean = false,
) {
    val canAddMore: Boolean get() = ownTags.canAddMore
    val canStarMore: Boolean get() = ownTags.canStarMore
}

/** A linked partner: [mutual] once they link the user too (only then others see the name). */
data class PartnerInfo(val userId: String, val name: String, val mutual: Boolean)

/** The linked tags of the looking-for [entry]: [linked] in the user's order, [content] the picker. */
data class LinkPicker(val entry: Tag, val linked: List<Tag>, val content: TagPickerContent) {
    val canLinkMore: Boolean get() = linked.size < TagLimits.MAX_LINKED_TAGS
}

/** The one dialog the screen shows at a time, above the picker when that is open. */
sealed interface AboutMeDialog {

    /**
     * Level (required when [needsLevel]: the group has levels), note and star (only when
     * [hasStar]: normal groups) of a [tag] picked in the picker: a new one to add, or with
     * [stored] one that is already on the profile, to change or remove.
     */
    data class TagDetails(
        val tag: Tag,
        val stored: UserTag?,
        val needsLevel: Boolean,
        val hasStar: Boolean,
        val level: TagLevel? = stored?.level,
        val note: String = stored?.note.orEmpty(),
        val favourite: Boolean = stored?.favourite ?: false,
    ) : AboutMeDialog {
        /** A merged note over the limit may stay, but not be changed to another one over it. */
        val isNoteAllowed: Boolean get() = OwnTags.isNoteAllowed(old = stored?.note, new = note)
        val canConfirm: Boolean get() = isNoteAllowed && (!needsLevel || level != null)

        /** The star can be switched: off always, on when one is free ([canStarMore]) or it is the tag's own. */
        fun canToggleStar(canStarMore: Boolean): Boolean = favourite || canStarMore || stored?.favourite == true
    }

    data class EditLevel(val tagId: String, val level: TagLevel) : AboutMeDialog

    /** Pick one of the [friends] as partner for the own relationship tag; [query] searches name and nickname. */
    data class PartnerPicker(
        val ownId: String,
        val friends: List<ChatListItem>,
        val query: String = "",
    ) : AboutMeDialog {
        val matches: List<ChatListItem>
            get() = query.trim().let { term ->
                friends.filter { it.name.contains(term, ignoreCase = true) || it.displayName.contains(term, ignoreCase = true) }
            }
    }

    /** Who sees [group] (user, 2026-12-03: one setting per group). */
    data class GroupVisibility(val group: Tag, val current: ProfilePicVisibility) : AboutMeDialog

    data class EditNote(
        val tagId: String,
        val storedNote: String?,
        val draft: String,
    ) : AboutMeDialog {
        val canSave: Boolean get() = draft.trim() != storedNote.orEmpty() && OwnTags.isNoteAllowed(old = storedNote, new = draft)
    }

    /** "Add X" from a search: where the new tag goes ([parents]: groups, each followed by its branches). */
    data class PickTagParent(val parents: List<Tag>) : AboutMeDialog

    /** A new tag below [parent], a group or a branch; [parentGroup] is the group of a branch, null for a group. */
    data class CreateTag(
        val parent: Tag,
        val parentGroup: Tag?,
        val nameEnglish: String = "",
        val nameGerman: String = "",
        val nameItalian: String = "",
        val nameVori: String = "",
        val isSaving: Boolean = false,
        /** Save was tapped with something missing: from then on the form marks it. */
        val showMissing: Boolean = false,
        /** Why the last save failed, until the form changes. */
        val error: DataError? = null,
    ) : AboutMeDialog {
        /** The first name still needed to save: English always, German only for an Austrian name. */
        val missing: CreateTagMissing?
            get() = when {
                nameEnglish.isBlank() -> CreateTagMissing.ENGLISH_NAME
                nameVori.isNotBlank() && nameGerman.isBlank() -> CreateTagMissing.GERMAN_NAME
                else -> null
            }
    }
}

enum class CreateTagMissing { ENGLISH_NAME, GERMAN_NAME }

sealed interface AboutMeAction {
    data object OnBackClick : AboutMeAction
    data object OnDialogDismiss : AboutMeAction

    // Groups
    /** "Show to everyone": "looking for" and the profile picture become public. */
    data object OnMakeFindableClick : AboutMeAction
    data class OnGroupVisibilityClick(val groupId: String) : AboutMeAction
    data class OnGroupVisibilitySelect(val visibility: ProfilePicVisibility) : AboutMeAction
    /** The "+" of a group: the picker opens on its tab. */
    data class OnGroupAddClick(val groupId: String) : AboutMeAction

    // One-choice groups (relationship, gender) and the partner
    /** [tagId] null: "no answer", the group's tag is removed. */
    data class OnOneChoiceSelect(val groupId: String, val tagId: String?) : AboutMeAction
    data object OnPartnerPickClick : AboutMeAction
    data class OnPartnerQueryChange(val query: String) : AboutMeAction
    data class OnPartnerSelect(val userId: String) : AboutMeAction
    data object OnPartnerUnlink : AboutMeAction

    // Looking for: linked tags and renewing
    /** Opens the linked-tags picker of the own looking-for entry [tagId]. */
    data class OnLinkedTagsClick(val tagId: String) : AboutMeAction
    data class OnLinkToggle(val tagId: String) : AboutMeAction
    data class OnLinkQueryChange(val query: String) : AboutMeAction
    data class OnLinkGroupSelect(val groupId: String?) : AboutMeAction
    data object OnLinkPickerDismiss : AboutMeAction
    /** 30 more days for the own looking-for entry [tagId]. */
    data class OnRenewClick(val tagId: String) : AboutMeAction

    // Picker
    data object OnAddClick : AboutMeAction
    data object OnPickerDismiss : AboutMeAction
    data class OnQueryChange(val query: String) : AboutMeAction
    data class OnGroupSelect(val groupId: String?) : AboutMeAction
    /** A tag in the picker: its details open, to add it or to change or remove the own one. */
    data class OnPickerTagClick(val tag: Tag) : AboutMeAction

    // Details of a tag tapped in the picker
    data class OnDetailsLevelSelect(val level: TagLevel) : AboutMeAction
    data class OnDetailsNoteChange(val note: String) : AboutMeAction
    data object OnDetailsFavouriteToggle : AboutMeAction
    /** Adds the new tag, or saves the changes to the own one. */
    data object OnDetailsConfirm : AboutMeAction
    data object OnDetailsRemoveClick : AboutMeAction

    // "Add X"
    /** [parentId]: the group or branch the new tag goes below; null from a search, then the user picks it. */
    data class OnCreateClick(val parentId: String?) : AboutMeAction
    data class OnCreateParentSelect(val parentId: String) : AboutMeAction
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
