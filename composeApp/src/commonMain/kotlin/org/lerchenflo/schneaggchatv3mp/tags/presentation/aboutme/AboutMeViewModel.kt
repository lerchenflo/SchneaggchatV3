package org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.onError
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.domain.sendError
import org.lerchenflo.schneaggchatv3mp.app.launchOnMain
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.chat.domain.User
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.toChatListItem
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.ProfilePicVisibility
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.OwnTags
import org.lerchenflo.schneaggchatv3mp.tags.domain.RELATIONSHIP_SINGLE_ID
import org.lerchenflo.schneaggchatv3mp.tags.domain.Tag
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagGroupKind
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagLimits
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagNames
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagPickerContent
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagSelection
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag
import org.lerchenflo.schneaggchatv3mp.tags.domain.categoryOf
import org.lerchenflo.schneaggchatv3mp.tags.domain.friendTagCounts
import org.lerchenflo.schneaggchatv3mp.tags.domain.linkableTagOptions
import org.lerchenflo.schneaggchatv3mp.tags.domain.lookingForStatusAt
import org.lerchenflo.schneaggchatv3mp.tags.domain.needsFindableHint
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagCategories
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagPickerContent
import org.lerchenflo.schneaggchatv3mp.tags.domain.tagSuggestions
import org.lerchenflo.schneaggchatv3mp.tags.domain.toProfileTags
import org.lerchenflo.schneaggchatv3mp.tags.domain.toSections
import org.lerchenflo.schneaggchatv3mp.tags.domain.visibilityOf
import org.lerchenflo.schneaggchatv3mp.utilities.device.LanguageService
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.tag_looking_for_renewed
import schneaggchatv3mp.composeapp.generated.resources.tag_removed
import schneaggchatv3mp.composeapp.generated.resources.undo
import kotlin.time.Clock

/**
 * Editing the own tags ([org.lerchenflo.schneaggchatv3mp.app.navigation.Route.AboutMe]).
 * Every change shows at once and is saved right away (user, 2026-11-29); a failed save shows the
 * error popup and goes back to what the server stored last.
 */
