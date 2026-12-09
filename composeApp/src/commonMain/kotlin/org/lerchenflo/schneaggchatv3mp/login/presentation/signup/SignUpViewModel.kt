package org.lerchenflo.schneaggchatv3mp.login.presentation.signup

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ismoy.imagepickerkmp.extensions.loadBytes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.BASE_SERVER_URL
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.domain.EmptyDataResult
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.isSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.onError
import org.lerchenflo.schneaggchatv3mp.app.domain.onSuccess
import org.lerchenflo.schneaggchatv3mp.app.domain.reportErrorTo
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.login.domain.AuthRepository
import org.lerchenflo.schneaggchatv3mp.login.presentation.toLoginErrorEvent
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.utilities.device.LanguageService
import org.lerchenflo.schneaggchatv3mp.utilities.format.containsForbiddenPasswordPattern
import org.lerchenflo.schneaggchatv3mp.utilities.format.isEmailValid
import org.lerchenflo.schneaggchatv3mp.utilities.format.isPhoneNumberValid
import org.lerchenflo.schneaggchatv3mp.utilities.format.toStringResource
import org.lerchenflo.schneaggchatv3mp.utilities.format.validateUsername
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cannot_be_empty
import schneaggchatv3mp.composeapp.generated.resources.invalid_email
import schneaggchatv3mp.composeapp.generated.resources.invalid_phone_number
import schneaggchatv3mp.composeapp.generated.resources.must_be_accepted
import schneaggchatv3mp.composeapp.generated.resources.password_needs_to_be_the_same
import schneaggchatv3mp.composeapp.generated.resources.requirement_forbidden
import schneaggchatv3mp.composeapp.generated.resources.you_need_to_select_a_profilepicture


