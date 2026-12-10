package org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails

import androidx.compose.ui.text.input.TextFieldValue
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import assertk.assertions.prop
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.navigation.NavigationAction
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatForkInfo
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatMemberAction
import org.lerchenflo.schneaggchatv3mp.chat.domain.FriendshipStatus
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.domain.toChatListItem
import org.lerchenflo.schneaggchatv3mp.fakes.FakeChatExtensionRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeChatRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeChatRepository.MemberCall
import org.lerchenflo.schneaggchatv3mp.fakes.FakeErrorChannel
import org.lerchenflo.schneaggchatv3mp.fakes.FakeEventRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeMessageRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakePictureManager
import org.lerchenflo.schneaggchatv3mp.fakes.FakeSettingsRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeTagRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeUserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeUserRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeUserRepository.DetailsCall
import org.lerchenflo.schneaggchatv3mp.fakes.FakeUserRepository.WakeCall
import org.lerchenflo.schneaggchatv3mp.testutil.MainDispatcherRule
import org.lerchenflo.schneaggchatv3mp.testutil.TestViewModelStore
import org.lerchenflo.schneaggchatv3mp.testutil.awaitMatching
import org.lerchenflo.schneaggchatv3mp.testutil.loginTestUser
import org.lerchenflo.schneaggchatv3mp.testutil.resetGlobalState
import org.lerchenflo.schneaggchatv3mp.testutil.runViewModelTest
import org.lerchenflo.schneaggchatv3mp.testutil.testDirectChat
import org.lerchenflo.schneaggchatv3mp.testutil.testGroup
import org.lerchenflo.schneaggchatv3mp.testutil.testUser
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

private const val OWN_ID = "me"
private const val GROUP_ID = "hiking"
private const val FRIEND_ID = "anna"
private const val DIRECT_CHAT_ID = "chat-anna"

