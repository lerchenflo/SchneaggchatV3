package org.lerchenflo.schneaggchatv3mp.hobbies.presentation.myhobbies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.onError
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyLimits
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyNames
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyRepository
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.OwnHobbies
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.UserHobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.friendHobbyCounts
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.hasHobbyNamed
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.hobbyCategories
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.hobbySuggestions
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.toProfileHobbies
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.utilities.device.LanguageService
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.hobby_removed
import schneaggchatv3mp.composeapp.generated.resources.undo

/**
 * Editing the own hobbies ([org.lerchenflo.schneaggchatv3mp.app.navigation.Route.MyHobbies]).
 * Every change shows at once and is saved right away (user, 2026-11-29); a failed save shows the
 * error popup and goes back to what the server stored last.
 */
class MyHobbiesViewModel(
    private val hobbyRepository: HobbyRepository,
    private val userRepository: UserRepository,
    private val languageService: LanguageService,
    private val errorChannel: ErrorChannel,
    private val navigator: Navigator,
) : ViewModel() {

    private val _state = MutableStateFlow(MyHobbiesState())
    val state = _state.asStateFlow()

    private var catalog: List<Hobby> = emptyList()
    private var friendCounts: Map<String, Int> = emptyMap()
    private var language: LanguageSetting = LanguageSetting.ENGLISH

    /** What the server stored last; a failed save goes back to it. */
    private var lastSaved = OwnHobbies()

    /** One save at a time: the next one sends whatever the list is by then, so the last change wins. */
    private val saveLock = Mutex()

    init {
        viewModelScope.launch {
            language = languageService.getAppLanguage()
            val ownId = SessionCache.requireLoggedIn()?.userId
            lastSaved = OwnHobbies(ownId?.let { userRepository.getUserById(it) }?.hobbies.orEmpty())
            _state.update { it.copy(ownHobbies = lastSaved, isLoading = false) }
            refreshRows()
        }
        hobbyRepository.getAllHobbiesFlow()
            .onEach { entries ->
                catalog = entries
                refreshRows()
                refreshPicker()
            }
            .launchIn(viewModelScope)
        userRepository.getFriendsFlow("")
            .map { friends -> friendHobbyCounts(friends.map { it.hobbies }) }
            .onEach { counts ->
                friendCounts = counts
                refreshPicker()
            }
            .launchIn(viewModelScope)
    }

    fun onAction(action: MyHobbiesAction) {
        when (action) {
            MyHobbiesAction.OnBackClick -> viewModelScope.launch { navigator.navigateBack() }
            MyHobbiesAction.OnDialogDismiss -> closeDialog()

            MyHobbiesAction.OnAddClick -> if (state.value.canAddMore) {
                _state.update { it.copy(dialog = MyHobbiesDialog.Picker()) }
                refreshPicker()
            }
            is MyHobbiesAction.OnQueryChange -> {
                updateDialog<MyHobbiesDialog.Picker> { it.copy(query = action.query) }
                refreshPicker()
            }
            is MyHobbiesAction.OnSuggestionClick -> _state.update { it.copy(dialog = MyHobbiesDialog.AddHobby(hobby = action.hobby)) }
            is MyHobbiesAction.OnAddLevelSelect -> updateDialog<MyHobbiesDialog.AddHobby> { it.copy(level = action.level) }
            is MyHobbiesAction.OnAddNoteChange -> updateDialog<MyHobbiesDialog.AddHobby> {
                it.copy(note = action.note.take(HobbyLimits.NOTE_MAX_LENGTH))
            }
            MyHobbiesAction.OnAddFavouriteToggle -> updateDialog<MyHobbiesDialog.AddHobby> {
                it.copy(favourite = !it.favourite && state.value.canStarMore)
            }
            MyHobbiesAction.OnAddConfirm -> addPickedHobby()

            MyHobbiesAction.OnCreateClick -> openCreateForm()
            is MyHobbiesAction.OnCreateCategorySelect -> updateDialog<MyHobbiesDialog.CreateHobby> { it.copy(categoryId = action.categoryId) }
            is MyHobbiesAction.OnCreateNameChange -> updateDialog<MyHobbiesDialog.CreateHobby> { form ->
                form.withName(action.field, action.value.replace("\n", " ").take(HobbyLimits.NAME_MAX_LENGTH))
            }
            MyHobbiesAction.OnCreateConfirm -> createHobby()

            is MyHobbiesAction.OnFavouriteToggle -> change { it.toggleFavourite(action.hobbyId) }
            is MyHobbiesAction.OnLevelClick -> ownHobby(action.hobbyId)?.let { hobby ->
                _state.update { it.copy(dialog = MyHobbiesDialog.EditLevel(hobbyId = hobby.hobbyId, level = hobby.level)) }
            }
            is MyHobbiesAction.OnLevelSelect -> (state.value.dialog as? MyHobbiesDialog.EditLevel)?.let { dialog ->
                closeDialog()
                change { it.withLevel(dialog.hobbyId, action.level) }
            }
            is MyHobbiesAction.OnNoteClick -> ownHobby(action.hobbyId)?.let { hobby ->
                _state.update {
                    it.copy(dialog = MyHobbiesDialog.EditNote(hobbyId = hobby.hobbyId, storedNote = hobby.note, draft = hobby.note.orEmpty()))
                }
            }
            is MyHobbiesAction.OnNoteDraftChange -> updateDialog<MyHobbiesDialog.EditNote> { it.copy(draft = action.draft) }
            MyHobbiesAction.OnNoteConfirm -> confirmNote()
            is MyHobbiesAction.OnRemoveClick -> removeWithUndo(action.hobbyId)
        }
    }

    // ---- adding ------------------------------------------------------------------------------

    private fun addPickedHobby() {
        val dialog = state.value.dialog as? MyHobbiesDialog.AddHobby ?: return
        val level = dialog.level ?: return // The level is required
        closeDialog()
        change {
            it.add(UserHobby(hobbyId = dialog.hobby.id, level = level, note = dialog.note.trim().ifEmpty { null }, favourite = dialog.favourite))
        }
    }

    /** "Add X": the typed text goes into the name field of the app's language (user, 2026-11-29). */
    private fun openCreateForm() {
        val query = (state.value.dialog as? MyHobbiesDialog.Picker)?.query?.trim().orEmpty()
        val form = MyHobbiesDialog.CreateHobby(categories = hobbyCategories(catalog, language))
        val field = when (language) {
            LanguageSetting.GERMAN -> CreateNameField.GERMAN
            LanguageSetting.ITALIAN -> CreateNameField.ITALIAN
            LanguageSetting.VORI -> CreateNameField.VORI
            LanguageSetting.ENGLISH, LanguageSetting.SYSTEM -> CreateNameField.ENGLISH
        }
        _state.update { it.copy(dialog = form.withName(field, query.take(HobbyLimits.NAME_MAX_LENGTH))) }
    }

    private fun createHobby() {
        val form = state.value.dialog as? MyHobbiesDialog.CreateHobby ?: return
        val categoryId = form.categoryId ?: return
        if (!form.canSave) return
        updateDialog<MyHobbiesDialog.CreateHobby> { it.copy(isSaving = true) }
        viewModelScope.launch {
            val names = HobbyNames(
                english = form.nameEnglish.trim(),
                german = form.nameGerman.trim().ifEmpty { null },
                italian = form.nameItalian.trim().ifEmpty { null },
                vori = form.nameVori.trim().ifEmpty { null },
            )
            hobbyRepository.createHobby(categoryId, names).reportErrorTo(errorChannel)
                .onSuccess { hobby ->
                    // A name that already existed answers that hobby; one the user has needs no second add
                    val next = if (hobby.id in state.value.ownHobbies.ids) null else MyHobbiesDialog.AddHobby(hobby = hobby)
                    _state.update { it.copy(dialog = next) }
                }
                .onError { updateDialog<MyHobbiesDialog.CreateHobby> { it.copy(isSaving = false) } }
        }
    }

    /** Saves a changed note; an unchanged one just closes, one over the limit keeps the dialog open. */
    private fun confirmNote() {
        val dialog = state.value.dialog as? MyHobbiesDialog.EditNote ?: return
        if (!OwnHobbies.isNoteAllowed(old = dialog.storedNote, new = dialog.draft)) return
        closeDialog()
        if (dialog.canSave) change { it.withNote(dialog.hobbyId, dialog.draft) }
    }

    // ---- removing ----------------------------------------------------------------------------

    /** Removed and saved at once; the snackbar's Undo puts it back with level, note and star. */
    private fun removeWithUndo(hobbyId: String) {
        val list = state.value.ownHobbies.list
        val index = list.indexOfFirst { it.hobbyId == hobbyId }
        if (index < 0) return
        val removed = list[index]
        change { it.remove(hobbyId) }
        viewModelScope.launch {
            val name = catalog.firstOrNull { it.id == hobbyId }?.names?.nameFor(language).orEmpty()
            SnackbarManager.showMessage(
                message = getString(Res.string.hobby_removed, name),
                action = SnackbarManager.SnackbarAction(
                    label = getString(Res.string.undo),
                    onClick = { change { it.restore(removed, index) } },
                ),
            )
        }
    }

    // ---- saving ------------------------------------------------------------------------------

    private fun change(transform: (OwnHobbies) -> OwnHobbies) {
        _state.update { it.copy(ownHobbies = transform(it.ownHobbies)) }
        refreshRows()
        viewModelScope.launch { saveLatest() }
    }

    private suspend fun saveLatest() = saveLock.withLock {
        val toSave = state.value.ownHobbies
        if (toSave == lastSaved) return@withLock
        hobbyRepository.setOwnHobbies(toSave.list).reportErrorTo(errorChannel)
            .onSuccess { stored ->
                lastSaved = OwnHobbies(stored)
                // Take the server's copy (trimmed notes) unless the user changed something meanwhile
                if (state.value.ownHobbies == toSave) _state.update { it.copy(ownHobbies = lastSaved) }
            }
            .onError { _state.update { it.copy(ownHobbies = lastSaved) } }
        refreshRows()
    }

    // ---- state helpers -----------------------------------------------------------------------

    private fun refreshRows() {
        val catalogById = catalog.associateBy { it.id }
        _state.update { it.copy(rows = it.ownHobbies.list.toProfileHobbies(catalogById, viewerHobbyIds = emptySet()).all) }
    }

    private fun refreshPicker() {
        updateDialog<MyHobbiesDialog.Picker> { picker ->
            picker.copy(
                suggestions = hobbySuggestions(
                    catalog = catalog,
                    ownHobbyIds = state.value.ownHobbies.ids,
                    friendCounts = friendCounts,
                    query = picker.query,
                    language = language,
                ),
                canCreate = picker.query.isNotBlank() && !hasHobbyNamed(catalog, picker.query),
            )
        }
    }

    private fun ownHobby(hobbyId: String): UserHobby? =
        state.value.ownHobbies.list.firstOrNull { it.hobbyId == hobbyId }

    private fun closeDialog() = _state.update { it.copy(dialog = null) }

    /** Changes the open dialog when it is a [D]; any other dialog stays as it is. */
    private inline fun <reified D : MyHobbiesDialog> updateDialog(crossinline transform: (D) -> MyHobbiesDialog) {
        _state.update { state ->
            val dialog = state.dialog as? D ?: return@update state
            state.copy(dialog = transform(dialog))
        }
    }
}

private fun MyHobbiesDialog.CreateHobby.withName(field: CreateNameField, value: String): MyHobbiesDialog.CreateHobby =
    when (field) {
        CreateNameField.ENGLISH -> copy(nameEnglish = value)
        CreateNameField.GERMAN -> copy(nameGerman = value)
        CreateNameField.ITALIAN -> copy(nameItalian = value)
        CreateNameField.VORI -> copy(nameVori = value)
    }
