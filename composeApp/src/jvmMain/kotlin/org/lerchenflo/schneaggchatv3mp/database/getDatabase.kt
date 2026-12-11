package org.lerchenflo.schneaggchatv3mp.database

import androidx.room.Room
import androidx.room.RoomDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.utilities.device.desktopAppDataDir
import java.io.File


fun desktopAppDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> {
    val dbFile = File(desktopAppDataDir(), AppDatabase.DB_NAME)
    return Room.databaseBuilder<AppDatabase>(dbFile.absolutePath)
}

