package org.lerchenflo.schneaggchatv3mp.app.domain

import org.lerchenflo.schneaggchatv3mp.BASE_SERVER_URL
import org.lerchenflo.schneaggchatv3mp.app.data.ChangelogEntry

/** Information about the app itself: installed version, changelog, server reachability. */
interface AppInfoRepository {

    /** Version name of the installed app, e.g. "3.4.1". */
    fun getVersionName(): String

    /** @return true if the server at [serverUrl] answers */
    suspend fun testServer(serverUrl: String = BASE_SERVER_URL): Boolean

    /**
     * The changelog entry for [version] from the README on GitHub, null if offline or not found. While
     * the version is in beta there, the entry's version says so ("3.1.3_beta1").
     */
    suspend fun getChangeLog(version: String): ChangelogEntry?
}
