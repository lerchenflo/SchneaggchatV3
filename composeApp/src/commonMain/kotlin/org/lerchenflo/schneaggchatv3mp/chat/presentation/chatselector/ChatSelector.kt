package org.lerchenflo.schneaggchatv3mp.chat.presentation.chatselector

import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.TagFilterPicker
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.TagFilterSummary
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.ThumbsUpDown
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lerchenflo.taptarget.LocalTapTargetController
import io.github.lerchenflo.taptarget.tapTarget
import org.jetbrains.compose.resources.stringResource
import schneaggchatv3mp.composeapp.generated.resources.chat_tag_filter_empty
import schneaggchatv3mp.composeapp.generated.resources.chat_tag_filter_show_friends
import schneaggchatv3mp.composeapp.generated.resources.tag_filter_done
import schneaggchatv3mp.composeapp.generated.resources.tag_picker_friends_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.theme.warningColors
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListItem
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageSearchResult
import org.lerchenflo.schneaggchatv3mp.chat.domain.firstFriendChatWithMessages
import org.lerchenflo.schneaggchatv3mp.desktopupdate.presentation.desktopUpdateBannerItem
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapAvailability
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.RecapPalette
import org.lerchenflo.schneaggchatv3mp.getDonationsUrl
import org.lerchenflo.schneaggchatv3mp.sharedUi.ChatSelectorDismissableInfo
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.UserButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.loading.RoundLoadingIndicator
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.BigPictureHost
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ProfilePictureView
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberBigPictureState
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberProfilePicturePlaceholder
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.ChangelogPopup
import org.lerchenflo.schneaggchatv3mp.sharedUi.popups.ContributePopup
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import org.lerchenflo.schneaggchatv3mp.utilities.device.PermissionState
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToTimeDateOrYesterday
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.add
import schneaggchatv3mp.composeapp.generated.resources.app_name
import schneaggchatv3mp.composeapp.generated.resources.chat_add_on_24px
import schneaggchatv3mp.composeapp.generated.resources.feedback_title
import schneaggchatv3mp.composeapp.generated.resources.filter
import schneaggchatv3mp.composeapp.generated.resources.more_info
import schneaggchatv3mp.composeapp.generated.resources.no_friends_found_search
import schneaggchatv3mp.composeapp.generated.resources.notification_banner_description
import schneaggchatv3mp.composeapp.generated.resources.notification_banner_enable
import schneaggchatv3mp.composeapp.generated.resources.notification_banner_title
import schneaggchatv3mp.composeapp.generated.resources.pin_chat
import schneaggchatv3mp.composeapp.generated.resources.recap_button
import schneaggchatv3mp.composeapp.generated.resources.search_friend
import schneaggchatv3mp.composeapp.generated.resources.search_section_chats
import schneaggchatv3mp.composeapp.generated.resources.search_section_messages
import schneaggchatv3mp.composeapp.generated.resources.settings
import schneaggchatv3mp.composeapp.generated.resources.ttt_popup
import schneaggchatv3mp.composeapp.generated.resources.ttt_popup_description
import schneaggchatv3mp.composeapp.generated.resources.ttt_popup_start
import schneaggchatv3mp.composeapp.generated.resources.unpin_chat
import androidx.compose.material.icons.filled.Interests
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.chat_tag_filter

