package org.lerchenflo.schneaggchatv3mp.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import org.lerchenflo.schneaggchatv3mp.utilities.device.desktopAppDataDir
import java.io.File

fun desktopDatastoreBuilder(): DataStore<Preferences> {
    val savefile = File(desktopAppDataDir(), DATA_STORE_FILE_NAME)

    return createDataStore {
        savefile.absolutePath
    }
}