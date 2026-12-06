package org.lerchenflo.schneaggchatv3mp.login.presentation.emailverifiedcheck

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.ChangeDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.emailProviderWarning
import org.lerchenflo.schneaggchatv3mp.sharedUi.loading.RoundLoadingIndicator
import org.lerchenflo.schneaggchatv3mp.utilities.format.isEmailValid
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.change
import schneaggchatv3mp.composeapp.generated.resources.change_email
import schneaggchatv3mp.composeapp.generated.resources.email_check_hello
import schneaggchatv3mp.composeapp.generated.resources.email_check_loading_data
import schneaggchatv3mp.composeapp.generated.resources.email_provider_warning
import schneaggchatv3mp.composeapp.generated.resources.email_verify_resend
import schneaggchatv3mp.composeapp.generated.resources.email_verify_sent_to
import schneaggchatv3mp.composeapp.generated.resources.email_verify_spam_hint
import schneaggchatv3mp.composeapp.generated.resources.email_verify_title
import schneaggchatv3mp.composeapp.generated.resources.invalid_email
import schneaggchatv3mp.composeapp.generated.resources.logout

@Composable
fun EmailVerifiedCheckScreenRoot() {
    val viewModel: EmailVerifiedCheckViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state.userData == null || (state.userData != null && state.userData!!.emailVerifiedAt != null)) {
        EmailCheckLoadingIndicator(username = state.userData?.name)
    } else{
        EmailNotVerifiedScreen(
            state = state,
            onAction = viewModel::onAction
        )
    }
}

@Composable
fun EmailCheckLoadingIndicator(username: String? = null) {
    // Own user already synced -> a big full-screen greeting instead of the spinner
    Crossfade(
        targetState = username?.takeIf { it.isNotBlank() },
        modifier = Modifier.fillMaxSize()
    ) { greetedName ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (greetedName != null) {
                Text(
                    text = stringResource(Res.string.email_check_hello, greetedName),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RoundLoadingIndicator(
                        visible = true,
                        onClick = {},
                        size = 50.dp,
                        strokeWidth = 3.dp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(Res.string.email_check_loading_data),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}


/**
 * Waiting for the email to be confirmed: one box saying where the link went, a spam hint, Resend
 * once some time has passed and a small Log out. Confirming is picked up when the app comes back.
 */
@Composable
fun EmailNotVerifiedScreen(
    state: EmailVerifiedCheckState,
    onAction: (EmailVerifiedCheckAction) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(0.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
            ) {
                SentEmailCard(
                    email = state.currentEmail,
                    onChangeEmailClick = { onAction(EmailVerifiedCheckAction.OnChangeEmailStart) }
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = stringResource(Res.string.email_verify_spam_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Only after a while, so the first email has time to arrive
                AnimatedVisibility(visible = state.canResendEmail) {
                    OutlinedButton(
                        onClick = { onAction(EmailVerifiedCheckAction.OnResendEmailClick) },
                        enabled = !state.isResendingEmail,
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        if (state.isResendingEmail) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(text = stringResource(Res.string.email_verify_resend))
                        }
                    }
                }
            }

            TextButton(
                onClick = { onAction(EmailVerifiedCheckAction.OnLogoutClick) },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(text = stringResource(Res.string.logout))
            }
        }
    }

    if (state.showChangeEmailPopup) {
        val invalidEmailString = stringResource(Res.string.invalid_email)
        val providerWarningString = stringResource(Res.string.email_provider_warning)
        ChangeDialog(
            title = stringResource(Res.string.change_email),
            initialValue = state.userData?.email ?: state.currentEmail,
            onDismiss = { onAction(EmailVerifiedCheckAction.OnChangeEmailDismiss) },
            onConfirm = {
                onAction(EmailVerifiedCheckAction.OnChangeEmailText(it))
            },
            keyboardType = KeyboardType.Email,
            confirmButtonText = stringResource(Res.string.change),
            validator = { newValue ->
                if (!isEmailValid(newValue)) invalidEmailString else null
            },
            warningValidator = { newValue ->
                emailProviderWarning(newValue, providerWarningString)
            }
        )
    }
}

/** "Check your email" card: where the link went, an envelope and the change email link. */
@Composable
private fun SentEmailCard(
    email: String,
    onChangeEmailClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 8.dp)
    ) {
        Text(
            text = stringResource(Res.string.email_verify_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(Res.string.email_verify_sent_to),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = email,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
            Icon(
                imageVector = Icons.Outlined.MarkEmailUnread,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(56.dp)
            )
        }

        TextButton(
            onClick = onChangeEmailClick,
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Text(
                text = stringResource(Res.string.change_email),
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    apiLevel = 36
)
@Composable
private fun EmailnotverifiedPreview() {
    SchneaggchatTheme {
        EmailNotVerifiedScreen(
            state = EmailVerifiedCheckState(
                currentEmail = "Defaultemail@gmail.com",
                canResendEmail = true
            ),
            onAction = {  }
        )
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    apiLevel = 36
)
@Composable
private fun EmailCheckLoadingIndicatorPreview() {
    SchneaggchatTheme {
        EmailCheckLoadingIndicator()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    apiLevel = 36
)
@Composable
private fun EmailCheckLoadingIndicatorGreetingPreview() {
    SchneaggchatTheme {
        EmailCheckLoadingIndicator(username = "flo")
    }
}
