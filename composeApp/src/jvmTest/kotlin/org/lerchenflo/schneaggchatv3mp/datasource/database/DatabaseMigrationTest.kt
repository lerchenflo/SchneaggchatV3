package org.lerchenflo.schneaggchatv3mp.datasource.database

import androidx.room.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.toMessage
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The first version whose data an app update keeps; older databases are wiped on purpose. */
private const val FIRST_MIGRATED_VERSION = 115

/**
 * Opens databases of older app versions the way the app does ([CreateAppDatabase]). Room itself checks
 * that a migrated table matches its entity and throws if not. The old databases are built from the
 * exported schemas (`composeApp/schemas`).
 */
class DatabaseMigrationTest {

    private val folder: File = Files.createTempDirectory("migration-test").toFile()
    private val schemas = File("schemas/${AppDatabase::class.qualifiedName}")

    @AfterTest
    fun deleteFolder() {
        folder.deleteRecursively()
    }

    private fun schemaVersions(): List<Int> =
        schemas.listFiles().orEmpty().mapNotNull { it.nameWithoutExtension.toIntOrNull() }.sorted()

    /** A database file as the app version with database [version] created it, filled by [fill]. */
    private fun createOldDatabase(version: Int, fill: SQLiteConnection.() -> Unit): File {
        val schema = Json.parseToJsonElement(File(schemas, "$version.json").readText()).jsonObject.getValue("database").jsonObject
        val file = File(folder, "$version.db")
        val connection = BundledSQLiteDriver().open(file.absolutePath)
        schema.getValue("entities").jsonArray.map { it.jsonObject }.forEach { table ->
            connection.execSQL(table.createSql(table))
            table["indices"]?.jsonArray?.forEach { connection.execSQL(it.jsonObject.createSql(table)) }
        }
        schema.getValue("setupQueries").jsonArray.forEach { connection.execSQL(it.jsonPrimitive.content) }
        connection.execSQL("PRAGMA user_version = $version")
        connection.fill()
        connection.close()
        return file
    }

    private fun JsonObject.createSql(table: JsonObject): String =
        getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table.getValue("tableName").jsonPrimitive.content)

    private fun <T> openLikeTheApp(file: File, check: suspend (AppDatabase) -> T): T {
        val database = CreateAppDatabase(Room.databaseBuilder<AppDatabase>(file.absolutePath)).getDatabase()
        return try {
            runBlocking { check(database) }
        } finally {
            database.close()
        }
    }

    /** A version bump without a migration would wipe everything silently: the sync cursor would be gone. */
    @Test
    fun everyVersionFrom115OnKeepsItsData() {
        val versions = schemaVersions().filter { it >= FIRST_MIGRATED_VERSION }
        assertTrue(FIRST_MIGRATED_VERSION in versions, "No exported schemas in ${schemas.absolutePath}")

        versions.forEach { version ->
            val file = createOldDatabase(version) { execSQL("INSERT INTO sync_cursors (name, version) VALUES ('kept', 42)") }
            val cursor = openLikeTheApp(file) { it.syncCursorDao().getSyncCursor("kept") }
            assertEquals(42L, cursor, "Database $version was wiped on the update: migration missing")
        }
    }

    @Test
    fun from115PictureAndVoiceFileMoveToOneField() {
        fun SQLiteConnection.insertMessage(id: String, type: String, pictureUrl: String?, audioPath: String?) = execSQL(
            """INSERT INTO messages (id, msgType, content, pictureUrl, audioPath, senderId, chatId, sendDate, updatedAt,
                deleted, edited, myMessage, readByMe, sent, reactions, version, createdVersion, mediaExpired)
                VALUES ('$id', '$type', 'text of $id', ${pictureUrl.sql()}, ${audioPath.sql()}, 'user', 'chat', 1000, '1000',
                0, 0, 0, 1, 1, '[]', 7, 7, 1)"""
        )
        val file = createOldDatabase(115) {
            insertMessage("image", "IMAGE", pictureUrl = "/old/folder/image_bild.drawable", audioPath = null)
            insertMessage("voice", "AUDIO", pictureUrl = null, audioPath = "voice_voicemsg.m4a")
            insertMessage("emptyImage", "IMAGE", pictureUrl = "", audioPath = null)
            insertMessage("text", "TEXT", pictureUrl = null, audioPath = null)
        }

        openLikeTheApp(file) { database ->
            suspend fun message(id: String) = assertNotNull(database.messageDao().getMessageById(id), "$id is gone").toMessage()

            assertEquals("/old/folder/image_bild.drawable", message("image").mediaPath)
            assertEquals("voice_voicemsg.m4a", message("voice").mediaPath)
            assertNull(message("emptyImage").mediaPath)
            assertNull(message("text").mediaPath)

            val text = message("text")
            assertEquals("text of text", text.content)
            assertEquals(7, text.version)
            assertTrue(text.mediaExpired)
        }
    }

    @Test
    fun from116MessagesAndReadersStayAndAreNoFilesAndNotViewOnce() {
        val file = createOldDatabase(116) {
            execSQL(
                """INSERT INTO messages (id, msgType, content, mediaPath, senderId, chatId, sendDate, updatedAt,
                    deleted, edited, myMessage, readByMe, sent, reactions, version, createdVersion, mediaExpired)
                    VALUES ('image', 'IMAGE', 'caption', 'image_bild.drawable', 'user', 'chat', 1000, '1000',
                    0, 0, 0, 1, 1, '[]', 7, 7, 0)"""
            )
            execSQL("INSERT INTO message_readers (messageId, readerID, readDate) VALUES ('image', 'reader', '2000')")
        }

        openLikeTheApp(file) { database ->
            val message = assertNotNull(database.messageDao().getMessageById("image"), "message is gone").toMessage()

            assertEquals("caption", message.content)
            assertEquals("image_bild.drawable", message.mediaPath)
            assertNull(message.file)
            assertEquals(false, message.viewOnce)

            val reader = message.readers.single()
            assertEquals("reader", reader.readerId)
            assertEquals("2000", reader.readDate)
            assertNull(reader.openedAt)
        }
    }

    private fun String?.sql() = this?.let { "'$it'" } ?: "NULL"
}
