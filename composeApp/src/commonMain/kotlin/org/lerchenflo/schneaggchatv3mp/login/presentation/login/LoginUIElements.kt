package org.lerchenflo.schneaggchatv3mp.login.presentation.login

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.rememberDelayedFieldError
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.rememberSyncedTextFieldState
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.login
import schneaggchatv3mp.composeapp.generated.resources.login_username_or_email
import schneaggchatv3mp.composeapp.generated.resources.loginsubtitle
import schneaggchatv3mp.composeapp.generated.resources.password
import schneaggchatv3mp.composeapp.generated.resources.password_forgotten
import schneaggchatv3mp.composeapp.generated.resources.sign_up

@Composable
fun InputTextField(
    value: String,
    onValueChange: (String) -> Unit = {},
    label: String,
    hint: String,
    errortext: String? = null,
    imeAction: ImeAction = ImeAction.Default,
    keyboardType: KeyboardType = KeyboardType.Unspecified,
    onDoneClick: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    nextFocusRequester: FocusRequester? = null,
    tooltip: String? = null,
    // What the field holds for password managers (autofill and saving logins), null: nothing to fill
    contentType: ContentType? = null,
    modifier: Modifier = Modifier,
    maxLines: Int = 100
) {
    var isPasswordVisible by remember {
        mutableStateOf(false)
    }

    // The error shows only after a 1 s typing pause or when the field loses focus
    val delayedError = rememberDelayedFieldError(value)
    val visibleError = errortext?.takeIf { delayedError.canShow }

    Column(
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
            if (tooltip != null) {
                Spacer(modifier = Modifier.width(4.dp))
                TooltipIconButton(tooltip)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        // build the field modifier conditionally (only attach focusRequester if provided)
        var fieldModifier = Modifier.fillMaxWidth()
        if (focusRequester != null) {
            fieldModifier = fieldModifier.focusRequester(focusRequester)
        }
        if (contentType != null) {
            fieldModifier = fieldModifier.semantics { this.contentType = contentType }
        }
        fieldModifier = fieldModifier.onFocusChanged { delayedError.onFocusChanged(it.hasFocus) }
        fieldModifier = fieldModifier.onPreviewKeyEvent { keyEvent ->
            // desktop Tab handling
            if (keyEvent.type == KeyEventType.KeyDown) {
                when (keyEvent.key) {
                    Key.Tab -> {
                        nextFocusRequester?.requestFocus()
                        true
                    }
                    Key.Enter -> {
                        if(imeAction == ImeAction.Next){
                            nextFocusRequester?.requestFocus()
                            true
                        }else if(imeAction == ImeAction.Done){
                            onDoneClick()
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            } else {
                false
            }
        }

        val textFieldState = rememberSyncedTextFieldState(value, onValueChange)
        val colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        )
        val placeholder: @Composable () -> Unit = {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        val keyboardOptions = KeyboardOptions.Default.copy(
            imeAction = imeAction,
            keyboardType = keyboardType,
            capitalization = if(keyboardType == KeyboardType.Email) KeyboardCapitalization.None else KeyboardCapitalization.Unspecified,
            autoCorrectEnabled = keyboardType != KeyboardType.Email
        )
        val onKeyboardAction = KeyboardActionHandler { performDefaultAction ->
            when (imeAction) {
                ImeAction.Next -> nextFocusRequester?.requestFocus()
                ImeAction.Done -> onDoneClick()
                else -> performDefaultAction()
            }
        }
        val shape = RoundedCornerShape(10.dp)

        if (keyboardType == KeyboardType.Password) {
            OutlinedSecureTextField(
                state = textFieldState,
                modifier = fieldModifier,
                textObfuscationMode = if (isPasswordVisible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                textObfuscationCharacter = '*',
                colors = colors,
                isError = visibleError != null,
                placeholder = placeholder,
                textStyle = MaterialTheme.typography.bodyLarge,
                shape = shape,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onKeyboardAction,
                trailingIcon = {
                    IconButton(
                        onClick = {
                            isPasswordVisible = !isPasswordVisible
                        },
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                    ){
                        when {
                            isPasswordVisible -> {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = "Hide password"
                                )
                            }
                            !isPasswordVisible -> {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = "Show password"
                                )
                            }
                        }
                    }
                }
            )
        } else {
            OutlinedTextField(
                state = textFieldState,
                modifier = fieldModifier,
                lineLimits = if (maxLines == 1) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(maxHeightInLines = maxLines),
                colors = colors,
                isError = visibleError != null,
                placeholder = placeholder,
                textStyle = MaterialTheme.typography.bodyLarge,
                shape = shape,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onKeyboardAction,
            )
        }

        if (visibleError != null){
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = visibleError,
                color = MaterialTheme.colorScheme.error
            )
        }
    }

}



@Composable
fun ClickableLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
){
    Text(
        text = text,
        modifier = modifier
            .clickable(onClick = onClick),
        style = MaterialTheme.typography.titleSmall,
        textAlign = TextAlign.Center
    )
}

@Composable
fun LoginHeaderText(
    alignment: Alignment.Horizontal = Alignment.Start,
    modifier: Modifier = Modifier
){
    Column(
        modifier = modifier,
        horizontalAlignment = alignment
    ) {
        Text(
            text = stringResource(Res.string.login),
            style = MaterialTheme.typography.titleLarge
        )

        Text(
            text = stringResource(Res.string.loginsubtitle),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}



@Composable
fun LoginFormSection(
    usernameText: String,
    onusernameTextChange: (String) -> Unit,
    passwordText: String,
    onPasswordTextChange: (String) -> Unit,
    onLoginButtonClick: () -> Unit,
    onSignupButtonClick: () -> Unit,
    loginbuttondisabled: Boolean = false,
    loginbuttonloading: Boolean = false,
    usernameFocusRequester: FocusRequester,
    passwordFocusRequester: FocusRequester,
    loginFocusRequester: FocusRequester,

    onPasswordForgotClick: () -> Unit,

    modifier: Modifier = Modifier
){
    Column(
        modifier = modifier
    ) {
        InputTextField(
            value = usernameText,
            onValueChange = onusernameTextChange,
            label = stringResource(Res.string.login_username_or_email),
            hint = stringResource(Res.string.login_username_or_email),
            imeAction = ImeAction.Next,
            keyboardType = KeyboardType.Text,
            errortext = null,
            contentType = ContentType.Username + ContentType.EmailAddress,
            focusRequester = usernameFocusRequester,
            nextFocusRequester = passwordFocusRequester,
            modifier = Modifier
                .fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        InputTextField(
            value = passwordText,
            onValueChange = onPasswordTextChange,
            label = stringResource(Res.string.password),
            hint = stringResource(Res.string.password),
            imeAction = ImeAction.Done,
            keyboardType = KeyboardType.Password,
            contentType = ContentType.Password,
            focusRequester = passwordFocusRequester,
            nextFocusRequester = loginFocusRequester,
            onDoneClick = onLoginButtonClick, // bei done drucka direkt login
            modifier = Modifier
                .fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(2.dp))

        //Password forgotten
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically

        ) {

            Spacer(
                modifier = Modifier
                    .weight(1f)
            )
            Text(
                text = stringResource(Res.string.password_forgotten),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .clickable {
                        onPasswordForgotClick()
                    }
                    .padding(4.dp),
                textAlign = TextAlign.Center,
                fontSize = 10.sp
            )

        }

        Spacer(modifier = Modifier.height(16.dp))

        NormalButton(
            text = stringResource(Res.string.login),
            onClick = onLoginButtonClick,
            disabled = loginbuttondisabled,
            isLoading = loginbuttonloading,
            focusRequester = loginFocusRequester,
            modifier = Modifier
                .fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))


        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically

        ) {

            Spacer(
                modifier = Modifier
                    .weight(0.5f)
            )
            Text(
                text = stringResource(Res.string.sign_up),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable {
                        onSignupButtonClick()
                    }
                    .padding(4.dp),
                textAlign = TextAlign.Center
            )
            Spacer(
                modifier = Modifier
                    .weight(0.5f)
            )
        }

    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TooltipIconButton(tooltip: String) {
    val tooltipState = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            positioning = TooltipAnchorPosition.Above,
            spacingBetweenTooltipAndAnchor = 12.dp
        ),
        tooltip = {
            PlainTooltip {
                Text(tooltip)
            }
        },
        state = tooltipState
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = "Tooltip",
            modifier = Modifier
                .size(16.dp)
                .clickable {
                    scope.launch {
                        if (tooltipState.isVisible) {
                            tooltipState.dismiss()
                        }else tooltipState.show()
                    }
                },
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        )
    }
}