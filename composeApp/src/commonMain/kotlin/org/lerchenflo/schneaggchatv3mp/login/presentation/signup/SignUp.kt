package org.lerchenflo.schneaggchatv3mp.login.presentation.signup

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.BASE_SERVER_URL
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.getPrivacyPolicyUrl
import org.lerchenflo.schneaggchatv3mp.login.presentation.login.InputTextField
import org.lerchenflo.schneaggchatv3mp.sharedUi.EmailInputField
import org.lerchenflo.schneaggchatv3mp.sharedUi.PasswordRequirementChecklist
import org.lerchenflo.schneaggchatv3mp.sharedUi.SwipeableCardView
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.ImagePickPurpose
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.ImageSourcePickerDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.RoundPicturePicker
import org.lerchenflo.schneaggchatv3mp.utilities.format.findForbiddenPasswordParts
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.email
import schneaggchatv3mp.composeapp.generated.resources.password
import schneaggchatv3mp.composeapp.generated.resources.password_again
import schneaggchatv3mp.composeapp.generated.resources.phone_number
import schneaggchatv3mp.composeapp.generated.resources.signup_step_birthday_description
import schneaggchatv3mp.composeapp.generated.resources.signup_step_birthday_title
import schneaggchatv3mp.composeapp.generated.resources.signup_step_email_description
import schneaggchatv3mp.composeapp.generated.resources.signup_step_email_spam_hint
import schneaggchatv3mp.composeapp.generated.resources.signup_step_email_title
import schneaggchatv3mp.composeapp.generated.resources.signup_step_name_description
import schneaggchatv3mp.composeapp.generated.resources.signup_step_name_title
import schneaggchatv3mp.composeapp.generated.resources.signup_step_password_description
import schneaggchatv3mp.composeapp.generated.resources.signup_step_password_title
import schneaggchatv3mp.composeapp.generated.resources.signup_step_phone_description
import schneaggchatv3mp.composeapp.generated.resources.signup_step_phone_later
import schneaggchatv3mp.composeapp.generated.resources.signup_step_phone_title
import schneaggchatv3mp.composeapp.generated.resources.signup_step_picture_description
import schneaggchatv3mp.composeapp.generated.resources.signup_step_picture_title
import schneaggchatv3mp.composeapp.generated.resources.signup_step_skip
import schneaggchatv3mp.composeapp.generated.resources.signup_step_terms_description
import schneaggchatv3mp.composeapp.generated.resources.signup_step_terms_title
import schneaggchatv3mp.composeapp.generated.resources.username


@Composable
fun SignUpScreenRoot(loginIdentifier: String, loginPassword: String){
    val viewModel = koinViewModel<SignUpViewModel> { parametersOf(loginIdentifier, loginPassword) }
    val serverUrl by viewModel.serverUrl.collectAsStateWithLifecycle()

    SignUpScreen(
        onAction = viewModel::onAction,
        state = viewModel.state,
        serverUrl = serverUrl
    )
}

