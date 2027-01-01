package org.lerchenflo.schneaggchatv3mp.app.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.sharedcontent.SharedContentTab
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.split.editor.SplitTransferDraft
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong

sealed interface Route : NavKey {

    // Chat - Feature
    @Serializable
    data object ChatSelector: Route
    @Serializable
    data object MessageChatSelector: Route
    @Serializable
    data class Chat(val chatId: String, val highlightMessageId: String? = null): Route
    /** [searchText] fills the search box, e.g. with the name the chat list had no friend for. */
    @Serializable
    data class NewChat(val searchText: String = ""): Route

    /**
     * Popup over the current screen for a user the own user is not friends with: send or accept a
     * friend request. [name] and [commonFriendCount] are what the caller already knows (e.g. the
     * group member name), used as long as the user is not stored locally.
     */
    @Serializable
    data class UserPopup(val userId: String, val name: String? = null, val commonFriendCount: Int? = null): Route

    /** [forkFromChatId] set: fork mode, the new group is a fork of that GROUP chat. */
    @Serializable
    data class GroupCreator(val forkFromChatId: String? = null): Route
    @Serializable
    data object AutoLoginCredChecker: Route

    @Serializable
    data object Login: Route
    /** [identifier] and [password] carry what was typed on the login screen; an identifier with "@" fills the email step. */
    @Serializable
    data class SignUp(val identifier: String = "", val password: String = ""): Route
    @Serializable
    data object EmailVerifiedCheck: Route


    @Serializable
    data class ChatDetails(val chatId: String): Route

    /** Images, links and polls shared in one chat. [initialTab] picks which tab opens first. */
    @Serializable
    data class ChatSharedContent(
        val chatId: String,
        val initialTab: SharedContentTab = SharedContentTab.IMAGES
    ): Route

    @Serializable
    data class ChatExtension(
        val extensionId: String
    ): Route

    /** Create ([itemId] null) or edit an entry of a money split. [transfer] prefills a new money transfer. */
    @Serializable
    data class SplitExpenseEditor(
        val extensionId: String,
        val itemId: String? = null,
        val transfer: SplitTransferDraft? = null,
    ): Route

    @Serializable
    data object Birthdays: Route

    // openRequestId makes every deep link into the map a distinct NavKey. Without it, opening the
    // same entry (or picking a location for the same event) twice produces a route equal to the one
    // already in the map tab's backstack, so the NavEntry and its ViewModel are reused and the
    // popup/camera focus - which only runs on ViewModel creation - never fires again.
    @Serializable
    data class Schneaggmap(
        val initialEntryId: String? = null,
        val currentlyEditedEvent: Event? = null,
        val openRequestId: Long = 0L,
        /**
         * Camera target when the map opens: one position is centered (an event's location), several
         * are fitted into view (a group's members and event).
         */
        val focusArea: List<LatLong> = emptyList(),
        /** User whose info card opens when the map opens, once they show up with a location. */
        val focusUserId: String? = null,
    ): Route

    @Serializable
    data class FriendCompass(val targetUserId: String? = null): Route

    // EVENTS
    @Serializable
    data class Events(val selectedEventId: String? = null, val selectedEvent: Event? = null): Route

    /** One event as a bottom sheet, for guests and its creator. [distanceMeters] from the own position, null when unknown. */
    @Serializable
    data class EventDetail(val eventId: String, val distanceMeters: Double? = null): Route




    //SETTINGS
    @Serializable
    data object SettingsScreen: Route

    @Serializable
    data object DeveloperSettings: Route

    @Serializable
    data object UserSettings: Route

    /** Editing the own tags, opened from the user settings. */
    @Serializable
    data object AboutMe: Route

    @Serializable
    data object PrivacyAndSecuritySettings: Route

    @Serializable
    data object LoggedInDevices: Route

    @Serializable
    data object NotificationSettings: Route

    @Serializable
    data object NotificationAreas: Route

    /** Optional step-by-step privacy setup, opened from the settings screen. */
    @Serializable
    data object PrivacySetup: Route

    /** Draw a new notification area ([areaId] null) or change one. */
    @Serializable
    data class NotificationAreaEditor(val areaId: String? = null): Route

    @Serializable
    data object AppearanceSettings: Route

    @Serializable
    data object MiscSettings: Route

    @Serializable
    data object SchneaggmapSettings: Route

    /** [openEntryId]: entry whose details open right away, e.g. from a tapped `@feedback` link in a chat. */
    @Serializable
    data class Feedback(val openEntryId: String? = null): Route







    //GAMES
    @Serializable
    data object GamesSelector: Route

    @Serializable
    data object DartCounter: Route

    @Serializable
    data object JassCounter: Route

    @Serializable
    data object Undercover: Route

    @Serializable
    data object TicTacToe: Route

    @Serializable
    data object FourInARow: Route

    @Serializable
    data object TowerStack: Route

    @Serializable
    data object Yatzi: Route

    @Serializable
    data object Tetris: Route

    @Serializable
    data object Morse: Route

    @Serializable
    data object SchneaggaHus: Route

    @Serializable
    data object GridRush: Route

    @Serializable
    data object CChallenge: Route

    @Serializable
    data object OddOneOut: Route

    @Serializable
    data object SchneaggRodeo: Route

    @Serializable
    data object SnailRush: Route

    @Serializable
    data object Recap: Route

    @Serializable
    data object CoinFlip: Route

    @Serializable
    data object FingerPicker: Route

    @Serializable
    data object FuelCalculator: Route

    @Serializable
    data object Game2048: Route

    @Serializable
    data object Honeycomb: Route

    @Serializable
    data object Crossword: Route

    @Serializable
    data object Wordle: Route

    @Serializable
    data object FeatureQuiz: Route

    @Serializable
    data object Schneaggguess: Route

    /** One game of 5 rounds in [regionId], or today's daily when it is null. */
    @Serializable
    data class SchneaggguessGame(val regionId: String?): Route

    /** Online games: lobby list, lobby and match, all on one screen that follows the server. */
    /** [invitedLobbyId]: joins this lobby right away; [openRequestId] as for [Schneaggmap]; [gameToHost]: opens an own lobby for this game right away. */
    @Serializable
    data class LiveGames(val invitedLobbyId: String? = null, val openRequestId: Long = 0L, val gameToHost: LiveGameId? = null): Route

}