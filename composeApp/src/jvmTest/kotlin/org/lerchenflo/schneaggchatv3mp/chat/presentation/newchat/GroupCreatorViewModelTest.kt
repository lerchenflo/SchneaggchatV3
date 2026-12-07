package org.lerchenflo.schneaggchatv3mp.chat.presentation.newchat

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import assertk.assertions.single
import io.github.ismoy.imagepickerkmp.picker.GalleryPhotoResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.lerchenflo.schneaggchatv3mp.GROUPPROFILEPICTURE_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.navigation.NavigationAction
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityName
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatselector.ChatFilter
import org.lerchenflo.schneaggchatv3mp.fakes.FakeChatListRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakeChatListRepository.SelectorRequest
import org.lerchenflo.schneaggchatv3mp.fakes.FakeDataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.fakes.FakeErrorChannel
import org.lerchenflo.schneaggchatv3mp.fakes.FakeChatRepository
import org.lerchenflo.schneaggchatv3mp.fakes.FakePictureManager
import org.lerchenflo.schneaggchatv3mp.fakes.FakeUserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.login.presentation.signup.InputfieldState
import org.lerchenflo.schneaggchatv3mp.testutil.MainDispatcherRule
import org.lerchenflo.schneaggchatv3mp.testutil.TestViewModelStore
import org.lerchenflo.schneaggchatv3mp.testutil.loginTestUser
import org.lerchenflo.schneaggchatv3mp.testutil.resetGlobalState
import org.lerchenflo.schneaggchatv3mp.testutil.runViewModelTest
import org.lerchenflo.schneaggchatv3mp.testutil.testChatListItem
import org.lerchenflo.schneaggchatv3mp.testutil.testGroup
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val OWN_ID = "me"
private const val PARENT_ID = "parent"

/**
 * Member list, validation and group creation of the group creator.
 *
 * In `jvmTest`, not `commonTest`: picking the group picture goes through the image picker's
 * platform `GalleryPhotoResult.loadBytes()`. On the JVM it returns an empty array for a file that
 * does not exist, which is enough here because [FakePictureManager] hands back its own bytes.
 */
class GroupCreatorViewModelTest {

    private val mainDispatcher = MainDispatcherRule()
    private val viewModels = TestViewModelStore()

    private val chatListRepository = FakeChatListRepository()
    private val chatRepository = FakeChatRepository()
    private val dataSyncCoordinator = FakeDataSyncCoordinator()
    private val pictureManager = FakePictureManager().apply { downscaledImage = byteArrayOf(1, 2, 3) }
    private val userIdentityRepository = FakeUserIdentityRepository()
    private val errorChannel = FakeErrorChannel()
    private val navigator = Navigator()

    private val anna = testChatListItem("anna", name = "Anna")
    private val ben = testChatListItem("ben", name = "Ben")
    private val existingGroup = testChatListItem("hiking", isGroupChat = true, name = "Hiking")

    @BeforeTest
    fun setUp() {
        resetGlobalState()
        mainDispatcher.setUp()
        loginTestUser(OWN_ID)
        chatListRepository.chats.value = listOf(existingGroup, anna, ben)
    }

    @AfterTest
    fun tearDown() {
        mainDispatcher.tearDown()
        resetGlobalState()
    }

    private fun createViewModel(forkFromChatId: String? = null) = viewModels.add(
        GroupCreatorViewModel(
            errorChannel = errorChannel,
            dataSyncCoordinator = dataSyncCoordinator,
            chatListRepository = chatListRepository,
            chatRepository = chatRepository,
            userIdentityRepository = userIdentityRepository,
            pictureManager = pictureManager,
            navigator = navigator,
            forkFromChatId = forkFromChatId,
        )
    )

    /** Two members, a valid name and a picture: everything [GroupCreatorState.valid] asks for. */
    private fun GroupCreatorViewModel.fillValidGroup() {
        onAction(GroupCreatorAction.updateGroupname("Climbing"))
        onAction(GroupCreatorAction.updateGroupdescription("Tuesdays"))
        onAction(GroupCreatorAction.addGroupMember(anna))
        onAction(GroupCreatorAction.addGroupMember(ben))
        onAction(GroupCreatorAction.updateProfilePic(GalleryPhotoResult(uri = "file:///no/such/picture.jpg")))
    }

    @Test
    fun `offers only users, never groups, and passes the search term on`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel()

        assertThat(viewModel.state.availableUsers).containsExactly(anna, ben)

        viewModel.onAction(GroupCreatorAction.updateSearchterm("an"))