/** Group edits (name, description, members, expiry) and friend actions of the chat details screen. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatDetailsViewModelTest {

    private val errorChannel = FakeErrorChannel()

    private val mainDispatcher = MainDispatcherRule()
    private val viewModels = TestViewModelStore()

    private val userRepository = FakeUserRepository()
    private val chatRepository = FakeChatRepository()
    private val userIdentityRepository = FakeUserIdentityRepository()
    private val navigator = Navigator()

    private val me = testUser(OWN_ID, friendshipStatus = null)
    private val anna = testUser(FRIEND_ID, name = "Anna")
    private val ben = testUser("ben", name = "Ben")
    private val carla = testUser("carla", name = "Carla")
    private val pendingDave = testUser("dave", name = "Dave", friendshipStatus = FriendshipStatus.PENDING)

    private val hiking = testGroup(GROUP_ID, name = "Hiking", memberIds = listOf(OWN_ID, FRIEND_ID, "left-user"), adminIds = listOf(OWN_ID))
    private val annaChat = testDirectChat(DIRECT_CHAT_ID, ownId = OWN_ID, partnerUserId = FRIEND_ID)
    private val climbing = testGroup("climbing", name = "Climbing", memberIds = listOf(OWN_ID, "ben", "carla"))

    @BeforeTest
    fun setUp() {
        resetGlobalState()
        mainDispatcher.setUp()
        loginTestUser(OWN_ID)
        userRepository.users.value = listOf(me, anna, ben, carla, pendingDave)
        chatRepository.chats.value = listOf(hiking, climbing, annaChat)
    }

    @AfterTest
    fun tearDown() {
        mainDispatcher.tearDown()
        resetGlobalState()
    }

    private fun createViewModel(chatId: String) = viewModels.add(
        ChatDetailsViewModel(
            errorChannel = errorChannel,
            chatRepository = chatRepository,
            navigator = navigator,
            userRepository = userRepository,
            userIdentityRepository = userIdentityRepository,
            pictureManager = FakePictureManager(),
            eventRepository = FakeEventRepository(),
            messageRepository = FakeMessageRepository(),
            chatExtensionRepository = FakeChatExtensionRepository(),
            settingsRepository = FakeSettingsRepository(),
            tagRepository = FakeTagRepository(),
            applicationScope = ApplicationScope(),
            chatId = chatId,
        )
    )

    // ─── Groups ───────────────────────────────────────────────────────────────

    @Test
    fun `group details resolve each member to its stored user`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel(GROUP_ID)

        val details = viewModel.state.awaitMatching { it.chat is ChatDetailsChat.GroupDetails }.chat

        assertThat(details).isInstanceOf<ChatDetailsChat.GroupDetails>()
            .prop(ChatDetailsChat.GroupDetails::members)
            .transform { members -> members.map { it.groupMember.userId to it.user?.id } }
            .containsExactly(OWN_ID to OWN_ID, FRIEND_ID to FRIEND_ID, "left-user" to null)
    }

    @Test
    fun `name and description and expiry changes go to the group`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel(GROUP_ID)

        viewModel.onAction(ChatDetailsAction.OnGroupSettingsConfirm(name = "Hiking club", description = hiking.description, membersCanAdd = hiking.membersCanAdd))
        viewModel.onAction(ChatDetailsAction.OnEditDescriptionClick)
        viewModel.onAction(ChatDetailsAction.OnDescriptionDraftChange(TextFieldValue("Every Sunday")))
        viewModel.onAction(ChatDetailsAction.OnDescriptionConfirm)
        viewModel.onAction(ChatDetailsAction.OnGroupTimerConfirm(1_800_000_000_000L))
        viewModel.onAction(ChatDetailsAction.OnRemoveGroupTimerConfirm)

        assertThat(chatRepository.nameChanges.calls).containsExactly(GROUP_ID to "Hiking club")
        assertThat(chatRepository.descriptionChanges.calls).containsExactly(GROUP_ID to "Every Sunday")
        assertThat(chatRepository.expiryChanges.calls).containsExactly(GROUP_ID to 1_800_000_000_000L, GROUP_ID to null)
        assertThat(userRepository.detailsChanges.calls).isEmpty()
    }

    @Test
    fun `member actions add and remove members and toggle the admin flag`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel(GROUP_ID)
        val (ownMember, annaMember) = hiking.members

        viewModel.onAction(ChatDetailsAction.OnAddMembersClick)
        viewModel.onAction(ChatDetailsAction.OnNewMemberSelected(ben.toChatListItem()))
        viewModel.onAction(ChatDetailsAction.OnAddMembersConfirm)
        viewModel.onAction(ChatDetailsAction.OnRemoveMember(FRIEND_ID))
        viewModel.onAction(ChatDetailsAction.OnChangeAdminStatus(annaMember)) // not admin yet
        viewModel.onAction(ChatDetailsAction.OnChangeAdminStatus(ownMember)) // admin

        assertThat(chatRepository.memberChanges.calls).containsExactly(
            MemberCall(ChatMemberAction.ADD_USER, "ben", GROUP_ID),
            MemberCall(ChatMemberAction.REMOVE_USER, FRIEND_ID, GROUP_ID),
            MemberCall(ChatMemberAction.MAKE_ADMIN, FRIEND_ID, GROUP_ID),
            MemberCall(ChatMemberAction.REMOVE_ADMIN, OWN_ID, GROUP_ID),
        )
    }

    @Test
    fun `member picker offers friends outside the group and other groups and a group adds its friends`() =
        runViewModelTest(viewModels) {
            val viewModel = createViewModel(GROUP_ID)
            val climbingItem = climbing.toChatListItem()

            val available = viewModel.state.awaitMatching { it.availableNewMembers.isNotEmpty() }.availableNewMembers
            assertThat(available.map { it.id }).containsExactly("climbing", "ben", "carla")

            viewModel.onAction(ChatDetailsAction.OnNewMemberSelected(climbingItem))

            assertThat(viewModel.state.value.selectedNewMembers.map { it.id }).containsExactly("ben", "carla")
            assertThat(viewModel.state.value.isNewMemberSelected(climbingItem)).isTrue()

            viewModel.onAction(ChatDetailsAction.OnNewMemberDeselected(climbingItem))

            assertThat(viewModel.state.value.selectedNewMembers).isEmpty()
            assertThat(viewModel.state.value.isNewMemberSelected(climbingItem)).isFalse()
        }

    // ─── Forks ────────────────────────────────────────────────────────────────

    private suspend fun forkOriginOf(chatId: String): ForkOrigin? =
        createViewModel(chatId).state.awaitMatching { it.chat is ChatDetailsChat.GroupDetails }.groupDetails?.forkOrigin

    /** A fork of [parentChatId] by Dave, who is not a member (he left it again). */
    private fun storeForkOf(parentChatId: String) {
        val fork = testGroup("fork", name = "Hiking Fork", memberIds = listOf(OWN_ID, FRIEND_ID, "ben"))
            .copy(forkInfo = ChatForkInfo(parentChatId = parentChatId, parentName = "Old name", forkedAt = 1L, forkedBy = "dave"))
        chatRepository.chats.value += fork
        userIdentityRepository.identities.value = mapOf("dave" to UserIdentity("dave", UserIdentityName.Known("Dave")))
    }

    @Test
    fun `fork group opens the group creator with this group as the parent`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel(GROUP_ID)

        navigator.navigationActions.test {
            viewModel.onAction(ChatDetailsAction.OnForkGroupClick)

            assertThat(awaitItem()).isEqualTo(NavigationAction.Navigate(Route.GroupCreator(forkFromChatId = GROUP_ID)))
        }
    }

    @Test
    fun `a fork shows its parent and the forker even after they left`() = runViewModelTest(viewModels) {
        storeForkOf(GROUP_ID)

        assertThat(forkOriginOf("fork")).isEqualTo(
            ForkOrigin(
                parentChatId = GROUP_ID,
                parentName = "Old name",
                forkedBy = UserIdentityName.Known("Dave"),
                parentOnDevice = true,
            )
        )
    }

    @Test
    fun `a fork whose parent is not stored cannot open it`() = runViewModelTest(viewModels) {
        storeForkOf("never-joined")

        assertThat(forkOriginOf("fork")?.parentOnDevice).isEqualTo(false)
    }

    @Test
    fun `a normal group has no fork origin`() = runViewModelTest(viewModels) {
        assertThat(forkOriginOf(GROUP_ID)).isNull()
    }

    // ─── Friends ──────────────────────────────────────────────────────────────

    @Test
    fun `user details show the groups shared with that friend`() = runViewModelTest(viewModels) {
        chatRepository.chats.value = listOf(hiking, climbing, annaChat)
        val viewModel = createViewModel(DIRECT_CHAT_ID)

        val details = viewModel.state.awaitMatching { it.chat is ChatDetailsChat.UserDetails }.chat

        assertThat(details).isInstanceOf<ChatDetailsChat.UserDetails>()
            .transform { it.commonGroups.map { group -> group.id } }
            .containsExactly(GROUP_ID)
    }

    @Test
    fun `removing a friend returns to the chat selector`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel(DIRECT_CHAT_ID)

        navigator.navigationActions.test {
            viewModel.onAction(ChatDetailsAction.OnRemoveFriendConfirm)

            assertThat(awaitItem()).isEqualTo(
                NavigationAction.Navigate(Route.ChatSelector, Navigator.NavigationOptions(exitAllPreviousScreens = true))
            )
        }
        assertThat(userRepository.friendsRemoved.calls).containsExactly(FRIEND_ID)
    }

    @Test
    fun `a failed friend removal stays on the screen`() = runViewModelTest(viewModels) {
        userRepository.writeResult = false
        val viewModel = createViewModel(DIRECT_CHAT_ID)

        navigator.navigationActions.test {
            viewModel.onAction(ChatDetailsAction.OnRemoveFriendConfirm)

            expectNoEvents()
        }
        assertThat(userRepository.friendsRemoved.calls).containsExactly(FRIEND_ID)
        assertThat(errorChannel.sent.calls).hasSize(1)
    }

    @Test
    fun `nickname and description of a friend are saved as that friend's details`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel(DIRECT_CHAT_ID)

        viewModel.onAction(ChatDetailsAction.OnNicknameConfirm("Annie"))
        viewModel.onAction(ChatDetailsAction.OnEditDescriptionClick)
        viewModel.onAction(ChatDetailsAction.OnDescriptionDraftChange(TextFieldValue("Met at the lake")))
        viewModel.onAction(ChatDetailsAction.OnDescriptionConfirm)

        assertThat(userRepository.detailsChanges.calls).containsExactly(
            DetailsCall(FRIEND_ID, null, null, null, null, newNickName = "Annie", newPhoneNumber = null),
            DetailsCall(FRIEND_ID, null, newDescription = "Met at the lake", null, null, null, null),
        )
        assertThat(chatRepository.descriptionChanges.calls).isEmpty()
    }

    @Test
    fun `a group member who is not a friend opens the user popup`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel(GROUP_ID)

        navigator.navigationActions.test {
            viewModel.onAction(ChatDetailsAction.OnOpenUserPopup("left-user", "Lena"))

            // The popup sends the friend request itself
            assertThat(awaitItem()).isEqualTo(
                NavigationAction.Navigate(Route.UserPopup(userId = "left-user", name = "Lena"), Navigator.NavigationOptions())
            )
        }
        assertThat(userRepository.friendRequestsSent.calls).isEmpty()
    }

    @Test
    fun `wake targets this chat with the given reason`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel(GROUP_ID)

        viewModel.onAction(ChatDetailsAction.OnWakeConfirm("Lunch!"))

        assertThat(userRepository.wakeCalls.calls).containsExactly(WakeCall(GROUP_ID, reason = "Lunch!"))
    }
}
