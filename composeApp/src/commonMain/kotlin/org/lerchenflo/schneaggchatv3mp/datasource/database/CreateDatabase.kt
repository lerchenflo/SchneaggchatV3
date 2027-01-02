package org.lerchenflo.schneaggchatv3mp.datasource.database

import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * 116: the two file fields of a message become one. A message only ever had the one of its type, so
 * the one that is set moves to `mediaPath`.
 */
private val MIGRATION_115_116 = object : Migration(115, 116) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE messages ADD COLUMN mediaPath TEXT")
        connection.execSQL("UPDATE messages SET mediaPath = COALESCE(NULLIF(pictureUrl, ''), NULLIF(audioPath, ''))")
        connection.execSQL("ALTER TABLE messages DROP COLUMN pictureUrl")
        connection.execSQL("ALTER TABLE messages DROP COLUMN audioPath")
    }
}

/**
 * 117: sent files (name and size) and view-once messages (the mark, and when each reader opened it).
 * Stored messages are neither, so the defaults are right for them and nothing has to be loaded again.
 */
private val MIGRATION_116_117 = object : Migration(116, 117) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE messages ADD COLUMN file TEXT")
        connection.execSQL("ALTER TABLE messages ADD COLUMN viewOnce INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE message_readers ADD COLUMN openedAt INTEGER")
    }
}

/**
 * Every version from 115 on has a migration, so an app update keeps all chats and pictures. Only older
 * databases are wiped and loaded again from the server; a forgotten migration would do the same
 * without any error, `DatabaseMigrationTest` catches that.
 */
class CreateAppDatabase(private val builder: RoomDatabase.Builder<AppDatabase>) {

    fun getDatabase(): AppDatabase {
        return builder
            .addMigrations(MIGRATION_115_116, MIGRATION_116_117)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }

}