        assertThat(viewModel.state.availableUsers).containsExactly(anna)
        assertThat(chatListRepository.selectorRequests.calls.last())
            .isEqualTo(SelectorRequest(searchTerm = "an", userId = OWN_ID, filter = ChatFilter.NONE))
    }

    @Test
    fun `creation is permitted only with two members, a valid name and a picture`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel()

        viewModel.onAction(GroupCreatorAction.updateGroupname("Climbing"))
        viewModel.onAction(GroupCreatorAction.addGroupMember(anna))
        viewModel.onAction(GroupCreatorAction.addGroupMember(ben))
        assertThat(viewModel.state.creationPermitted).isFalse() // no picture yet

        viewModel.onAction(GroupCreatorAction.updateProfilePic(GalleryPhotoResult(uri = "file:///no/such/picture.jpg")))
        assertThat(viewModel.state.creationPermitted).isTrue()

        viewModel.onAction(GroupCreatorAction.removeGroupMember(ben))
        assertThat(viewModel.state.creationPermitted).isFalse() // one member left
    }

    /**
     * The name rule, on the state directly: an invalid name's error text is loaded with a
     * suspending `getString`, so through the ViewModel the check would race the resource read.
     * Same bounds as the error text and the server: `MIN_GROUPNAME_LENGTH` to `MAX_GROUPNAME_LENGTH`.
     */
    @Test
    fun `a valid state needs a name of 3 to 25 characters`() {
        fun stateWithName(name: String) = GroupCreatorState(
            searchterm = "",
            groupname = InputfieldState(text = name),
            profilepic = byteArrayOf(1),
            availableUsers = emptyList(),
            selectedUsers = listOf(anna, ben),
            creationPermitted = false,
        )

        assertThat(stateWithName("Cl").valid()).isFalse()
        assertThat(stateWithName("Cli").valid()).isTrue()
        assertThat(stateWithName("x".repeat(25)).valid()).isTrue()
        assertThat(stateWithName("x".repeat(26)).valid()).isFalse()
    }

    @Test
    fun `creating sends the group, syncs and opens the new group chat`() = runViewModelTest(viewModels) {
        chatRepository.createdGroupId = "new-group"
        val viewModel = createViewModel()
        viewModel.fillValidGroup()

        navigator.navigationActions.test {
            viewModel.onAction(GroupCreatorAction.createGroup)

            assertThat(awaitItem()).isEqualTo(
                NavigationAction.Navigate(
                    Route.Chat(chatId = "new-group"),
                    Navigator.NavigationOptions(removeAllExceptByRoute = Route.ChatSelector),
                )
            )
        }

        val created = chatRepository.createCalls.calls.single()
        assertThat(created.name).isEqualTo("Climbing")
        assertThat(created.description).isEqualTo("Tuesdays")
        assertThat(created.memberIds).containsExactly("anna", "ben")
        assertThat(created.forkedFromChatId).isNull()
        assertThat(created.profilePic.toList()).containsExactly(1.toByte(), 2.toByte(), 3.toByte())
        assertThat(dataSyncCoordinator.syncReasons.calls).containsExactly("groupCreated")
        assertThat(viewModel.state.isLoading).isFalse()
    }

    @Test
    fun `a failed creation neither syncs nor navigates`() = runViewModelTest(viewModels) {
        chatRepository.createdGroupId = null
        val viewModel = createViewModel()
        viewModel.fillValidGroup()

        navigator.navigationActions.test {
            viewModel.onAction(GroupCreatorAction.createGroup)

            expectNoEvents()
        }

        assertThat(chatRepository.createCalls.calls).single()
        assertThat(dataSyncCoordinator.syncReasons.calls).isEmpty()
        assertThat(viewModel.state.isLoading).isFalse()
    }

    @Test
    fun `an invalid group is not sent`() = runViewModelTest(viewModels) {
        val viewModel = createViewModel()
        viewModel.onAction(GroupCreatorAction.updateGroupname("Climbing"))

        viewModel.onAction(GroupCreatorAction.createGroup)

        assertThat(chatRepository.createCalls.calls).isEmpty()
    }

    // ─── Fork mode ────────────────────────────────────────────────────────────

    /** The own user, Anna and Ben, plus Zoe, who is no friend (not in the chat list). */
    private fun storeParent(withPicture: Boolean = true) {
        chatRepository.chats.value = listOf(
            testGroup(PARENT_ID, name = "Hiking", memberIds = listOf(OWN_ID, "anna", "ben", "zoe"), description = "Every Sunday")
        )
        userIdentityRepository.identities.value = mapOf(
            "anna" to knownUser("anna", "Anna"),
            "ben" to knownUser("ben", "Ben"),
            "zoe" to knownUser("zoe", "Zoe"),
        )
        if (withPicture) pictureManager.storedPictures[PARENT_ID + GROUPPROFILEPICTURE_FILE_NAME] = byteArrayOf(7, 8)
    }

    private fun knownUser(id: String, name: String) = UserIdentity(id, UserIdentityName.Known(name))

    /** The member names load with a suspending `getString`, so the list arrives on a real thread. */
    private suspend fun GroupCreatorViewModel.awaitState(condition: (GroupCreatorState) -> Boolean) =
        withContext(Dispatchers.Default) {
            withTimeout(5.seconds) { while (!condition(state)) delay(10.milliseconds) }
        }

    /** Waits for the last write of the start too, so it cannot overwrite the test's first action. */
    private suspend fun createForkViewModel() = createViewModel(forkFromChatId = PARENT_ID).also { viewModel ->
        viewModel.awaitState { it.availableUsers.isNotEmpty() && it.creationPermitted == it.valid() }
    }

    @Test
    fun `a fork lists the parent's other members, friends or not, all ticked`() = runViewModelTest(viewModels) {
        storeParent()
        val viewModel = createForkViewModel()

        assertThat(viewModel.state.availableUsers.map { it.partnerUserId }).containsExactly("anna", "ben", "zoe")
        assertThat(viewModel.state.selectedUsers).isEqualTo(viewModel.state.availableUsers)
    }

    @Test
    fun `a fork starts with the parent's name and picture, without its description`() = runViewModelTest(viewModels) {
        storeParent()
        val viewModel = createForkViewModel()

        assertThat(viewModel.state.groupname.text).isEqualTo("Hiking Fork")
        assertThat(viewModel.state.groupdescription.text).isEqualTo("")
        assertThat(viewModel.state.profilepic).isNotNull().transform { it.toList() }.containsExactly(7.toByte(), 8.toByte())
        viewModel.awaitState { it.creationPermitted }
    }

    @Test
    fun `a fork without the parent's picture needs a picked one`() = runViewModelTest(viewModels) {
        storeParent(withPicture = false)
        val viewModel = createForkViewModel()

        assertThat(viewModel.state.profilepic).isNull()
        assertThat(viewModel.state.creationPermitted).isFalse()

        viewModel.onAction(GroupCreatorAction.updateProfilePic(GalleryPhotoResult(uri = "file:///no/such/picture.jpg")))

        viewModel.awaitState { it.creationPermitted }
    }

    @Test
    fun `searching a fork's members keeps the ticks`() = runViewModelTest(viewModels) {
        storeParent()
        val viewModel = createForkViewModel()

        viewModel.onAction(GroupCreatorAction.updateSearchterm("zo"))

        viewModel.awaitState { state -> state.availableUsers.map { it.partnerUserId } == listOf("zoe") }
        assertThat(viewModel.state.selectedUsers.map { it.partnerUserId }).containsExactly("anna", "ben", "zoe")
    }

    @Test
    fun `a name update keeps a member unticked`() = runViewModelTest(viewModels) {
        storeParent()
        val viewModel = createForkViewModel()
        viewModel.onAction(GroupCreatorAction.removeGroupMember(viewModel.state.selectedUsers.first { it.partnerUserId == "ben" }))

        userIdentityRepository.identities.value += "zoe" to knownUser("zoe", "Zoe Z")

        viewModel.awaitState { state -> state.availableUsers.any { it.name == "Zoe Z" } }
        assertThat(viewModel.state.selectedUsers.map { it.name }).containsExactly("Anna", "Zoe Z")
    }

    @Test
    fun `creating a fork sends the parent and only the ticked members`() = runViewModelTest(viewModels) {
        storeParent()
        chatRepository.createdGroupId = "new-fork"
        val viewModel = createForkViewModel()
        viewModel.onAction(GroupCreatorAction.removeGroupMember(viewModel.state.selectedUsers.first { it.partnerUserId == "ben" }))

        navigator.navigationActions.test {
            viewModel.onAction(GroupCreatorAction.createGroup)

            assertThat(awaitItem()).isEqualTo(
                NavigationAction.Navigate(
                    Route.Chat(chatId = "new-fork"),
                    Navigator.NavigationOptions(removeAllExceptByRoute = Route.ChatSelector),
                )
            )
        }

        val created = chatRepository.createCalls.calls.single()
        assertThat(created.forkedFromChatId).isEqualTo(PARENT_ID)
        assertThat(created.memberIds).containsExactly("anna", "zoe")
    }

    @Test
    fun `a fork of a chat that is not stored shows an error and goes back`() = runViewModelTest(viewModels) {
        navigator.navigationActions.test {
            createViewModel(forkFromChatId = "gone")

            assertThat(awaitItem()).isEqualTo(NavigationAction.NavigateBack())
        }

        assertThat(errorChannel.sent.calls.map { it.error }).containsExactly(DataError.NotFound())
    }
}