class AboutMeViewModel(
    private val tagRepository: TagRepository,
    private val userRepository: UserRepository,
    private val languageService: LanguageService,
    private val errorChannel: ErrorChannel,
    private val navigator: Navigator,
    private val settingsRepository: SettingsRepository,
    private val applicationScope: ApplicationScope,
) : ViewModel() {

    private val _state = MutableStateFlow(AboutMeState())
    val state = _state.asStateFlow()

    private var catalog: List<Tag> = emptyList()
    private var friendCounts: Map<String, Int> = emptyMap()
    private var language: LanguageSetting = LanguageSetting.ENGLISH
    private var visibilityByGroup: Map<String, ProfilePicVisibility> = emptyMap()
    private var profilePicVisibility: ProfilePicVisibility = ProfilePicVisibility.DEFAULT
    private var friends: List<User> = emptyList()
    private var ownId: String? = null

    /** What the server stored last; a failed save goes back to it. */
    private var lastSaved = OwnTags()

    /** One save at a time: the next one sends whatever the list is by then, so the last change wins. */
    private val saveLock = Mutex()

    /** Looking-for entries to renew with the next save. */
    private val pendingRenewIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            language = languageService.getAppLanguage()
            val ownId = SessionCache.requireLoggedIn()?.userId
            this@AboutMeViewModel.ownId = ownId
            lastSaved = OwnTags(ownId?.let { userRepository.getUserById(it) }?.tags.orEmpty())
            _state.update { it.copy(ownTags = lastSaved, isLoading = false) }
            refreshRows()
        }
        tagRepository.getAllTagsFlow()
            .onEach { entries ->
                catalog = entries
                refreshRows()
                refreshPicker()
                refreshLinkPicker()
            }
            .launchIn(viewModelScope)
        settingsRepository.getTagVisibilityFlow()
            .onEach { byGroup ->
                visibilityByGroup = byGroup
                refreshRows()
            }
            .launchIn(viewModelScope)
        settingsRepository.getProfilePicVisibilityFlow()
            .onEach { visibility ->
                profilePicVisibility = visibility
                refreshRows()
            }
            .launchIn(viewModelScope)
        userRepository.getFriendsFlow("")
            .onEach { list ->
                friends = list
                friendCounts = friendTagCounts(list.map { it.tags })
                refreshRows()
                refreshPicker()
            }
            .launchIn(viewModelScope)
    }

    fun onAction(action: AboutMeAction) {
        when (action) {
            AboutMeAction.OnBackClick -> viewModelScope.launch { navigator.navigateBack() }
            AboutMeAction.OnDialogDismiss -> closeDialog()

            is AboutMeAction.OnGroupVisibilityClick -> state.value.sections.firstOrNull { it.group.id == action.groupId }?.let { section ->
                _state.update { it.copy(dialog = AboutMeDialog.GroupVisibility(group = section.group, current = section.visibility)) }
            }
            is AboutMeAction.OnGroupVisibilitySelect -> saveGroupVisibility(action.visibility)
            AboutMeAction.OnMakeFindableClick -> makeFindable()
            is AboutMeAction.OnGroupAddClick -> openPicker(groupId = action.groupId)

            AboutMeAction.OnAddClick -> openPicker(groupId = null)
            is AboutMeAction.OnOneChoiceSelect -> selectOneChoice(action.groupId, action.tagId)
            AboutMeAction.OnPartnerPickClick -> ownId?.let { ownId ->
                val rows = friends.map { it.toChatListItem() }.sortedBy { it.displayName.lowercase() }
                _state.update { it.copy(dialog = AboutMeDialog.PartnerPicker(ownId = ownId, friends = rows)) }
            }
            is AboutMeAction.OnPartnerQueryChange -> updateDialog<AboutMeDialog.PartnerPicker> { it.copy(query = action.query) }
            is AboutMeAction.OnPartnerSelect -> {
                closeDialog()
                relationshipTag()?.let { tag -> change { it.withPartner(tag.tagId, action.userId) } }
            }
            AboutMeAction.OnPartnerUnlink -> relationshipTag()?.let { tag -> change { it.withPartner(tag.tagId, null) } }

            is AboutMeAction.OnLinkedTagsClick -> openLinkPicker(action.tagId)
            is AboutMeAction.OnLinkToggle -> state.value.linkPicker?.let { open ->
                change { it.toggleLinkedTag(open.entry.id, action.tagId) }
            }
            is AboutMeAction.OnLinkQueryChange -> updateLinkPicker { it.copy(query = action.query) }
            is AboutMeAction.OnLinkGroupSelect -> updateLinkPicker { it.copy(selectedGroupId = action.groupId) }
            AboutMeAction.OnLinkPickerDismiss -> _state.update { it.copy(linkPicker = null) }
            is AboutMeAction.OnRenewClick -> renew(action.tagId)
            AboutMeAction.OnPickerDismiss -> _state.update { it.copy(picker = null) }
            is AboutMeAction.OnQueryChange -> updatePicker { it.copy(query = action.query) }
            is AboutMeAction.OnGroupSelect -> updatePicker { it.copy(selectedGroupId = action.groupId) }
            is AboutMeAction.OnPickerTagClick -> onPickerTagClick(action.tag)
            is AboutMeAction.OnDetailsLevelSelect -> updateDialog<AboutMeDialog.TagDetails> { it.copy(level = action.level) }
            is AboutMeAction.OnDetailsNoteChange -> updateDialog<AboutMeDialog.TagDetails> { it.withNote(action.note) }
            AboutMeAction.OnDetailsFavouriteToggle -> updateDialog<AboutMeDialog.TagDetails> {
                if (it.canToggleStar(state.value.canStarMore)) it.copy(favourite = !it.favourite) else it
            }
            AboutMeAction.OnDetailsConfirm -> confirmDetails()
            AboutMeAction.OnDetailsRemoveClick -> (state.value.dialog as? AboutMeDialog.TagDetails)?.let { details ->
                closeDialog()
                removeWithUndo(details.tag.id)
            }

            is AboutMeAction.OnCreateClick -> openCreateForm(action.parentId)
            is AboutMeAction.OnCreateParentSelect -> openCreateForm(action.parentId)
            is AboutMeAction.OnCreateNameChange -> updateDialog<AboutMeDialog.CreateTag> { form ->
                form.withName(action.field, action.value.replace("\n", " ").take(TagLimits.NAME_MAX_LENGTH)).copy(error = null)
            }
            AboutMeAction.OnCreateConfirm -> createTag()

            is AboutMeAction.OnFavouriteToggle -> change { it.toggleFavourite(action.tagId) }
            is AboutMeAction.OnLevelClick -> ownTag(action.tagId)?.let { tag ->
                val level = tag.level ?: return@let
                _state.update { it.copy(dialog = AboutMeDialog.EditLevel(tagId = tag.tagId, level = level)) }
            }
            is AboutMeAction.OnLevelSelect -> (state.value.dialog as? AboutMeDialog.EditLevel)?.let { dialog ->
                closeDialog()
                change { it.withLevel(dialog.tagId, action.level) }
            }
            is AboutMeAction.OnNoteClick -> ownTag(action.tagId)?.let { tag ->
                _state.update {
                    it.copy(dialog = AboutMeDialog.EditNote(tagId = tag.tagId, storedNote = tag.note, draft = tag.note.orEmpty()))
                }
            }
            is AboutMeAction.OnNoteDraftChange -> updateDialog<AboutMeDialog.EditNote> { it.copy(draft = action.draft) }
            AboutMeAction.OnNoteConfirm -> confirmNote()
            is AboutMeAction.OnRemoveClick -> removeWithUndo(action.tagId)
        }
    }

    // ---- groups ------------------------------------------------------------------------------

    /** Saved on the server first; on failure the error popup shows and the old value stays. */
    private fun saveGroupVisibility(visibility: ProfilePicVisibility) {
        val dialog = state.value.dialog as? AboutMeDialog.GroupVisibility ?: return
        closeDialog()
        if (visibility == dialog.current) return
        applicationScope.launchOnMain {
            settingsRepository.setTagVisibility(dialog.group.id, visibility).reportErrorTo(errorChannel)
        }
    }

    /** "Looking for" and the profile picture public, each saved on the server first (errors in the popup). */
    private fun makeFindable() {
        val lookingFor = state.value.sections.firstOrNull { it.group.group?.kind == TagGroupKind.LOOKING_FOR } ?: return
        applicationScope.launchOnMain {
            if (lookingFor.visibility != ProfilePicVisibility.PUBLIC) {
                settingsRepository.setTagVisibility(lookingFor.group.id, ProfilePicVisibility.PUBLIC).reportErrorTo(errorChannel)
            }
            if (profilePicVisibility != ProfilePicVisibility.PUBLIC) {
                settingsRepository.setProfilePicVisibility(ProfilePicVisibility.PUBLIC).reportErrorTo(errorChannel)
            }
        }
    }

    /** Relationship and gender hold one tag; a partner stays unless the new one is "single". */
    private fun selectOneChoice(groupId: String, tagId: String?) {
        val groupTagIds = catalog.filter { it.parentId == groupId }.mapTo(mutableSetOf()) { it.id }
        change { it.withOnlyChoice(groupTagIds, tagId, keepPartner = tagId != RELATIONSHIP_SINGLE_ID) }
    }

    private fun relationshipTag(): UserTag? {
        val byId = catalog.associateBy { it.id }
        return state.value.ownTags.list.firstOrNull { own ->
            byId[own.tagId]?.let { byId.categoryOf(it) }?.group?.kind == TagGroupKind.RELATIONSHIP
        }
    }

    /** The partner's name comes from the friends; mutual once their relationship tag names the user. */
    private fun partnerInfo(): PartnerInfo? {
        val partnerId = relationshipTag()?.partnerId ?: return null
        val friend = friends.firstOrNull { it.id == partnerId } ?: return null
        return PartnerInfo(userId = partnerId, name = friend.displayName, mutual = friend.tags.any { it.partnerId == ownId })
    }

    // ---- adding ------------------------------------------------------------------------------

    /** Opens the picker on [groupId]'s tab, or on "for you" when null. */
    private fun openPicker(groupId: String?) {
        if (!state.value.canAddMore) return
        _state.update { it.copy(picker = TagPickerContent(selectedGroupId = groupId)) }
        refreshPicker()
    }

    /**
     * A tag of a one-choice group replaces the group's tag; a looking-for entry is added at once
     * and its linked tags open; otherwise the tag's details open over the picker.
     */
    private fun onPickerTagClick(tag: Tag) {
        val group = catalog.associateBy { it.id }.categoryOf(tag)
        if (group?.group?.selection == TagSelection.ONE) {
            selectOneChoice(group.id, tag.id)
            return
        }
        if (group?.group?.kind == TagGroupKind.LOOKING_FOR) {
            if (ownTag(tag.id) == null) {
                if (!state.value.canAddMore) return
                change { it.add(UserTag(tagId = tag.id, level = null, note = null, favourite = false)) }
            }
            openLinkPicker(tag.id)
            return
        }
        if (ownTag(tag.id) == null && !state.value.canAddMore) return
        _state.update { it.copy(dialog = detailsOf(tag)) }
    }

    /** The details dialog, with the level only when [tag]'s group has levels, the star only in normal groups. */
    private fun detailsOf(tag: Tag): AboutMeDialog.TagDetails {
        val group = catalog.associateBy { it.id }.categoryOf(tag)?.group
        return AboutMeDialog.TagDetails(
            tag = tag,
            stored = ownTag(tag.id),
            needsLevel = group?.levels ?: true,
            hasStar = (group?.kind ?: TagGroupKind.NORMAL) == TagGroupKind.NORMAL,
        )
    }

    private fun confirmDetails() {
        val details = state.value.dialog as? AboutMeDialog.TagDetails ?: return
        if (!details.canConfirm) return
        closeDialog()
        change { if (details.stored == null) it.add(details.toNewTag()) else it.withDetails(details) }
    }

    // ---- looking for -------------------------------------------------------------------------

    /**
     * The linked-tags picker of the own looking-for entry [entryId]; it takes the add picker's
     * place, so closing it leads straight back to the list.
     */
    private fun openLinkPicker(entryId: String) {
        val entry = catalog.firstOrNull { it.id == entryId } ?: return
        _state.update { it.copy(picker = null, linkPicker = LinkPicker(entry = entry, linked = emptyList(), content = TagPickerContent())) }
        refreshLinkPicker()
    }

    /** 30 more days from now; the snackbar confirms it, since the days left may not change visibly. */
    private fun renew(tagId: String) {
        pendingRenewIds += tagId
        viewModelScope.launch {
            if (saveLatest()) SnackbarManager.showMessage(getString(Res.string.tag_looking_for_renewed))
        }
    }

    private fun updateLinkPicker(transform: (TagPickerContent) -> TagPickerContent) {
        _state.update { state -> state.copy(linkPicker = state.linkPicker?.let { it.copy(content = transform(it.content)) }) }
        refreshLinkPicker()
    }

    /** Suggestions: the own tags and the genders ("Sportpartner · Weiblich"). Closes when the entry is gone. */
    private fun refreshLinkPicker() {
        _state.update { state ->
            val open = state.linkPicker ?: return@update state
            val entry = state.ownTags.list.firstOrNull { it.tagId == open.entry.id } ?: return@update state.copy(linkPicker = null)
            val byId = catalog.associateBy { it.id }
            val genderIds = catalog.filter { !it.isCategory && byId.categoryOf(it)?.group?.kind == TagGroupKind.GENDER }.map { it.id }
            val options = linkableTagOptions(catalog, entry.linkedTagIds, language)
            val content = tagPickerContent(
                options, catalog, language, open.content.query, open.content.selectedGroupId,
                quickPickIds = state.ownTags.ids + genderIds,
            )
            state.copy(linkPicker = open.copy(linked = entry.linkedTagIds.mapNotNull { byId[it] }, content = content))
        }
    }

    /** The form for a new tag below [parentId]; without a usable one the user picks the parent first. */
    private fun openCreateForm(parentId: String?) {
        val parents = tagCategories(catalog, language)
        val parent = parents.firstOrNull { it.id == parentId }
        val dialog = if (parent == null) AboutMeDialog.PickTagParent(parents) else createFormFor(parent)
        _state.update { it.copy(dialog = dialog) }
    }

    /** "Add X": the searched text goes into the name field of the app's language (user, 2026-11-29). */
    private fun createFormFor(parent: Tag): AboutMeDialog.CreateTag {
        val query = state.value.picker?.query?.trim().orEmpty()
        val group = catalog.associateBy { it.id }.categoryOf(parent)
        val field = when (language) {
            LanguageSetting.GERMAN -> CreateNameField.GERMAN
            LanguageSetting.ITALIAN -> CreateNameField.ITALIAN
            LanguageSetting.VORI -> CreateNameField.VORI
            LanguageSetting.ENGLISH, LanguageSetting.SYSTEM -> CreateNameField.ENGLISH
        }
        return AboutMeDialog.CreateTag(parent = parent, parentGroup = group?.takeIf { it.id != parent.id })
            .withName(field, query.take(TagLimits.NAME_MAX_LENGTH))
    }

    private fun createTag() {
        val form = state.value.dialog as? AboutMeDialog.CreateTag ?: return
        if (form.isSaving) return
        if (form.missing != null) {
            updateDialog<AboutMeDialog.CreateTag> { it.copy(showMissing = true) }
            return
        }
        updateDialog<AboutMeDialog.CreateTag> { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val names = TagNames(
                english = form.nameEnglish.trim(),
                german = form.nameGerman.trim().ifEmpty { null },
                italian = form.nameItalian.trim().ifEmpty { null },
                vori = form.nameVori.trim().ifEmpty { null },
            )
            tagRepository.createTag(form.parent.id, names)
                .onSuccess { tag ->
                    // A name that already existed answers that tag; one the user has needs no second add
                    val next = if (tag.id in state.value.ownTags.ids) null else detailsOf(tag)
                    _state.update { it.copy(dialog = next) }
                }
                .onError { error ->
                    // The open form shows it itself, the error popup would be hidden behind the dialog
                    if (state.value.dialog is AboutMeDialog.CreateTag) {
                        updateDialog<AboutMeDialog.CreateTag> { it.copy(isSaving = false, error = error) }
                    } else {
                        errorChannel.sendError(error)
                    }
                }
        }
    }

    /** Saves a changed note; an unchanged one just closes, one over the limit keeps the dialog open. */
    private fun confirmNote() {
        val dialog = state.value.dialog as? AboutMeDialog.EditNote ?: return
        if (!OwnTags.isNoteAllowed(old = dialog.storedNote, new = dialog.draft)) return
        closeDialog()
        if (dialog.canSave) change { it.withNote(dialog.tagId, dialog.draft) }
    }

    // ---- removing ----------------------------------------------------------------------------

    /** Removed and saved at once; the snackbar's Undo puts it back with level, note and star. */
    private fun removeWithUndo(tagId: String) {
        val list = state.value.ownTags.list
        val index = list.indexOfFirst { it.tagId == tagId }
        if (index < 0) return
        val removed = list[index]
        change { it.remove(tagId) }
        viewModelScope.launch {
            val name = catalog.firstOrNull { it.id == tagId }?.names?.nameFor(language).orEmpty()
            SnackbarManager.showMessage(
                message = getString(Res.string.tag_removed, name),
                action = SnackbarManager.SnackbarAction(
                    label = getString(Res.string.undo),
                    onClick = { change { it.restore(removed, index) } },
                ),
            )
        }
    }

    // ---- saving ------------------------------------------------------------------------------

    private fun change(transform: (OwnTags) -> OwnTags) {
        _state.update { it.copy(ownTags = transform(it.ownTags)) }
        refreshAll()
        viewModelScope.launch { saveLatest() }
    }

    /** Sends the latest list (and pending renewals); true when the server stored it (or nothing was to send). */
    private suspend fun saveLatest(): Boolean = saveLock.withLock {
        val toSave = state.value.ownTags
        val renewIds = pendingRenewIds.toSet()
        if (toSave == lastSaved && renewIds.isEmpty()) return@withLock true
        var saved = false
        tagRepository.setOwnTags(toSave.list, renewIds).reportErrorTo(errorChannel)
            .onSuccess { stored ->
                saved = true
                lastSaved = OwnTags(stored)
                // Take the server's copy (trimmed notes, new ends) unless the user changed something meanwhile
                if (state.value.ownTags == toSave) _state.update { it.copy(ownTags = lastSaved) }
            }
            .onError { _state.update { it.copy(ownTags = lastSaved) } }
        pendingRenewIds -= renewIds
        refreshAll()
        saved
    }

    private fun refreshAll() {
        refreshRows()
        refreshPicker()
        refreshLinkPicker()
    }

    // ---- state helpers -----------------------------------------------------------------------

    private fun refreshRows() {
        val catalogById = catalog.associateBy { it.id }
        val now = Clock.System.now().toEpochMilliseconds()
        _state.update { state ->
            val tags = state.ownTags.list.toProfileTags(catalogById, viewerTagIds = emptySet()).all
            val sections = tags.toSections(visibilityByGroup, language)
            state.copy(
                sections = sections,
                lookingFor = state.ownTags.list.mapNotNull { own -> own.lookingForStatusAt(now)?.let { own.tagId to it } }.toMap(),
                showFindableHint = needsFindableHint(
                    ownTagIds = state.ownTags.list.map { it.tagId },
                    lookingForVisibility = sections.visibilityOf(TagGroupKind.LOOKING_FOR),
                    genderVisibility = sections.visibilityOf(TagGroupKind.GENDER),
                    profilePicVisibility = profilePicVisibility,
                ),
            )
        }
        _state.update { it.copy(partner = partnerInfo()) }
    }

    /** Changes the open picker's query or tab and rebuilds what it shows. */
    private fun updatePicker(transform: (TagPickerContent) -> TagPickerContent) {
        _state.update { state -> state.copy(picker = state.picker?.let(transform)) }
        refreshPicker()
    }

    private fun refreshPicker() {
        _state.update { state ->
            val picker = state.picker ?: return@update state
            val options = tagSuggestions(catalog = catalog, ownTags = state.ownTags.list, friendCounts = friendCounts, language = language)
            state.copy(picker = tagPickerContent(options, catalog, language, picker.query, picker.selectedGroupId))
        }
    }

    private fun ownTag(tagId: String): UserTag? =
        state.value.ownTags.list.firstOrNull { it.tagId == tagId }

    private fun closeDialog() = _state.update { it.copy(dialog = null) }

    /** Changes the open dialog when it is a [D]; any other dialog stays as it is. */
    private inline fun <reified D : AboutMeDialog> updateDialog(crossinline transform: (D) -> AboutMeDialog) {
        _state.update { state ->
            val dialog = state.dialog as? D ?: return@update state
            state.copy(dialog = transform(dialog))
        }
    }
}

