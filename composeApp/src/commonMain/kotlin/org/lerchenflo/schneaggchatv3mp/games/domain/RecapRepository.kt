package org.lerchenflo.schneaggchatv3mp.games.domain

import org.lerchenflo.schneaggchatv3mp.app.domain.DataError
import org.lerchenflo.schneaggchatv3mp.app.domain.DataResult

/** The yearly recap of the logged-in user. Online only, nothing is stored. */
interface RecapRepository {
    suspend fun getRecap(year: Int): DataResult<Recap, DataError>
}
