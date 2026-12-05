package org.lerchenflo.schneaggchatv3mp.chat.presentation.chatselector

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.SearchPillTextField
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.UserButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.filter
import schneaggchatv3mp.composeapp.generated.resources.search_friend
import schneaggchatv3mp.composeapp.generated.resources.send_to


// This is a stripped down version of ChatSelector when sharing over Schneaggchat to select a chat

@Composable
fun MessageChatSelector(
    modifier: Modifier = Modifier
) {
    val chatSelectorViewModel = koinViewModel<ChatSelectorViewModel>()

    val availablegegners by chatSelectorViewModel.chatSelectorState.collectAsStateWithLifecycle(emptyList())
    val searchterm by chatSelectorViewModel.searchTerm.collectAsStateWithLifecycle()
    val highlightTodaysTimestamp by chatSelectorViewModel.highlightTodaysTimestamp.collectAsStateWithLifecycle()

    // System back cancels the share too, same as the back arrow
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        onBackCompleted = chatSelectorViewModel::onBackClick
    )

    SessionCache.authStateValue // reactive read: recompose once autologin finishes instead of staying blank
    val ownId = SessionCache.requireLoggedIn()?.userId ?: return


    Column(
        modifier = modifier
    ) {
        ActivityTitle(
            title = stringResource(Res.string.send_to),
            onBackClick = chatSelectorViewModel::onBackClick
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {



            SearchPillTextField(
                value = searchterm,
                onValueChange = { chatSelectorViewModel.updateSearchterm(it) },
                placeholder = stringResource(Res.string.search_friend),
                modifier = Modifier.weight(1f),
            )

            Spacer(Modifier.width(10.dp))

            var filterDropdownExpanded by remember { mutableStateOf(false) }

            Box {
                Icon(
                    imageVector = Icons.Default.FilterAlt,
                    contentDescription = stringResource(Res.string.filter),
                    modifier = Modifier
                        .size(30.dp)
                        .clickable { filterDropdownExpanded = true },
                    tint = MaterialTheme.colorScheme.onSurface

                )
                DropdownMenu(
                    expanded = filterDropdownExpanded,
                    onDismissRequest = { filterDropdownExpanded = false }
                ) {
                    ChatFilter.entries.forEach { filter ->
                        DropdownMenuItem(
                            text = {
                                Row{
                                    Icon(
                                        imageVector = filter.getIcon(),
                                        contentDescription = filter.toUiText().asString(),
                                        tint = if(chatSelectorViewModel.filter.value == filter)
                                            MaterialTheme.colorScheme.primary
                                        else
                                            MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = filter.toUiText().asString()
                                    )
                                }
                            },
                            onClick = {
                                filterDropdownExpanded = false
                                chatSelectorViewModel.updateFilter(filter)
                            }
                        )
                    }
                }
            }
        }

        val liststate = rememberLazyListState()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = 16.dp
            ),
            state = liststate
        ) {
            items(
                items = availablegegners,
                key = { it.id }
            ) { gegner ->

                UserButton(
                    chat = gegner,
                    useOnClickGes = true,
                    lastMessage = gegner.lastMessage,
                    onClickGes = { chatSelectorViewModel.onChatSelectedWithMessage(gegner) },
                    showPin = true,
                    highlightTodaysTimestamp = highlightTodaysTimestamp,
                    ownId = ownId

                )
                HorizontalDivider(
                    thickness = 0.5.dp
                )

            }
        }

    }

}