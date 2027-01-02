package org.lerchenflo.schneaggchatv3mp.games.domain.music

import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks.arenaSong
import org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks.blocksSong
import org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks.boardSong
import org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks.cardsSong
import org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks.cosySong
import org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks.partySong
import org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks.quizSong
import org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks.racerSong
import org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks.runnerSong
import org.lerchenflo.schneaggchatv3mp.games.domain.music.tracks.wordsSong

/** The background music of the games, shared by games of the same kind. [newSong] writes its notes, the sound is computed by a [SongRenderer]. */
enum class GameTrack(val newSong: () -> Song) {
    RACER(::racerSong),
    RUNNER(::runnerSong),
    BLOCKS(::blocksSong),
    ARENA(::arenaSong),
    PARTY(::partySong),
    QUIZ(::quizSong),
    CARDS(::cardsSong),
    BOARD(::boardSong),
    WORDS(::wordsSong),
    COSY(::cosySong),
}

/** What is heard in the lobby and in the matches of an online game. */
val LiveGameId.track: GameTrack
    get() = when (this) {
        LiveGameId.RACER_LIVE -> GameTrack.RACER
        LiveGameId.RUNNER_LIVE, LiveGameId.SCHNEAGG_RODEO_LIVE -> GameTrack.RUNNER
        LiveGameId.BLOCKFALL_LIVE, LiveGameId.TOWER_LIVE -> GameTrack.BLOCKS
        LiveGameId.SCHNEAGG_IO, LiveGameId.BOOM_GRID_LIVE, LiveGameId.MAZE_LIVE -> GameTrack.ARENA
        LiveGameId.SWIPE_LIVE, LiveGameId.ELEMENTS_LIVE, LiveGameId.SALT_LIVE -> GameTrack.PARTY
        LiveGameId.ODD_ONE_OUT_LIVE, LiveGameId.CATEGORIES_LIVE, LiveGameId.WHO_WROTE_IT_LIVE, LiveGameId.PARTY_LIVE -> GameTrack.QUIZ
        LiveGameId.JASS_LIVE, LiveGameId.TAROCK_LIVE, LiveGameId.BLACKJACK_LIVE, LiveGameId.YATZI_LIVE -> GameTrack.CARDS
        LiveGameId.CHESS_LIVE, LiveGameId.SCHNEAGGO_LIVE, LiveGameId.TIC_TAC_TOE_LIVE, LiveGameId.FOUR_IN_A_ROW_LIVE -> GameTrack.BOARD
        LiveGameId.WORDLE_LIVE -> GameTrack.WORDS
        LiveGameId.SCHNEAGGGUESS_LIVE, LiveGameId.DRAW_GUESS_LIVE, LiveGameId.UNDERCOVER_LIVE -> GameTrack.COSY
    }
