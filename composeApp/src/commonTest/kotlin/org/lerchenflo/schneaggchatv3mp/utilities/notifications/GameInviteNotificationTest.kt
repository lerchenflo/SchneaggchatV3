package org.lerchenflo.schneaggchatv3mp.utilities.notifications

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEqualTo
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.datasource.network.AppJson
import org.lerchenflo.schneaggchatv3mp.datasource.network.socket.SocketConnectionMessage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_tictactoe_title
import schneaggchatv3mp.composeapp.generated.resources.live_game_tictactoe_description
import schneaggchatv3mp.composeapp.generated.resources.live_invite_text
import schneaggchatv3mp.composeapp.generated.resources.live_invite_unknown_text
import schneaggchatv3mp.composeapp.generated.resources.live_update_required
import kotlin.test.Test
import kotlin.time.Instant

private const val LOBBY_ID = "65f1c0ffee0000000000abcd"
private const val INVITER_ID = "65f1c0ffee00000000001234"
private const val EXPIRES_AT = 1_798_729_200_000L

/** The invite to a live game as the server sends it, from the bytes to the notification. */
class GameInviteNotificationTest {

    @Test
    fun `the push of the server is read completely`() {
        assertThat(PayloadDecoder.decode(pushData())).isEqualTo(invite())
    }

    @Test
    fun `the socket message carries the same invite as the push`() {
        val json = """{"_class":"gameinvite","lobbyId":"$LOBBY_ID","gameId":"TIC_TAC_TOE_LIVE","inviterId":"$INVITER_ID",""" +
            """"inviterName":"Anna","message":"Come on","expiresAt":$EXPIRES_AT}"""

        val message = AppJson.instance.decodeFromString<SocketConnectionMessage>(json)

        assertThat(message).isEqualTo(
            SocketConnectionMessage.GameInvite(LOBBY_ID, "TIC_TAC_TOE_LIVE", INVITER_ID, "Anna", "Come on", EXPIRES_AT),
        )
    }

    @Test
    fun `the notification leads to the lobby and disappears with the invite`() = runTest {
        val content = resolveLocalizedContent(invite())

        assertThat(content).isEqualTo(
            NotificationContent(
                id = gameInviteNotificationId(LOBBY_ID),
                title = getString(Res.string.live_invite_text, "Anna", getString(Res.string.games_tictactoe_title)),
                body = "Come on",
                avatarUserId = INVITER_ID,
                liveLobbyId = LOBBY_ID,
                expiresAt = Instant.fromEpochMilliseconds(EXPIRES_AT),
                kind = NotificationKind.SOCIAL,
            ),
        )
    }

    @Test
    fun `without own words the notification says what the game is about`() = runTest {
        val content = resolveLocalizedContent(invite(message = ""))

        assertThat(content?.body).isEqualTo(getString(Res.string.live_game_tictactoe_description))
    }

    @Test
    fun `a game this version does not know asks for an update`() = runTest {
        val content = resolveLocalizedContent(invite(gameId = "GAME_OF_TOMORROW_LIVE", message = ""))

        assertThat(content?.title).isEqualTo(getString(Res.string.live_invite_unknown_text, "Anna"))
        assertThat(content?.body).isEqualTo(getString(Res.string.live_update_required))
        assertThat(content?.liveLobbyId).isEqualTo(LOBBY_ID)
    }

    @Test
    fun `the fallback still names the friend and leads to the same lobby`() = runTest {
        val content = resolveFallbackContent(invite())

        assertThat(content?.id).isEqualTo(gameInviteNotificationId(LOBBY_ID))
        assertThat(content?.title).isEqualTo("Anna")
        assertThat(content?.body).isEqualTo("Come on")
        assertThat(content?.liveLobbyId).isEqualTo(LOBBY_ID)
    }

    @Test
    fun `invites to two lobbies do not replace each other`() {
        assertThat(gameInviteNotificationId(LOBBY_ID)).isNotEqualTo(gameInviteNotificationId(INVITER_ID))
    }

    /** What `toPushData` of the server makes of a `GameInviteNotificationResponse`: every value is a string. */
    private fun pushData(): Map<String, String> = Json.decodeFromString(
        """{"_class":"game_invite","lobbyId":"$LOBBY_ID","gameId":"TIC_TAC_TOE_LIVE","inviterId":"$INVITER_ID",""" +
            """"inviterName":"Anna","message":"Come on","expiresAt":"$EXPIRES_AT","type":"game_invite"}""",
    )

    private fun invite(gameId: String = "TIC_TAC_TOE_LIVE", message: String = "Come on") = DecodedNotification.GameInvite(
        lobbyId = LOBBY_ID,
        gameId = gameId,
        inviterId = INVITER_ID,
        inviterName = "Anna",
        message = message,
        expiresAt = EXPIRES_AT,
    )
}