/** Account creation, one question per step; the steps are in [SignupStep] order. */
@Composable
fun SignUpScreen(
    modifier: Modifier = Modifier.fillMaxSize(),
    onAction : (SignupAction) -> Unit = {},
    state: SignupState = SignupState(),
    serverUrl: String = BASE_SERVER_URL // privacy policy link points to this server
){
    SchneaggchatTheme {
        var showImagePickerDialog by remember { mutableStateOf(false) }
        val passwordRetypeFocus = remember { FocusRequester() }

        SwipeableCardView(
            onFinished = { onAction(SignupAction.OnSignUpButtonPress) },
            onBack = { onAction(SignupAction.OnBackClicked) },
            finishEnabled = state.isInputComplete(),
            backEnabled = !state.isLoading, //disable back navigation when the account create request is in progress
            isLoading = state.isLoading,
            canContinue = { page ->
                SignupStep.entries.getOrNull(page)?.let { state.canContinue(it) } ?: false
            },
            modifier = modifier
        ) {
            // SignupStep.NAME
            CardItem(
                title = stringResource(Res.string.signup_step_name_title),
                description = stringResource(Res.string.signup_step_name_description),
                icon = Icons.Default.Person
            ) {
                InputTextField(
                    value = state.usernameState.text,
                    onValueChange = { onAction(SignupAction.OnUsernameTextChange(it)) },
                    label = stringResource(Res.string.username),
                    hint = stringResource(Res.string.username),
                    errortext = state.usernameState.errorMessage,
                    imeAction = ImeAction.Done,
                    keyboardType = KeyboardType.Text,
                    contentType = ContentType.NewUsername,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // SignupStep.BIRTHDAY
            CardItem(
                title = stringResource(Res.string.signup_step_birthday_title),
                description = stringResource(Res.string.signup_step_birthday_description),
                icon = Icons.Default.Cake
            ) {
                BirthdayStepContent(
                    birthday = state.gebiDate,
                    errorText = state.gebiErrorText,
                    onDateSelected = { onAction(SignupAction.OnGebiDateChange(it)) }
                )
            }

            // SignupStep.EMAIL
            CardItem(
                title = stringResource(Res.string.signup_step_email_title),
                description = stringResource(Res.string.signup_step_email_description),
                icon = Icons.Default.Email
            ) {
                EmailInputField(
                    text = state.emailState.text,
                    onValueChange = { onAction(SignupAction.OnEmailTextChange(it)) },
                    label = stringResource(Res.string.email),
                    hint = stringResource(Res.string.email),
                    errortext = state.emailState.errorMessage,
                    imeAction = ImeAction.Done,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                SignupInfoHint(text = stringResource(Res.string.signup_step_email_spam_hint))
            }

            // SignupStep.PHONE - optional, the button says Skip while the field is empty
            CardItem(
                title = stringResource(Res.string.signup_step_phone_title),
                description = stringResource(Res.string.signup_step_phone_description),
                icon = Icons.Default.Phone,
                continueText = if (state.phoneNumberState.text.isBlank()) stringResource(Res.string.signup_step_skip) else null
            ) {
                InputTextField(
                    value = state.phoneNumberState.text,
                    onValueChange = { onAction(SignupAction.OnPhoneNumberTextChange(it)) },
                    label = stringResource(Res.string.phone_number),
                    hint = stringResource(Res.string.phone_number),
                    errortext = state.phoneNumberState.errorMessage,
                    imeAction = ImeAction.Done,
                    keyboardType = KeyboardType.Phone,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = stringResource(Res.string.signup_step_phone_later),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            // SignupStep.PICTURE
            CardItem(
                title = stringResource(Res.string.signup_step_picture_title),
                description = stringResource(Res.string.signup_step_picture_description),
                icon = Icons.Default.PhotoCamera
            ) {
                RoundPicturePicker(
                    picture = state.profilePic,
                    errorText = state.profilePicErrorText,
                    onPickClick = { showImagePickerDialog = true }
                )
            }

            // SignupStep.PASSWORD
            CardItem(
                title = stringResource(Res.string.signup_step_password_title),
                description = stringResource(Res.string.signup_step_password_description),
                icon = Icons.Default.Lock
            ) {
                val errorColor = MaterialTheme.colorScheme.error
                InputTextField(
                    value = state.passwordState.text,
                    onValueChange = { onAction(SignupAction.OnPasswordTextChange(it, false)) },
                    label = stringResource(Res.string.password),
                    hint = stringResource(Res.string.password),
                    errortext = state.passwordState.errorMessage,
                    imeAction = ImeAction.Next,
                    keyboardType = KeyboardType.Password,
                    contentType = ContentType.NewPassword,
                    nextFocusRequester = passwordRetypeFocus,
                    visiblePasswordTransformation = remember(errorColor) { ForbiddenPasswordPartsTransformation(errorColor) },
                    modifier = Modifier.fillMaxWidth()
                )

                PasswordRequirementChecklist(
                    checks = state.passwordRequirementChecks(),
                    modifier = Modifier.padding(top = 12.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                InputTextField(
                    value = state.passwordRetypeState.text,
                    onValueChange = { onAction(SignupAction.OnPasswordTextChange(it, true)) },
                    label = stringResource(Res.string.password_again),
                    hint = stringResource(Res.string.password),
                    errortext = state.passwordRetypeState.errorMessage,
                    imeAction = ImeAction.Done,
                    keyboardType = KeyboardType.Password,
                    contentType = ContentType.NewPassword,
                    focusRequester = passwordRetypeFocus,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // SignupStep.TERMS - has its own Create account button right under the checkbox
            CardItem(
                title = stringResource(Res.string.signup_step_terms_title),
                description = stringResource(Res.string.signup_step_terms_description),
                showContinueButton = false,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TermsStepContent(
                    accepted = state.agbsAccepted,
                    errorText = state.agbsErrorText,
                    privacyPolicyUrl = getPrivacyPolicyUrl(serverUrl),
                    onAcceptedChange = { onAction(SignupAction.OnAgbChecked(it)) },
                    createEnabled = state.isInputComplete(),
                    isLoading = state.isLoading,
                    onCreateClick = { onAction(SignupAction.OnSignUpButtonPress) }
                )
            }
        }

        ImageSourcePickerDialog(
            visible = showImagePickerDialog,
            purpose = ImagePickPurpose.ROUND_PICTURE,
            onImagesPicked = { photos, _ -> photos.firstOrNull()?.let { onAction(SignupAction.OnProfilepicSelected(it)) } },
            onDismiss = { showImagePickerDialog = false }
        )
    }
}

/** Shows the easy to guess parts of a visible password in [color], found by [findForbiddenPasswordParts]. The password itself stays as typed. */
private class ForbiddenPasswordPartsTransformation(private val color: Color) : OutputTransformation {

    override fun TextFieldBuffer.transformOutput() {
        findForbiddenPasswordParts(asCharSequence().toString()).forEach { part ->
            addStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold), part.range.first, part.range.last + 1)
        }
    }
}

@Preview
@Composable
private fun SignUpScreenPreview() {
    SignUpScreen(
        state = SignupState(
            usernameState = InputfieldState(text = "alex_r")
        )
    )
}