private fun AboutMeDialog.TagDetails.toNewTag() = UserTag(
    tagId = tag.id,
    level = level.takeIf { needsLevel },
    note = note.trim().ifEmpty { null },
    favourite = favourite && hasStar,
)

/** The own tag with the level, note and star of its [details]; everything else of it stays. */
private fun OwnTags.withDetails(details: AboutMeDialog.TagDetails): OwnTags {
    val tagId = details.tag.id
    val withLevel = details.level?.let { withLevel(tagId, it) } ?: this
    val withNote = withLevel.withNote(tagId, details.note)
    return if (details.favourite == details.stored?.favourite) withNote else withNote.toggleFavourite(tagId)
}

/** Cut at the limit, except for a stored note that is already over it (the dialog then asks to shorten it). */
private fun AboutMeDialog.TagDetails.withNote(note: String): AboutMeDialog.TagDetails {
    val isStoredOverLimit = stored?.note.orEmpty().length > TagLimits.NOTE_MAX_LENGTH
    return copy(note = if (isStoredOverLimit) note else note.take(TagLimits.NOTE_MAX_LENGTH))
}

private fun AboutMeDialog.CreateTag.withName(field: CreateNameField, value: String): AboutMeDialog.CreateTag =
    when (field) {
        CreateNameField.ENGLISH -> copy(nameEnglish = value)
        CreateNameField.GERMAN -> copy(nameGerman = value)
        CreateNameField.ITALIAN -> copy(nameItalian = value)
        CreateNameField.VORI -> copy(nameVori = value)
    }
