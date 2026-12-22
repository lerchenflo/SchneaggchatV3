package org.lerchenflo.schneaggchatv3mp.chat.domain

import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlin.test.Test
import kotlin.time.Duration.Companion.days

/** Which media downloads by itself: up to 7 days on any connection, up to 60 days on Wi-Fi, older never. */
class MediaAutoDownloadTest {

    private val now = 1_800_000_000_000L

    private fun daysAgo(days: Int) = now - days.days.inWholeMilliseconds

    @Test
    fun `media of the last week downloads on any connection`() {
        assertThat(isInMediaAutoDownloadWindow(daysAgo(7), now, onWifi = false)).isTrue()
        assertThat(isInMediaAutoDownloadWindow(daysAgo(7), now, onWifi = true)).isTrue()
    }

    @Test
    fun `older media still on the server downloads only on wifi`() {
        assertThat(isInMediaAutoDownloadWindow(daysAgo(8), now, onWifi = false)).isFalse()
        assertThat(isInMediaAutoDownloadWindow(daysAgo(8), now, onWifi = true)).isTrue()
        assertThat(isInMediaAutoDownloadWindow(daysAgo(60), now, onWifi = true)).isTrue()
    }

    @Test
    fun `media the server deleted after 60 days never downloads by itself`() {
        assertThat(isInMediaAutoDownloadWindow(daysAgo(61), now, onWifi = true)).isFalse()
    }
}