class SignUpViewModel(
    private val errorChannel: ErrorChannel,
    private val dataSyncCoordinator: DataSyncCoordinator,
    private val authRepository: AuthRepository,
    private val navigator: Navigator,
    private val pictureManager: PictureManager,
    private val loggingRepository: Logger,
    private val languageService: LanguageService,
    settingsRepository: SettingsRepository,
    // What was typed on the login screen (Route.SignUp); "@" in the identifier means an email
    loginIdentifier: String,
    loginPassword: String,
): ViewModel() {

    var state by mutableStateOf(SignupState())
        private set

    /** The saved server URL; the privacy policy link opens this server's page. */
    val serverUrl: StateFlow<String> = settingsRepository.getServerUrlFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, BASE_SERVER_URL)

    init {
        fillFromLogin(loginIdentifier, loginPassword)
    }

    /** Puts the login form into the matching fields (an identifier with "@" is the email); the repeat password stays empty. */
    private fun fillFromLogin(identifier: String, password: String) {
        when {
            identifier.isBlank() -> Unit
            identifier.contains('@') -> onAction(SignupAction.OnEmailTextChange(identifier))
            else -> onAction(SignupAction.OnUsernameTextChange(identifier))
        }
        if (password.isNotEmpty()) onAction(SignupAction.OnPasswordTextChange(password, retrypasswordfield = false))
    }


    fun onAction(action: SignupAction){
        viewModelScope.launch {
            when(action){
                is SignupAction.OnUsernameTextChange -> {
                    state = state.copy(
                        usernameState = state.usernameState.copy(
                            text = action.newText,
                            errorMessage = validateUsername(action.newText)?.let { getString(it.toStringResource()) }
                        )
                    )
                }

                is SignupAction.OnEmailTextChange -> {
                    state = state.copy(
                        emailState = state.emailState.copy(
                            text = action.newText,
                            errorMessage = if (isEmailValid(action.newText)) null else getString(Res.string.invalid_email)
                        )
                    )
                }
                is SignupAction.OnPhoneNumberTextChange -> {
                    state = state.copy(
                        phoneNumberState = state.phoneNumberState.copy(
                            text = action.newText,
                            //Optional field - blank is valid
                            errorMessage = if (action.newText.isBlank() || isPhoneNumberValid(action.newText)) null else getString(Res.string.invalid_phone_number)
                        )
                    )
                }
                is SignupAction.OnPasswordTextChange -> {
                    state = if (!action.retrypasswordfield) {

                        // The rules show as a live checklist; only an easy to guess part ("123",
                        // "qwerty") shows as a message under the field
                        val errormessage = if (containsForbiddenPasswordPattern(action.newText)) {
                            getString(Res.string.requirement_forbidden)
                        } else null


                        state.copy(
                            passwordState = state.passwordState.copy(
                                text = action.newText,
                                errorMessage = errormessage
                            ),
                            // The match error depends on both fields, so a change here re-checks the retype field too
                            passwordRetypeState = state.passwordRetypeState.copy(
                                errorMessage = passwordMismatchError(
                                    password = action.newText,
                                    retype = state.passwordRetypeState.text
                                )
                            )
                        )
                    }else {
                        state.copy(
                            passwordRetypeState = state.passwordRetypeState.copy(
                                text = action.newText,
                                errorMessage = passwordMismatchError(
                                    password = state.passwordState.text,
                                    retype = action.newText
                                )
                            )
                        )
                    }
                }

                is SignupAction.OnAgbChecked -> {
                    state = state.copy(
                        agbsAccepted = action.checked,
                        agbsErrorText = if (action.checked) null else getString(Res.string.must_be_accepted)
                    )

                }

                is SignupAction.OnGebiDateChange -> {
                    println("On gebi date change")
                    state = state.copy(
                        gebiDate = action.newDate,
                        gebiErrorText = null
                    )
                }

                is SignupAction.OnProfilepicSelected -> {
                    CoroutineScope(Dispatchers.Default).launch{ //Use one core
                        val bytearrayfullsize = action.profilePicResult
                            .loadBytes()

                        val bytearray = pictureManager.downscaleImage(bytearrayfullsize)

                        state = state.copy(
                            profilePic = bytearray,
                            profilePicErrorText = null
                        )

                    }
                }


                SignupAction.OnSignUpButtonPress -> {
                    signup()
                }

                SignupAction.OnBackClicked -> {
                    viewModelScope.launch {
                        navigator.navigate(Route.Login)
                    }
                }
            }
        }

    }

    private suspend fun checkenableCreateButton(): Boolean {
        if (state.isInputComplete()) return true

        // Load error strings once
        val cannotBeEmptyError = getString(Res.string.cannot_be_empty)
        val mustBeAcceptedError = getString(Res.string.must_be_accepted)
        val mustSetProfilepicError = getString(Res.string.you_need_to_select_a_profilepicture)

        println("Gebidate null: ${state.gebiDate == null}\ngebidate error: ${state.gebiErrorText}")

        // Update all errors in a single state copy - REMOVED runBlocking
        state = state.copy(
            usernameState = if (!state.usernameState.isCorrect()) {
                state.usernameState.copy(errorMessage = cannotBeEmptyError)
            } else {
                state.usernameState
            },
            passwordState = if (!state.passwordState.isCorrect()) {
                state.passwordState.copy(errorMessage = cannotBeEmptyError)
            } else {
                state.passwordState
            },
            passwordRetypeState = if (!state.passwordRetypeState.isCorrect()) {
                state.passwordRetypeState.copy(errorMessage = cannotBeEmptyError)
            } else {
                state.passwordRetypeState
            },
            emailState = if (!state.emailState.isCorrect()) {
                state.emailState.copy(errorMessage = cannotBeEmptyError)
            } else {
                state.emailState
            },
            // Fix: Always set error if gebiDate is null, clear if not
            gebiErrorText = if (state.gebiDate == null) cannotBeEmptyError else null,
            // Fix: Always set error if profilePic is null, clear if not
            profilePicErrorText = if (state.profilePic == null) mustSetProfilepicError else null,
            // Fix: Always set error if agbs not accepted, clear if accepted
            agbsErrorText = if (!state.agbsAccepted) mustBeAcceptedError else null
        )

        println("Setting errors finished: $state")

        return false
    }






    // True once the server has created the account. A retry then only logs in, so an answer lost on
    // a bad connection can't make the next tap fail with "already exists".
    private var accountCreated = false

    fun signup() {

        viewModelScope.launch {
            // Set the guard synchronously, before any suspend call, so a second
            // near-simultaneous tap can't slip through while this coroutine is
            // still suspended inside checkenableCreateButton() below.
            if (state.isLoading) return@launch
            state = state.copy(isLoading = true)

            var leavingScreen = false
            try {
                if (!checkenableCreateButton()) return@launch

                if (state.isInputComplete()) {
                    leavingScreen = createAccountAndLogIn()
                }

            } catch (e: Exception) {
                ensureActive()
                loggingRepository.logWarning("Signup failed: ${e.message}")
            } finally {
                // Stays loading while leaving for the email screen, so nothing can be sent again
                if (!leavingScreen) {
                    state = state.copy(isLoading = false)
                }
            }
        }

    }

    /** Creates the account (unless an earlier try already did) and logs in; true once logged in. */
    private suspend fun createAccountAndLogIn(): Boolean {
        if (!accountCreated) {
            val creation = createAccount()
            if (creation is DataResult.Error) {
                // "Already exists" can be the user's own account from an earlier try whose answer
                // got lost: if the entered name and password log in, it is theirs
                if (creation.error is DataError.Conflict && logIn().isSuccess) {
                    continueToEmailCheck()
                    return true
                }
                creation.reportErrorTo(errorChannel)
                return false
            }
            accountCreated = true
        }

        var loggedIn = false
        logIn()
            .onError { errorChannel.sendErrorSuspend(it.toLoginErrorEvent()) }
            .onSuccess {
                loggedIn = true
                continueToEmailCheck()
            }
        return loggedIn
    }

    private suspend fun createAccount(): EmptyDataResult<DataError> = authRepository.createAccount(
        username = state.usernameState.text,
        email = state.emailState.text,
        password = state.passwordState.text,
        birthdate = state.gebiDate.toString(),
        profilePic = state.profilePic!!,
        phoneNumber = state.phoneNumberState.text.takeIf { it.isNotBlank() },
        language = languageService.getCurrentLanguage().name,
    )

    private suspend fun logIn() = authRepository.login(state.usernameState.text, state.passwordState.text)

    private fun continueToEmailCheck() {
        // UNDISPATCHED: the sync is started before the navigation below can clear
        // this ViewModel; it then runs in the app-wide scope (plan R2).
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            dataSyncCoordinator.dataSync(reason = "signUpSuccess")
        }
        viewModelScope.launch {
            navigator.navigate(Route.EmailVerifiedCheck, navigationOptions = Navigator.NavigationOptions(exitAllPreviousScreens = true))
        }
    }

    /** "Passwords must match" once the retype field has text and differs from the password, else null. */
    private suspend fun passwordMismatchError(password: String, retype: String): String? =
        if (retype.isEmpty() || retype == password) null else getString(Res.string.password_needs_to_be_the_same)

}