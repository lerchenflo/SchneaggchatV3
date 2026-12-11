package org.lerchenflo.schneaggchatv3mp.settings.presentation.privacyandsecurity

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.utilities.format.getMissingPasswordRequirements
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.change
import schneaggchatv3mp.composeapp.generated.resources.change_password
import schneaggchatv3mp.composeapp.generated.resources.confirm_new_password
import schneaggchatv3mp.composeapp.generated.resources.current_password
import schneaggchatv3mp.composeapp.generated.resources.new_password
import schneaggchatv3mp.composeapp.generated.resources.password_needs_to_be_the_same

@Composable
fun ChangePasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (oldPassword: String, newPassword: String) -> Unit,
    isLoading: Boolean = false
) {
    val oldPasswordState = rememberTextFieldState()
    val newPasswordState = rememberTextFieldState()
    val confirmPasswordState = rememberTextFieldState()
    val oldPassword = oldPasswordState.text.toString()
    val newPassword = newPasswordState.text.toString()
    val confirmPassword = confirmPasswordState.text.toString()
    var showPassword by remember { mutableStateOf(false) }
    var missingRequirements by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(newPassword) {
        if (newPassword.isNotEmpty()) {
            missingRequirements = getMissingPasswordRequirements(newPassword)
        } else {
            missingRequirements = emptyList()
        }
    }

    val passwordsMatch = newPassword == confirmPassword
    val isFormValid = oldPassword.isNotEmpty() &&
            newPassword.isNotEmpty() &&
            confirmPassword.isNotEmpty() &&
            passwordsMatch &&
            missingRequirements.isEmpty() &&
            oldPassword != newPassword

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.change_password))
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedSecureTextField(
                    state = oldPasswordState,
                    label = { Text(stringResource(Res.string.current_password)) },
                    textObfuscationMode = if (showPassword) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.Password }
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedSecureTextField(
                    state = newPasswordState,
                    label = { Text(stringResource(Res.string.new_password)) },
                    textObfuscationMode = if (showPassword) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                    isError = newPassword.isNotEmpty() && missingRequirements.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.NewPassword }
                )

                if (newPassword.isNotEmpty() && missingRequirements.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = missingRequirements.joinToString("\n• ", prefix = "• "),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedSecureTextField(
                    state = confirmPasswordState,
                    label = { Text(stringResource(Res.string.confirm_new_password)) },
                    textObfuscationMode = if (showPassword) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                    isError = confirmPassword.isNotEmpty() && !passwordsMatch,
                    modifier = Modifier.fillMaxWidth().semantics { contentType = ContentType.NewPassword }
                )

                if (confirmPassword.isNotEmpty() && !passwordsMatch) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(Res.string.password_needs_to_be_the_same),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (isFormValid && !isLoading) {
                        onConfirm(oldPassword, newPassword)
                    }
                },
                enabled = isFormValid && !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(stringResource(Res.string.change))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text(stringResource(Res.string.cancel))
            }
        },
        shape = MaterialTheme.shapes.large
    )
}
