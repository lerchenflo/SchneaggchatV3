package org.lerchenflo.schneaggchatv3mp.games.data.local

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.serialization.json.Json
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.games.data.remote.dto.SchneaggguessRegionsResponse
import org.lerchenflo.schneaggchatv3mp.utilities.media.writeWholeFile

/** Raise the number when the response gets a new field: the server sends nothing for a version the app already has. */
const val SCHNEAGGGUESS_REGION_FILE_NAME = "schneaggguess_regions_1.json"

/**
 * The Schneaggguess region list on this device, as the server sent it: levels this app version
 * doesn't know are kept too, so they show up after an app update. It holds no user data and stays
 * on a logout (user, 2026-12-22). Reading and writing never throw, the list can always be loaded again.
 */
class SchneaggguessRegionFile(
    private val file: Path,
    private val logger: Logger,
) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Null when there is no usable file. */
    suspend fun read(): SchneaggguessRegionsResponse? = withContext(Dispatchers.IO) {
        try {
            if (!SystemFileSystem.exists(file)) return@withContext null
            val content = SystemFileSystem.source(file).buffered().use { it.readByteArray() }
            json.decodeFromString<SchneaggguessRegionsResponse>(content.decodeToString())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.logError("Schneaggguess: reading the stored regions failed (${e.message})")
            null
        }
    }

    suspend fun write(response: SchneaggguessRegionsResponse) = withContext(Dispatchers.IO) {
        try {
            writeWholeFile(
                directory = checkNotNull(file.parent).toString(),
                fileName = file.name,
                data = json.encodeToString(response).encodeToByteArray(),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.logError("Schneaggguess: storing the regions failed (${e.message})")
        }
    }
}
