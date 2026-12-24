package org.lerchenflo.schneaggchatv3mp.games.presentation.undercover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSave
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UNDERCOVER_SNAPSHOT_VERSION
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverEngine
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverGame
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverMove
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverSetup
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverSnapshot
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.UndercoverWordPair
import org.lerchenflo.schneaggchatv3mp.games.domain.undercover.undercoverWordPairsFor
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSaveSession
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadController
import org.lerchenflo.schneaggchatv3mp.utilities.device.LanguageService

class UndercoverViewModel(
    private val languageService: LanguageService,
    gameSaveRepository: GameSaveRepository,
    gameHighscoreRepository: GameHighscoreRepository,
) : ViewModel() {

    private val engine = UndercoverEngine()

    private val _state = MutableStateFlow(UndercoverState())

    private val highscoreUpload = HighscoreUploadController(
        game = GameId.UNDERCOVER,
        repository = gameHighscoreRepository,
        scope = viewModelScope,
    )

    val state = combine(_state, highscoreUpload.state) { state, upload ->
        state.copy(highscoreUpload = upload)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UndercoverState(),
    )

    private var revealAutoHideJob: Job? = null

    /** The round's word pair. Kept out of the state so only the player at the screen sees a word. */
    private var selectedWordPair: UndercoverWordPair? = null

    /** Loaded once for the current language instead of blocking the main thread on every check. */
    private var wordPairs: List<UndercoverWordPair> = emptyList()

    private val saveSession = GameSaveSession(
        game = GameId.UNDERCOVER,
        serializer = UndercoverSnapshot.serializer(),
        schemaVersion = UNDERCOVER_SNAPSHOT_VERSION,
        repository = gameSaveRepository,
        scope = viewModelScope,
    )

    init {
        viewModelScope.launch {
            wordPairs = undercoverWordPairsFor(languageService.getAppLanguage())
            _state.update { it.copy(wordListReady = wordPairs.isNotEmpty()) }
        }
        saveSession.bind(
            snapshot = ::snapshotOrNull,
            onRestore = ::restore,
            onAppBackgrounded = ::hideOpenWord,
        )
    }

    fun onAction(action: UndercoverAction) {
        when (action) {
            UndercoverAction.OnShowPlayerSelector -> _state.update { it.copy(showPlayerSelector = true) }
            UndercoverAction.OnHidePlayerSelector -> _state.update { it.copy(showPlayerSelector = false) }
            is UndercoverAction.OnPlayersSelected -> setSetupPlayers(action.players)
            is UndercoverAction.OnRemoveSetupPlayer -> updateSetup { it.without(action.name) }
            UndercoverAction.OnIncrementMrWhiteCount -> updateSetup { it.withRoleCounts(mrWhiteDelta = 1) }
            UndercoverAction.OnDecrementMrWhiteCount -> updateSetup { it.withRoleCounts(mrWhiteDelta = -1) }
            UndercoverAction.OnIncrementUndercoverCount -> updateSetup { it.withRoleCounts(undercoverDelta = 1) }
            UndercoverAction.OnDecrementUndercoverCount -> updateSetup { it.withRoleCounts(undercoverDelta = -1) }
            is UndercoverAction.OnToggleAutoHide -> _state.update { it.copy(autoHideEnabled = action.enabled) }
            UndercoverAction.OnIncrementAutoHideSeconds ->
                _state.update { it.copy(autoHideSeconds = (it.autoHideSeconds + 1).coerceAtMost(30)) }
            UndercoverAction.OnDecrementAutoHideSeconds ->
                _state.update { it.copy(autoHideSeconds = (it.autoHideSeconds - 1).coerceAtLeast(1)) }
            is UndercoverAction.OnToggleMrWhiteTip -> _state.update { it.copy(mrWhiteTipEnabled = action.enabled) }
            UndercoverAction.OnShowRules -> _state.update { it.copy(showRulesDialog = true) }
            UndercoverAction.OnHideRules -> _state.update { it.copy(showRulesDialog = false) }
            UndercoverAction.OnStartGame -> startGame()

            UndercoverAction.OnConfirmPlayerIdentity ->
                if (applyMove(UndercoverMove.ConfirmIdentity)) scheduleAutoHideIfEnabled()
            UndercoverAction.OnHideAndPassPhone -> hideAndPassPhone()
            UndercoverAction.OnPickRandomStarter -> applyMove(UndercoverMove.PickRandomStarter)
            UndercoverAction.OnConfirmStarter -> applyMove(UndercoverMove.ConfirmStarter)
            UndercoverAction.OnStartVoting -> applyMove(UndercoverMove.StartVoting)
            is UndercoverAction.OnSelectVote -> applyMove(UndercoverMove.SelectVote(action.playerId))
            UndercoverAction.OnConfirmVote -> applyMove(UndercoverMove.ConfirmVote)
            UndercoverAction.OnContinueAfterVotingResult -> continueAfterVotingResult()
            is UndercoverAction.OnMrWhiteGuessChange -> updateMrWhiteGuessInput(action.guess)
            UndercoverAction.OnSubmitMrWhiteGuess -> submitMrWhiteGuess()
            UndercoverAction.OnRestartWithSamePlayers -> if (engine.isOver(_state.value.game)) startGame()
            UndercoverAction.OnResetGame -> resetGame()

            UndercoverAction.OnOpenSniff -> openSniff()
            is UndercoverAction.OnSelectSniffPlayer -> selectSniffPlayer(action.playerId)
            UndercoverAction.OnConfirmSniffIdentity -> confirmSniffIdentity()
            UndercoverAction.OnCloseSniff -> closeSniff()

            UndercoverAction.OnUploadHighscores -> highscoreUpload.upload()
            UndercoverAction.OnDeclineHighscoreUpload -> highscoreUpload.decline()

            UndercoverAction.OnLeave -> {
                hideOpenWord()
                saveSession.persistNow()
            }
        }
    }

    // ─── Setup ────────────────────────────────────────────────────────────────

    private fun updateSetup(change: (UndercoverSetup) -> UndercoverSetup) =
        _state.update { it.copy(setup = change(it.setup)) }

    private fun setSetupPlayers(players: List<GamePlayer>) {
        updateSetup { setup ->
            setup.copy(
                players = players.map { it.name },
                playerUserIds = players.mapNotNull { player -> player.userId?.let { player.name to it } }.toMap(),
            ).withValidRoleCounts()
        }
        _state.update { it.copy(showPlayerSelector = false) }
    }

    private fun startGame() {
        val current = _state.value
        if (!current.canStartGame) return
        highscoreUpload.reset()

        selectedWordPair = engine.pickWordPair(wordPairs) ?: return
        _state.update { it.withoutSniff().copy(mrWhiteGuessInput = "") }
        setGame(engine.deal(current.setup))
    }

    private fun resetGame() {
        cancelAutoHide()
        highscoreUpload.reset()
        saveSession.clear()
        selectedWordPair = null
        _state.update {
            UndercoverState(
                setup = it.setup.withValidRoleCounts(),
                autoHideEnabled = it.autoHideEnabled,
                autoHideSeconds = it.autoHideSeconds,
                mrWhiteTipEnabled = it.mrWhiteTipEnabled,
                wordListReady = it.wordListReady,
            )
        }
    }

    // ─── Round ────────────────────────────────────────────────────────────────

    /** Returns whether [move] was allowed and changed the round. */
    private fun applyMove(move: UndercoverMove): Boolean {
        val before = _state.value.game
        val after = engine.apply(before, move)
        if (after == before) return false
        setGame(after)
        // Wins go to each winner's own account; the controller skips players without one
        if (engine.isOver(after)) highscoreUpload.offer(GameDifficulty.MEDIUM, engine.results(after))
        return true
    }

    /** Shows [game]; a word is only part of the state while the reveal of its player is open. */
    private fun setGame(game: UndercoverGame) {
        val reader = game.currentRevealPlayer.takeIf { game.phase == UndercoverPhase.REVEAL }
        _state.update {
            it.copy(
                game = game,
                revealWord = reader?.let(::wordFor),
                revealMrWhiteTip = reader?.let(::mrWhiteTipFor),
            )
        }
    }

    private fun wordFor(player: UndercoverPlayer): String? = selectedWordPair?.wordFor(player.actualRole)

    private fun mrWhiteTipFor(player: UndercoverPlayer): String? =
        if (_state.value.mrWhiteTipEnabled) selectedWordPair?.tipFor(player.actualRole) else null

    private fun hideAndPassPhone() {
        if (applyMove(UndercoverMove.PassPhone)) cancelAutoHide()
    }

    /**
     * Puts an open reveal back behind the pass-the-phone screen, the same way a restored save does.
     * Deliberately does not advance: the player whose turn it is may not have read their word yet.
     * Cancelling the auto-hide matters too - its delay keeps running while backgrounded and would
     * otherwise skip that player entirely.
     */
    private fun hideRevealedWord() {
        if (applyMove(UndercoverMove.HideWord)) cancelAutoHide()
    }

    /** Whoever picks the phone up next must not see a word that was left open. */
    private fun hideOpenWord() {
        closeSniff()
        hideRevealedWord()
    }

    private fun continueAfterVotingResult() {
        if (!applyMove(UndercoverMove.ContinueAfterVote)) return
        if (_state.value.game.phase == UndercoverPhase.MR_WHITE_GUESS) {
            _state.update { it.copy(mrWhiteGuessInput = "") }
        }
    }

    private fun updateMrWhiteGuessInput(newValue: String) {
        if (_state.value.game.phase != UndercoverPhase.MR_WHITE_GUESS) return
        _state.update { it.copy(mrWhiteGuessInput = newValue) }
    }

    private fun submitMrWhiteGuess() {
        val civilianWord = selectedWordPair?.civilianWord ?: return
        applyMove(UndercoverMove.GuessWord(guess = _state.value.mrWhiteGuessInput, civilianWord = civilianWord))
    }

    // ─── Sniff ────────────────────────────────────────────────────────────────

    private fun openSniff() {
        if (!_state.value.game.canSniff) return
        _state.update { it.withoutSniff().copy(sniffStep = SniffStep.SELECT_PLAYER) }
    }

    /** Picking a name only asks for confirmation - the word stays hidden until the player confirms it is them. */
    private fun selectSniffPlayer(playerId: String) {
        val current = _state.value
        if (current.sniffStep != SniffStep.SELECT_PLAYER) return
        if (current.game.alivePlayers.none { it.id == playerId }) return
        _state.update { it.copy(sniffStep = SniffStep.CONFIRM_IDENTITY, sniffPlayerId = playerId) }
    }

    private fun confirmSniffIdentity() {
        val current = _state.value
        if (current.sniffStep != SniffStep.CONFIRM_IDENTITY) return
        val player = current.sniffPlayer ?: return
        _state.update {
            it.copy(
                sniffStep = SniffStep.REVEAL,
                sniffWord = wordFor(player),
                sniffMrWhiteTip = mrWhiteTipFor(player),
            )
        }
        scheduleAutoHideIfEnabled()
    }

    private fun closeSniff() {
        if (_state.value.sniffStep == SniffStep.CLOSED) return
        cancelAutoHide()
        _state.update { it.withoutSniff() }
    }

    // ─── Auto hide ────────────────────────────────────────────────────────────

    private fun scheduleAutoHideIfEnabled() {
        cancelAutoHide()
        if (!_state.value.autoHideEnabled) return

        revealAutoHideJob = viewModelScope.launch {
            delay(_state.value.autoHideSeconds.toLong() * 1000L)
            if (_state.value.sniffStep == SniffStep.REVEAL) closeSniff() else hideAndPassPhone()
        }
    }

    private fun cancelAutoHide() {
        revealAutoHideJob?.cancel()
        revealAutoHideJob = null
    }

    // ─── Persistence ──────────────────────────────────────────────────────────

    /** Null when there is no game worth keeping (still in setup or already over). */
    private fun snapshotOrNull(): UndercoverSnapshot? {
        val current = _state.value
        val game = current.game
        if (game.phase == UndercoverPhase.SETUP || engine.isOver(game)) return null
        val wordPair = selectedWordPair ?: return null
        return UndercoverSnapshot(
            phase = game.phase,
            setupPlayers = current.setup.players,
            setupPlayerUserIds = current.setup.playerUserIds,
            setupMrWhiteCount = current.setup.mrWhiteCount,
            setupUndercoverCount = current.setup.undercoverCount,
            autoHideEnabled = current.autoHideEnabled,
            autoHideSeconds = current.autoHideSeconds,
            mrWhiteTipEnabled = current.mrWhiteTipEnabled,
            wordPair = wordPair,
            players = game.players,
            currentRevealIndex = game.currentRevealIndex,
            selectedStarterPlayerId = game.selectedStarterPlayerId,
            votingSelectedPlayerId = game.votingSelectedPlayerId,
            votingResult = game.votingResult,
            mrWhiteGuessInput = current.mrWhiteGuessInput,
            mrWhiteGuessWasCorrect = game.mrWhiteGuessWasCorrect,
        )
    }

    private fun restore(save: GameSave<UndercoverSnapshot>) {
        val data = save.data
        if (data.players.isEmpty()) return
        selectedWordPair = data.wordPair
        _state.update { current ->
            UndercoverState(
                setup = UndercoverSetup(
                    players = data.setupPlayers,
                    playerUserIds = data.setupPlayerUserIds,
                    mrWhiteCount = data.setupMrWhiteCount,
                    undercoverCount = data.setupUndercoverCount,
                ),
                autoHideEnabled = data.autoHideEnabled,
                autoHideSeconds = data.autoHideSeconds,
                mrWhiteTipEnabled = data.mrWhiteTipEnabled,
                wordListReady = current.wordListReady,
                game = UndercoverGame(
                    // A word that was on screen must not show up again for whoever reopens the app,
                    // so the player has to confirm their identity again first
                    phase = if (data.phase == UndercoverPhase.REVEAL) UndercoverPhase.PASS_PHONE else data.phase,
                    players = data.players,
                    currentRevealIndex = data.currentRevealIndex.coerceIn(0, data.players.lastIndex),
                    selectedStarterPlayerId = data.selectedStarterPlayerId,
                    votingSelectedPlayerId = data.votingSelectedPlayerId,
                    votingResult = data.votingResult,
                    mrWhiteGuessWasCorrect = data.mrWhiteGuessWasCorrect,
                ),
                mrWhiteGuessInput = data.mrWhiteGuessInput,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        // viewModelScope is already cancelled here; the write runs on the application scope
        saveSession.persistNow()
    }
}