@OptIn(ExperimentalMaterial3Api::class) // PullToRefreshBox is experimental
@Composable
fun Chatauswahlscreen(
    modifier: Modifier = Modifier
) {

    val viewModel = koinViewModel<ChatSelectorViewModel>()

    val availablegegners by viewModel.chatSelectorState.collectAsStateWithLifecycle(emptyList())
    val searchterm by viewModel.searchTerm.collectAsStateWithLifecycle()
    val messageSearchResults by viewModel.messageSearchResults.collectAsStateWithLifecycle()

    val pendingFriendCount by viewModel.pendingFriendCount.collectAsStateWithLifecycle()
    val feedbackBadgeCount by viewModel.feedbackBadgeCount.collectAsStateWithLifecycle()

    val chatFilter by viewModel.filter.collectAsStateWithLifecycle()
    val tagFilterGroups by viewModel.tagFilterGroups.collectAsStateWithLifecycle()
    val tagPicker by viewModel.tagPicker.collectAsStateWithLifecycle()
    val tagFilterFriendCount by viewModel.tagFilterFriendCount.collectAsStateWithLifecycle()
    val appLanguage = currentAppLanguage()

    val bigPicture = rememberBigPictureState()
    val changelogPopup by viewModel.changelogPopup.collectAsStateWithLifecycle()
    val contributePopupShown by viewModel.contributePopupShown.collectAsStateWithLifecycle()
    val announcement by viewModel.announcement.collectAsStateWithLifecycle()


    SessionCache.authStateValue // reactive read: recompose once autologin finishes instead of staying blank
    val ownId = SessionCache.requireLoggedIn()?.userId ?: return

    val connectionToServer = SessionCache.onlineFlow.collectAsStateWithLifecycle()
    val dataSyncState by viewModel.dataSyncState.collectAsStateWithLifecycle()
    val demoMode by viewModel.demoMode.collectAsStateWithLifecycle()

    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    
    val highlightTodaysTimestamp by viewModel.highlightTodaysTimestamp.collectAsStateWithLifecycle()

    val serverUrl by viewModel.serverUrl.collectAsStateWithLifecycle()

    val notificationPermissionState by viewModel.notificationPermissionState.collectAsStateWithLifecycle()

    val uriHandler = LocalUriHandler.current

    /*
    //Clear chat when this screen comes to the foreground (Navigation breaks and with the preview the chat can be not selected
    DisposableEffect(Unit) {
        viewModel.clearChat()
        onDispose { }
    }

     */

    val lifecycleOwner = LocalLifecycleOwner.current
    //Reload notifications warning when comming back to the screen
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkNotificationPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }





    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            BadgedBox(
                badge = {
                    if (pendingFriendCount != 0) {
                        Badge {
                            Text(text = pendingFriendCount.toString())
                        }
                    }
                }
            ) {
                FloatingActionButton(
                    onClick = { viewModel.onNewChatClick() },
                    modifier = Modifier.tapTarget("chatselector_new_chat_button")
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.chat_add_on_24px),
                        contentDescription = stringResource(Res.string.add),
                    )
                }
            }
        },
        floatingActionButtonPosition = FabPosition.End
    ) {
        //Hauptlayout
        Column {
            //Obere Zeile für Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp, alignment = Alignment.End)
            ) {
                val touchSize = 40.dp
                val iconSize = 28.dp

                // The box takes the free space; only the title and the globe open the website
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier
                            .clickable {
                                uriHandler.openUri(serverUrl)
                            }
                            .padding(start = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.app_name),
                            modifier = Modifier.weight(1f, fill = false),
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = 10.sp,
                                maxFontSize = 25.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }


                //Data sync icon
                var showDataSyncDetails by remember { mutableStateOf(false) }
                if (showDataSyncDetails) {
                    DataSyncDetailPopup(
                        syncState = dataSyncState,
                        onDismiss = {
                            showDataSyncDetails = false
                        }
                    )
                }



                if (!demoMode && (dataSyncState.isSyncing || dataSyncState.exitedWithErrors)) {
                    Box(
                        modifier = Modifier
                            .size(touchSize)
                            .clip(CircleShape)
                            .clickable {
                                showDataSyncDetails = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (dataSyncState.exitedWithErrors) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(iconSize)
                            )
                        } else {
                            RoundLoadingIndicator(
                                visible = dataSyncState.isSyncing,
                                onClick = {
                                    showDataSyncDetails = true
                                },
                                strokeWidth = 3.dp,
                                size = iconSize
                            )
                        }
                    }
                }


                /*

                Box(
                    modifier = Modifier
                        .padding(2.dp)                      // smaller outer padding so icons sit closer together
                        .size(touchSize)
                        .clip(CircleShape)                  // optional: nicer ripple shape
                        .clickable { viewModel.onToolsAndGamesClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Checklist,
                        contentDescription = stringResource(Res.string.tools_and_games),
                        modifier = Modifier.size(iconSize), // bigger visible icon
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }


                 */

                /*
                //Website link
                Box(
                    modifier = Modifier
                        .size(touchSize)
                        .clip(CircleShape)
                        ,
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = "website",
                        modifier = Modifier.size(iconSize),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                 */


                //tools and games
                /*
                Box(
                    modifier = Modifier
                        .size(touchSize)
                        .clip(CircleShape)
                        .clickable { viewModel.onToolsAndGamesClick() }
                        .tapTarget("chatselector_games_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Apps,
                        contentDescription = "Tools and Games",
                        modifier = Modifier.size(iconSize),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                 */




                //Recap (only during the recap season, see RecapAvailability)
                val showRecapButton = remember { RecapAvailability.isChatSelectorButtonVisible() }
                if (showRecapButton) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(32.dp)
                            .clip(CircleShape)
                            // Branded recap gradient, deliberately not a theme color
                            .background(Brush.horizontalGradient(listOf(RecapPalette.Pink, RecapPalette.Violet, RecapPalette.Blue)))
                            .clickable { viewModel.onRecapClick() }
                            .tapTarget("chatselector_recap_button")
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(Res.string.recap_button, RecapAvailability.recapYear()),
                            color = RecapPalette.Paper,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                //feedback board (feature requests + bug reports)
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(touchSize),
                    contentAlignment = Alignment.Center
                ) {
                    // Circle clip on its own layer: on the parent it would cut off the badge
                    val feedbackLabel = stringResource(Res.string.feedback_title)
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(CircleShape)
                            .clickable { viewModel.onFeedbackClick() }
                            .semantics { contentDescription = feedbackLabel }
                            .tapTarget("chatselector_feedback_button")
                    )
                    // New / updated entries since the board was last opened
                    BadgedBox(
                        badge = {
                            if (feedbackBadgeCount > 0) {
                                Badge { Text(text = feedbackBadgeCount.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ThumbsUpDown,
                            contentDescription = null,
                            modifier = Modifier.size(iconSize),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                //settings
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(touchSize)
                        .clip(CircleShape)
                        .clickable { viewModel.onSettingsClick() }
                        .tapTarget("chatselector_settings_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(Res.string.settings),
                        modifier = Modifier.size(iconSize),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }


            }

            //Zweite Zeile für Freund suchen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                val focusmanager = LocalFocusManager.current


                BasicTextField(
                    value = searchterm,
                    onValueChange = { viewModel.updateSearchterm(it) },
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .background(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(20.dp)
                        ),
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    singleLine = true,
                    decorationBox = { innerTextField ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                modifier = Modifier.size(20.dp)
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchterm.isEmpty()) {
                                    Text(
                                        text = stringResource(Res.string.search_friend),
                                        fontSize = 14.sp,
                                        color = LocalContentColor.current.copy(alpha = 0.4f),
                                        maxLines = 1
                                    )
                                }
                                innerTextField()
                            }

                            if (searchterm.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel search",
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            focusmanager.clearFocus()
                                            viewModel.updateSearchterm("")
                                        }
                                )
                            }
                        }
                    },
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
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
                        tint = if (chatFilter != ChatFilter.NONE || tagFilterGroups.isNotEmpty())
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurface

                    )
                    DropdownMenu(
                        expanded = filterDropdownExpanded,
                        onDismissRequest = { filterDropdownExpanded = false }
                    ) {
                        ChatFilter.entries.forEach { filter ->
                            DropdownMenuItem(
                                text = {
                                    Row {
                                        Icon(
                                            imageVector = filter.getIcon(),
                                            contentDescription = filter.toUiText().asString(),
                                            tint = if (chatFilter == filter)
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
                                    viewModel.updateFilter(filter)
                                }
                            )
                        }
                        // One tag or category on top of the filter above
                        DropdownMenuItem(
                            text = {
                                Row {
                                    Icon(
                                        imageVector = Icons.Default.Interests,
                                        contentDescription = null,
                                        tint = if (tagFilterGroups.isNotEmpty())
                                            MaterialTheme.colorScheme.primary
                                        else
                                            MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(text = stringResource(Res.string.chat_tag_filter))
                                }
                            },
                            onClick = {
                                filterDropdownExpanded = false
                                viewModel.openTagFilterPicker(appLanguage)
                            }
                        )
                    }
                }


                //Reload button for desktop only
                if (viewModel.isDesktop) {
                    Spacer(Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { viewModel.refresh() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Autorenew,
                            contentDescription = "reload data",
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                /*

                Button(
                    onClick = { onNewChatClick() },
                    modifier = Modifier
                        .size(48.dp)
                        .weight(0.4f)
                ) {
                    Icon(
                        painterResource(Res.drawable.new_chat),
                        "Add friend",
                        modifier = Modifier.size(20.dp)
                    )
                }

                 */
            }

            TagFilterSummary(
                groups = tagFilterGroups,
                onRemove = viewModel::toggleTagFilter,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            tagPicker?.let { picker ->
                TagFilterPicker(
                    content = picker,
                    filterGroups = tagFilterGroups,
                    quickPicksTitle = stringResource(Res.string.tag_picker_friends_title),
                    applyText = if (tagFilterGroups.isEmpty()) stringResource(Res.string.tag_filter_done)
                    else pluralStringResource(Res.plurals.chat_tag_filter_show_friends, tagFilterFriendCount, tagFilterFriendCount),
                    onQueryChange = viewModel::onTagPickerQueryChange,
                    onGroupSelect = viewModel::onTagPickerGroupSelect,
                    onToggle = viewModel::toggleTagFilter,
                    onClearAll = viewModel::clearTagFilters,
                    onDismiss = viewModel::dismissTagFilterPicker,
                    emptyText = stringResource(Res.string.chat_tag_filter_empty),
                )
            }

            //HorizontalDivider()

            //Gegneranzeige
            //val state = rememberPullToRefreshState()
            PullToRefreshBox( // needs experimental opt in
                isRefreshing = false,
                onRefresh = { viewModel.refresh() }, // Trigger refresh
                indicator = {}
            ) {

                //Refresh loading indicator
                var showProgress by remember { mutableStateOf(false) }
                var progress by remember { mutableFloatStateOf(0f) }
                var animationTrigger by remember { mutableIntStateOf(0) }
                LaunchedEffect(dataSyncState.isSyncing) {
                    if (dataSyncState.isSyncing && !showProgress) {
                        animationTrigger++
                    }
                }
                LaunchedEffect(animationTrigger) {
                    if (animationTrigger > 0) {
                        showProgress = true
                        progress = 0f
                        animate(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 300, easing = LinearEasing)
                        ) { value, _ ->
                            progress = value
                        }

                        showProgress = false
                    }
                }

                if (showProgress) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        drawStopIndicator = {}
                    )
                }


                val liststate = rememberLazyListState()



                LaunchedEffect(availablegegners) {
                    if (liststate.firstVisibleItemIndex < 3) { //Only when the user is nearly at the top
                        liststate.animateScrollToItem(0)
                    }
                }

                LaunchedEffect(searchterm) {
                    liststate.animateScrollToItem(0)
                }

                val tapTargetController = LocalTapTargetController.current

                //Resolved once for the whole list instead of per row - inside a row it would be
                //decoded during measure, on the main thread.
                val profilePicturePlaceholder = rememberProfilePicturePlaceholder()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                    ),
                    state = liststate
                ) {

                    if (notificationPermissionState != PermissionState.GRANTED && !viewModel.isDesktop) {
                        item {
                            ChatSelectorDismissableInfo(
                                title = stringResource(Res.string.notification_banner_title),
                                description = stringResource(Res.string.notification_banner_description),
                                activateText = stringResource(Res.string.notification_banner_enable),
                                onClick = {
                                    viewModel.requestNotificationPermission()
                                },
                                onDismiss = null,
                                backgroundColor = MaterialTheme.warningColors.warningContainer,
                                contentColor = MaterialTheme.warningColors.onWarningContainer,
                            )
                        }
                    }

                    announcement?.let { shown ->
                        item(key = "announcement_${shown.id}") {
                            AnnouncementBanner(
                                announcement = shown,
                                onDismiss = { viewModel.onAnnouncementDismiss(shown) },
                            )
                        }
                    }

                    if (!onboardingCompleted) {
                        item {
                            ChatSelectorDismissableInfo(
                                title = stringResource(Res.string.ttt_popup),
                                description = stringResource(Res.string.ttt_popup_description),
                                onClick = {
                                    tapTargetController?.start()
                                },
                                onDismiss = null,
                                activateText = stringResource(Res.string.ttt_popup_start),
                            )
                        }
                    }

                    desktopUpdateBannerItem()


                    //Chats and messages are only split into labelled sections while a search
                    //actually matched messages - otherwise the list looks exactly as before.
                    val showSearchSections = messageSearchResults.isNotEmpty()

                    if (showSearchSections && availablegegners.isNotEmpty()) {
                        item(key = "search_header_chats") {
                            SearchSectionHeader(
                                text = stringResource(Res.string.search_section_chats)
                            )
                        }
                    }

                    // The onboarding tour opens this chat to show the chat steps
                    val tourChat = availablegegners.firstFriendChatWithMessages()

                    items(
                        items = availablegegners,
                        key = { "${it.id}_${it.isGroup}" }
                    ) { gegner ->
                        var userOptionDropdownExpanded by remember { mutableStateOf(false) }

                        UserButton(
                            chat = gegner,
                            useOnClickGes = false,
                            lastMessage = gegner.lastMessage,
                            onClickText = { viewModel.onChatSelected(gegner) },
                            onLongClickText = {
                                userOptionDropdownExpanded = true
                            },
                            onClickImage = { bigPicture.show(gegner.profilePictureUrl) },
                            showPin = true,
                            highlightTodaysTimestamp = highlightTodaysTimestamp,
                            ownId = ownId,
                            profilePicturePlaceholder = profilePicturePlaceholder,
                            modifier = if (gegner == tourChat) Modifier.tapTarget("chatselector_friend_chat") else Modifier
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp
                        )

                        if (userOptionDropdownExpanded) UserOptionDropdown(
                            expanded = userOptionDropdownExpanded,
                            selectedChat = gegner,
                            onDismissRequest = { userOptionDropdownExpanded = false },
                            onPin = { viewModel.pinUnpinChat(gegner) },
                            onMarkAsUnread = {

                            },
                            onOpenChatDetails = { viewModel.onOpenChatDetails(gegner) },
                        )
                    }

                    if (showSearchSections) {
                        item(key = "search_header_messages") {
                            SearchSectionHeader(
                                text = stringResource(
                                    Res.string.search_section_messages,
                                    messageSearchResults.size
                                )
                            )
                        }

                        items(
                            items = messageSearchResults,
                            key = { "message_${it.messageId}" }
                        ) { result ->
                            MessageSearchResultRow(
                                result = result,
                                onClick = { viewModel.onMessageSearchResultSelected(result) }
                            )
                            HorizontalDivider(
                                thickness = 0.5.dp
                            )
                        }
                    }

                    //Add friend hint - always at the bottom while searching, or when there is nothing to show
                    if (searchterm.isNotEmpty() || (availablegegners.isEmpty() && messageSearchResults.isEmpty())) {
                        item(key = "friend_not_found") {
                            OutlinedButton(
                                onClick = { viewModel.onNewChatClick() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(Res.string.no_friends_found_search),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }


            }
        }

        //Popups
        BigPictureHost(state = bigPicture)


        changelogPopup?.let {
            ChangelogPopup(
                onDismiss = { viewModel.onChangelogDismiss() },
                content = it
            )
        }

        if (contributePopupShown) {
            ContributePopup(
                onDismiss = { viewModel.onContributeDismiss() },
                onOpenFeedbackBoard = {
                    viewModel.onContributeDismiss()
                    viewModel.onFeedbackClick()
                },
                onOpenDonationPage = {
                    viewModel.onContributeDismiss()
                    uriHandler.openUri(getDonationsUrl(serverUrl))
                }
            )
        }


    }


}


/** Small caps label separating the "chats" and "messages" blocks of the search results. */
@Composable
private fun SearchSectionHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp, start = 6.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

/**
 * One matching message: the chat it was sent in, who wrote it, the matching text and when it was
 * sent. Tapping it opens that chat scrolled to the message.
 */
@Composable
private fun MessageSearchResultRow(
    result: MessageSearchResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(6.dp)
            .height(60.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfilePictureView(
            filepath = result.chatProfilePictureUrl,
            modifier = Modifier
                .size(50.dp)
                .padding(end = 8.dp)
                .clip(CircleShape)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = result.chatName,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = millisToTimeDateOrYesterday(result.sendDate),
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalContentColor.current.copy(alpha = 0.6f)
                )
            }

            Text(
                text = "${result.senderName.text()}: ${result.preview}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = LocalContentColor.current.copy(alpha = 0.7f)
            )
        }
    }
}


@Composable
fun UserOptionDropdown(
    expanded: Boolean,
    selectedChat: ChatListItem,
    onDismissRequest: () -> Unit,
    onPin: () -> Unit,
    onMarkAsUnread: () -> Unit,
    onOpenChatDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        // contentAlignment = if (myMessage) Alignment.TopEnd else Alignment.TopStart
    ) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier
        ) {
            DropdownMenuItem(
                text = {
                    if (selectedChat.pinned > 0L)
                        Text(stringResource(Res.string.unpin_chat))
                    else Text(stringResource(Res.string.pin_chat))
                },
                onClick = {
                    onPin()
                    onDismissRequest()
                },
                leadingIcon = {
                    if (selectedChat.pinned > 0L) {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = null
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = null
                        )
                    }

                }
            )
            /*
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.mark_as_unread)) },
                            onClick = {
                                onMarkAsUnread()
                                onDismissRequest()
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.MarkAsUnread,
                                    contentDescription = null
                                )
                            }
                        )

             */

            DropdownMenuItem(
                text = { Text(stringResource(Res.string.more_info)) },
                onClick = {
                    onOpenChatDetails()
                    onDismissRequest()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null
                    )
                }
            )

        }
    }
}