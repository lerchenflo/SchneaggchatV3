package org.lerchenflo.schneaggchatv3mp.utilities.notifications

import assertk.assertThat
import assertk.assertions.isEmpty
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import java.io.File
import kotlin.test.Test

private val EXTENSION_FOLDER = File("../iosApp/SchneaggchatNotificationServiceExtension")

/** The iPhone's push extension has its own list of games: one that is missing there asks the user to update the app. */
class IosGameInviteTextsTest {

    private val service = File(EXTENSION_FOLDER, "NotificationService.swift").readText()
    private val strings = File(EXTENSION_FOLDER, "NotificationStrings.swift").readText()

    @Test
    fun `every live game has its texts in the push extension`() {
        val missing = LiveGameId.entries.filter { textKeysOf(it) == null }

        assertThat(missing).isEmpty()
    }

    // The Austrian table is translated by hand and falls back to the German one
    @Test
    fun `the texts are there in English, German and Italian`() {
        val keys = LiveGameId.entries.mapNotNull { textKeysOf(it) }.flatten()
        val missing = listOf("englishStrings", "germanStrings", "italianStrings").flatMap { table ->
            val entries = strings.substringAfter("let $table:").substringBefore("\n    ]")
            keys.filterNot { ".$it:" in entries }.map { "$table.$it" }
        }

        assertThat(missing).isEmpty()
    }

    private fun textKeysOf(game: LiveGameId): List<String>? =
        Regex("""case "${game.name}": return LiveGameTexts\(name: \.(\w+), line: \.(\w+)\)""").find(service)?.destructured?.toList()
}
