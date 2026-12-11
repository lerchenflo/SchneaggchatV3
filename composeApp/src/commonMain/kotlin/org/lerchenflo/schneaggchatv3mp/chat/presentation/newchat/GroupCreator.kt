@file:OptIn(ExperimentalMaterial3Api::class)

package org.lerchenflo.schneaggchatv3mp.chat.presentation.newchat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.lerchenflo.schneaggchatv3mp.login.presentation.login.InputTextField
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsSwitch
import org.lerchenflo.schneaggchatv3mp.sharedUi.SwipeableCardView
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.ImagePickPurpose
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.ImageSourcePickerDialog
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.RoundPicturePicker
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.MemberSelector
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.create_group
import schneaggchatv3mp.composeapp.generated.resources.group_description
import schneaggchatv3mp.composeapp.generated.resources.group_fork
import schneaggchatv3mp.composeapp.generated.resources.group_fork_members_description
import schneaggchatv3mp.composeapp.generated.resources.group_members_can_add_info
import schneaggchatv3mp.composeapp.generated.resources.group_members_can_add_label
import schneaggchatv3mp.composeapp.generated.resources.group_name
import schneaggchatv3mp.composeapp.generated.resources.group_step_members_description
import schneaggchatv3mp.composeapp.generated.resources.group_step_members_title
import schneaggchatv3mp.composeapp.generated.resources.group_step_name_description
import schneaggchatv3mp.composeapp.generated.resources.group_step_name_title
import schneaggchatv3mp.composeapp.generated.resources.group_step_picture_description
import schneaggchatv3mp.composeapp.generated.resources.group_step_picture_title

@Composable
fun GroupCreatorScreenRoot(
    forkFromChatId: String?,
){
    val viewModel = koinViewModel<GroupCreatorViewModel> { parametersOf(forkFromChatId) }
    GroupCreatorScreen(
        onAction = viewModel::onAction,
        state = viewModel.state,
        isFork = forkFromChatId != null,
    )
}


@Composable
private fun GroupCreatorScreen(
    onAction: (GroupCreatorAction) -> Unit,
    state: GroupCreatorState,
    isFork: Boolean,
) {

    var showImagePickerDialog by remember { mutableStateOf(false) }

    SwipeableCardView(
        onFinished = {
            onAction(GroupCreatorAction.createGroup)
        },
        modifier = Modifier.fillMaxSize(),
        onBack = { onAction(GroupCreatorAction.navigateBack) },
        finishEnabled = state.creationPermitted,
        backEnabled = !state.isLoading, //disable back navigation when the group create request is in progress
        isLoading = state.isLoading,
        canContinue = { page ->
            GroupCreatorStep.entries.getOrNull(page)?.let { state.canContinue(it) } ?: false
        }
    ){
        // GroupCreatorStep.MEMBERS - MemberSelector scrolls its own LazyColumn
        CardItem(
            scrollable = false,
            title = stringResource(if (isFork) Res.string.group_fork else Res.string.group_step_members_title),
            description = stringResource(
                if (isFork) Res.string.group_fork_members_description else Res.string.group_step_members_description
            ),
            icon = Icons.Default.Groups
        ) {
            MemberSelector(
                availableUsers = state.availableUsers,
                selectedUsers = state.selectedUsers,
                searchTerm = state.searchterm,
                onSearchTermChange = {onAction(GroupCreatorAction.updateSearchterm(it))},
                onUserSelected = { onAction(GroupCreatorAction.addGroupMember(it)) },
                onUserDeselected = { onAction(GroupCreatorAction.removeGroupMember(it)) },
                isSelected = state::isSelected,
                modifier = Modifier.fillMaxSize()
            )
        }

        // GroupCreatorStep.DETAILS - name, description and who may add people
        CardItem(
            title = stringResource(Res.string.group_step_name_title),
            description = stringResource(Res.string.group_step_name_description),
            icon = Icons.Default.Edit
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                InputTextField(
                    value = state.groupname.text,
                    onValueChange = {onAction(GroupCreatorAction.updateGroupname(it))},
                    label = stringResource(Res.string.group_name),
                    hint = stringResource(Res.string.group_name),
                    errortext = state.groupname.errorMessage,
                    imeAction = ImeAction.Next,
                    maxLines = 1
                )

                InputTextField(
                    value = state.groupdescription.text,
                    onValueChange = { onAction(GroupCreatorAction.updateGroupdescription(it)) },
                    label = stringResource(Res.string.group_description),
                    hint = stringResource(Res.string.group_description),
                )

                SettingsSwitch(
                    modifier = Modifier.fillMaxWidth(),
                    titletext = stringResource(Res.string.group_members_can_add_label),
                    infotext = stringResource(Res.string.group_members_can_add_info),
                    switchchecked = state.membersCanAdd,
                    onSwitchChange = { onAction(GroupCreatorAction.updateMembersCanAdd(it)) },
                    icon = null,
                    titleMaxLines = 2
                )
            }
        }

        // GroupCreatorStep.PICTURE - last step creates the group
        CardItem(
            title = stringResource(Res.string.group_step_picture_title),
            description = stringResource(Res.string.group_step_picture_description),
            icon = Icons.Default.PhotoCamera,
            continueText = stringResource(Res.string.create_group)
        ) {
            RoundPicturePicker(
                picture = state.profilepic,
                onPickClick = { showImagePickerDialog = true }
            )
        }
    }


    ImageSourcePickerDialog(
        visible = showImagePickerDialog,
        purpose = ImagePickPurpose.ROUND_PICTURE,
        onImagesPicked = { photos, _ -> photos.firstOrNull()?.let { onAction(GroupCreatorAction.updateProfilePic(it)) } },
        onDismiss = { showImagePickerDialog = false }
    )
}