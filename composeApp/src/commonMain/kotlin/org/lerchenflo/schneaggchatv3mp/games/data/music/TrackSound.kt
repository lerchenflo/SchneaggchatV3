package org.lerchenflo.schneaggchatv3mp.games.data.music

import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import org.lerchenflo.schneaggchatv3mp.games.domain.music.Song
import org.lerchenflo.schneaggchatv3mp.games.domain.music.SongRenderer

/**
 * The computed sound of a [track], about 11 MB once all of it was played. [position] is the bar to go on with after a pause.
 */
internal class TrackSound(val track: GameTrack, private val song: Song) {
    private var renderer: SongRenderer? = SongRenderer(song)
    private val bars = ArrayList<ShortArray>(song.barCount)

    var position = 0

    /**
     * Gives the bar that follows [bar], after the last one the first again.
     * Keywords: bar, next, loop, position
     */
    fun barAfter(bar: Int): Int = (bar + 1) % song.barCount

    /**
     * Gives the samples of a [bar] and computes them the first time. Only for one thread at a time.
     * Keywords: bar, samples, render, cache, music
     */
    fun samplesOf(bar: Int): ShortArray {
        while (bars.size <= bar) bars += checkNotNull(renderer).renderBar()
        // Its notes need a lot of memory and nobody asks for them again
        if (bars.size == song.barCount) renderer = null
        return bars[bar]
    }
}
