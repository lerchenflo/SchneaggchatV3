package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameHud
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameOverOverlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.GamePauseOverlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameStartOverlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayGameMusic
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.keepGameKeys
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.render.RodeoTrack
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.ui.RodeoAnnouncementBanner
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.ui.RodeoControls
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.ui.RodeoHeldInput
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.ui.RodeoMapTitle
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.ui.RodeoRestlessWarning
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.ui.RodeoSpeedometer
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.ui.rodeoInput
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.BackButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_friend_joined
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_friend_joined_title
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_horseshoes
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_instructions
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_next_to_beat
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_snails
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_start_easier
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_start_harder
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggrodeo_title
import schneaggchatv3mp.composeapp.generated.resources.live_games_title

/**
 * Widest the track may get for its height: in portrait it fills the width and stays this low, so
 * enough of the way ahead is in the picture. Otherwise it fills the whole screen.
 */
private const val MIN_TRACK_ASPECT = 1.8f
private val COMPACT_LANDSCAPE_MAX_HEIGHT = 480.dp
/** Keeps the counters clear of the floating back button in landscape. */
private val BACK_BUTTON_SPACE = 52.dp
private val OVERLAY_PADDING = 8.dp
private val NEXT_TO_BEAT_END_PADDING = 16.dp
/** Free height next to the track (portrait) from which on nothing floats on it any more. */
private val SPLIT_LAYOUT_MIN_SPACE = 390.dp
/** Room for the "next to beat" line from the start, so the track doesn't jump when it shows up. */
private val TOP_BAR_MIN_HEIGHT = 88.dp
/** Fits the pads and the power buttons over them, so the track stays put whatever shows. */
private val CONTROLS_HEIGHT = 292.dp
private val CONTROLS_PADDING = 16.dp
/** Keeps the messages clear of the bar floating on the track in landscape. */
private val BANNER_TOP_ON_TRACK = 60.dp

@Composable
fun SchneaggRodeoRoot(
    onBackClick: () -> Unit,
    onPlayOnlineClick: () -> Unit,
    viewModel: SchneaggRodeoViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlayGameMusic(GameTrack.RUNNER)
    // Not delegated: the canvas reads it in the draw phase, so a new frame only redraws
    val frame = viewModel.frame.collectAsStateWithLifecycle()
    val people = viewModel.people.collectAsStateWithLifecycle()
    val restoreChecked by viewModel.restoreChecked.collectAsStateWithLifecycle()

    var explanationDismissed by rememberSaveable { mutableStateOf(false) }
    val isStarted = state.isPlaying || state.isGameOver

    // After process death the dismissed flag is restored but the ViewModel is new. Wait for the
    // saved-run check first, otherwise this would start a fresh run over the restored one.
    LaunchedEffect(restoreChecked) {
        if (restoreChecked && explanationDismissed && !isStarted) {
            viewModel.onAction(SchneaggRodeoAction.StartGame)
        }
    }

    // Leaving the screen pauses and persists the run so it can be picked up again later
    DisposableEffect(Unit) {
        onDispose { viewModel.onAction(SchneaggRodeoAction.LeaveGame) }
    }

    FrameClock(
        running = state.isPlaying && !state.isPaused,
        onFrame = { viewModel.onAction(SchneaggRodeoAction.OnFrame(it)) },
    )

    SchneaggRodeoScreen(
        state = state,
        frame = { frame.value },
        people = { people.value },
        showStartOverlay = restoreChecked && !explanationDismissed && !isStarted,
        showKeyHints = viewModel.showKeyHints,
        onAction = { action ->
            when (action) {
                SchneaggRodeoAction.StartGame -> explanationDismissed = true
                SchneaggRodeoAction.StopGame -> explanationDismissed = false
                else -> Unit
            }
            viewModel.onAction(action)
        },
        onBackClick = onBackClick,
        onPlayOnlineClick = onPlayOnlineClick,
    )
}

/**
 * Ticks once per display frame while [running]. The world is stepped from here rather than from a
 * delay loop in the ViewModel so it moves in step with vsync, which keeps the scrolling smooth.
 */
@Composable
internal fun FrameClock(running: Boolean, onFrame: (Float) -> Unit) {
    val currentOnFrame by rememberUpdatedState(onFrame)
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var lastFrame = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            currentOnFrame((now - lastFrame) / 1_000_000_000f)
            lastFrame = now
        }
    }
}

/**
 * A cowboy on a horse jumps show-jumping fences while ravens chase him. The whole
 * play area is the jump button (see rodeoInput). In portrait the track sits between the numbers and
 * the buttons (see RodeoControls), in landscape it fills the screen and they float on it. [frame] is read in the draw phase only.
 */
@Composable
fun SchneaggRodeoScreen(
    state: SchneaggRodeoState,
    frame: () -> SchneaggRodeoFrame,
    showStartOverlay: Boolean,
    onAction: (SchneaggRodeoAction) -> Unit,
    onBackClick: () -> Unit,
    showKeyHints: Boolean = false,
    people: () -> RodeoPeopleUi = { RodeoPeopleUi() },
    onPlayOnlineClick: () -> Unit = {},
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Landscape phones are short: the title bar goes and a floating back button keeps the way out.
        // Wide but tall screens (desktop windows, tablets) keep the title bar.
        val isCompactLandscape = maxWidth > maxHeight && maxHeight < COMPACT_LANDSCAPE_MAX_HEIGHT

        Column(modifier = Modifier.fillMaxSize()) {
            if (!isCompactLandscape) {
                ActivityTitle(
                    title = stringResource(Res.string.games_schneaggrodeo_title),
                    onBackClick = onBackClick,
                    actions = { GameMusicButton() },
                )
            }

            RodeoPlayArea(
                state = state,
                frame = frame,
                people = people,
                showKeyHints = showKeyHints,
                isCompactLandscape = isCompactLandscape,
                onAction = onAction,
                topBar = { modifier -> RodeoTopBar(state = state, onAction = onAction, modifier = modifier) },
                modifier = Modifier.weight(1f),
            ) {
                if (showStartOverlay) {
                    GameStartOverlay(
                        title = stringResource(Res.string.games_schneaggrodeo_title),
                        explanation = stringResource(Res.string.games_schneaggrodeo_instructions),
                        onStart = { onAction(SchneaggRodeoAction.StartGame) },
                        footer = { NormalButton(text = stringResource(Res.string.live_games_title), onClick = onPlayOnlineClick, primary = false) },
                        // One start button per level; all levels share one leaderboard
                        options = {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                NormalButton(
                                    text = stringResource(Res.string.games_schneaggrodeo_start_easier),
                                    onClick = {
                                        onAction(SchneaggRodeoAction.OnLevelSelected(GameDifficulty.MEDIUM))
                                        onAction(SchneaggRodeoAction.StartGame)
                                    },
                                    primary = false,
                                )
                                NormalButton(
                                    text = stringResource(Res.string.games_schneaggrodeo_start_harder),
                                    onClick = {
                                        onAction(SchneaggRodeoAction.OnLevelSelected(GameDifficulty.HIGH))
                                        onAction(SchneaggRodeoAction.StartGame)
                                    },
                                )
                            }
                        },
                    )
                }

                if (state.isGameOver) {
                    GameOverOverlay(
                        game = GameId.SCHNEAGG_RODEO,
                        finalScore = state.score.toLong(),
                        finalTimeMillis = state.runTimeMillis,
                        onRestart = { onAction(SchneaggRodeoAction.RestartGame) },
                        onExit = {
                            onAction(SchneaggRodeoAction.StopGame)
                            onBackClick()
                        }
                    )
                } else if (state.isPaused) {
                    // A lassoed friend joined: the pause tells whose highscore the run raises now
                    val friend = state.friendJoined
                    GamePauseOverlay(
                        onResume = { onAction(SchneaggRodeoAction.TogglePause) },
                        title = friend?.let { stringResource(Res.string.games_schneaggrodeo_friend_joined_title, it) },
                        message = friend?.let { stringResource(Res.string.games_schneaggrodeo_friend_joined, it) },
                    )
                }
            }
        }

        if (isCompactLandscape) {
            BackButton(
                onBackClick = onBackClick,
                modifier = Modifier.align(Alignment.TopStart)
            )
        }
    }
}

/**
 * Track, numbers and buttons, and the input on all of it; the solo and the online game share it. In
 * portrait [topBar] stands above the track with at least [topBarHeight], in landscape it floats on it.
 */
@Composable
internal fun RodeoPlayArea(
    state: SchneaggRodeoState,
    frame: () -> SchneaggRodeoFrame,
    people: () -> RodeoPeopleUi,
    showKeyHints: Boolean,
    isCompactLandscape: Boolean,
    onAction: (SchneaggRodeoAction) -> Unit,
    topBar: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    topBarHeight: Dp = TOP_BAR_MIN_HEIGHT,
    bannerTopOnTrack: Dp = BANNER_TOP_ON_TRACK,
    /** Below the short messages at the top of the track. */
    banners: @Composable () -> Unit = {},
    overlay: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val currentOnAction by rememberUpdatedState(onAction)
    val steers by rememberUpdatedState(state.steers)
    val downKey by rememberUpdatedState(state.downKey)
    val heldInput = remember { RodeoHeldInput() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            // While riding only: the overlays' buttons need the keys for themselves
            .keepGameKeys(isActive = state.isPlaying && !state.isPaused, onLost = { heldInput.releaseKeys { currentOnAction(it) } })
            .rodeoInput(held = heldInput, steers = { steers }, downKey = { downKey }, onAction = { currentOnAction(it) }),
        contentAlignment = Alignment.Center
    ) {
        // Everything inside the track scales with its height
        val trackHeight = min(maxHeight, maxWidth / MIN_TRACK_ASPECT)
        val track = @Composable { modifier: Modifier, bannerTop: Dp ->
            RodeoTrackWithBanners(state, frame, people, onAction, bannerTop, modifier, banners)
        }
        val controls = @Composable { modifier: Modifier, onTrack: Boolean ->
            RodeoControls(
                state = state,
                showKeyHints = showKeyHints,
                onTrack = onTrack,
                onAction = onAction,
                modifier = modifier
            )
        }
        if (maxHeight - trackHeight >= SPLIT_LAYOUT_MIN_SPACE + (topBarHeight - TOP_BAR_MIN_HEIGHT)) {
            // Portrait: nothing covers the track. Numbers above it, buttons in the thumbs' reach below
            Column(modifier = Modifier.fillMaxSize()) {
                topBar(Modifier.heightIn(min = topBarHeight).padding(OVERLAY_PADDING))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    track(Modifier.fillMaxWidth().height(trackHeight), OVERLAY_PADDING)
                }
                controls(Modifier.fillMaxWidth().height(CONTROLS_HEIGHT).padding(CONTROLS_PADDING), false)
            }
        } else {
            // Landscape: the track takes the whole screen, everything else floats on it
            Box(modifier = Modifier.fillMaxWidth().height(trackHeight)) {
                track(Modifier.fillMaxSize(), bannerTopOnTrack)
                topBar(Modifier.padding(OVERLAY_PADDING).padding(start = if (isCompactLandscape) BACK_BUTTON_SPACE else 0.dp))
                controls(Modifier.fillMaxSize().padding(OVERLAY_PADDING), true)
            }
        }
        overlay()
    }
}

/** The track with the short messages at its top: another map, a vehicle to board, a restless horse. */
@Composable
private fun RodeoTrackWithBanners(
    state: SchneaggRodeoState,
    frame: () -> SchneaggRodeoFrame,
    people: () -> RodeoPeopleUi,
    onAction: (SchneaggRodeoAction) -> Unit,
    bannerTop: Dp,
    modifier: Modifier = Modifier,
    banners: @Composable () -> Unit = {},
) {
    Box(modifier = modifier) {
        RodeoTrack(
            frame = frame,
            people = people,
            onSizeChanged = { size -> onAction(SchneaggRodeoAction.OnWorldSizeChanged(size.width, size.height)) },
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = bannerTop),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.vehicleSpeedKmh?.let { RodeoSpeedometer(speedKmh = it) }
            RodeoMapTitle(map = state.mapTitle)
            RodeoAnnouncementBanner(announcement = state.announcement)
            RodeoRestlessWarning(visible = state.horseRestless)
            banners()
        }
    }
}

/** Caught snails on the left; time, score, pause and the next highscore to beat on the right. */
@Composable
private fun RodeoTopBar(state: SchneaggRodeoState, onAction: (SchneaggRodeoAction) -> Unit, modifier: Modifier = Modifier) {
    if (!state.isPlaying && !state.isGameOver) return
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        RodeoCounters(state)
        Column(horizontalAlignment = Alignment.End) {
            GameHud(
                score = state.score.toLong(),
                timeMillis = state.runTimeMillis,
                onStop = { onAction(SchneaggRodeoAction.StopGame) },
                isPaused = state.isPaused,
                onTogglePause = { onAction(SchneaggRodeoAction.TogglePause) },
            )
            state.nextToBeat?.let { ghost ->
                Text(
                    text = stringResource(Res.string.games_schneaggrodeo_next_to_beat, ghost.username, ghost.score),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // Clear of the rounded screen corner on the right
                    modifier = Modifier
                        .padding(top = 4.dp, end = NEXT_TO_BEAT_END_PADDING)
                        .widthIn(max = 260.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/** Caught snails, and the lucky horseshoes while there are any. */
@Composable
internal fun RodeoCounters(state: SchneaggRodeoState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = stringResource(Res.string.games_schneaggrodeo_snails, state.snailsCaught),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.luckyCharms > 0) {
            Text(
                text = stringResource(Res.string.games_schneaggrodeo_horseshoes, state.luckyCharms),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Mid-run: the horse clearing a fence, a crawler on the next one, a lasso out and two highscore markers ahead. */
private fun previewFrame(): SchneaggRodeoFrame {
    fun fence(x: Float, width: Float, heightCm: Int, colorOffset: Int, knocked: Boolean = false): RodeoFenceUi {
        val top = heightCm / 10f
        return RodeoFenceUi(
            x = x,
            width = width,
            heightCm = heightCm,
            top = top,
            colorOffset = colorOffset,
            knocked = knocked,
            poleHeights = generateSequence(top) { it - 4f }.takeWhile { it >= 2f }.toList(),
        )
    }
    return SchneaggRodeoFrame(
        distance = 4_210f,
        fences = listOf(
            fence(x = 26f, width = 10f, heightCm = 110, colorOffset = 12),
            fence(x = 96f, width = 18f, heightCm = 130, colorOffset = 13),
            fence(x = 168f, width = 10f, heightCm = 90, colorOffset = 14),
        ),
        snails = listOf(
            RodeoSnailUi(x = 105f, height = 13f, facingLeft = true, tiltDeg = 2f),
            RodeoSnailUi(x = 140f, height = 0f, facingLeft = true, tiltDeg = -2f),
        ),
        ravens = listOf(
            RodeoRavenUi(x = 6f, height = 10f, flap = 0.6f, tiltDeg = 4f),
        ),
        horse = RodeoHorsePose(
            height = 14f,
            gaitPhase = 3.2f,
            airborne = true,
            riderLean = 1f,
            pitchDegrees = 0f,
            pivotX = 12f,
            pivotY = 12f,
            hindLegScale = 1f,
            frontLegFold = 0f,
            hatLift = 0f,
            glow = 0f,
        ),
        lasso = RodeoLassoUi(handX = 30f, handY = 32f, tipX = 50f, tipY = 24f, caught = null),
        markers = listOf(
            RodeoMarkerUi(x = 70f, username = "flo", score = 468L, isOwn = true, staggered = false),
            RodeoMarkerUi(x = 150f, username = "schneaggkönig", score = 476L, isOwn = false, staggered = true),
        ),
    )
}

@Composable
private fun SchneaggRodeoPreviewContent() {
    SchneaggchatTheme {
        val frame = previewFrame()
        SchneaggRodeoScreen(
            state = SchneaggRodeoState(
                isPlaying = true,
                score = 463,
                runTimeMillis = 47_000L,
                snailsCaught = 7,
                superJumpCharges = 1,
                nextToBeat = RodeoGhostUi(username = "flo", score = 468L, isOwn = true),
            ),
            frame = { frame },
            showStartOverlay = false,
            onAction = {},
            onBackClick = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 720)
@Composable
private fun SchneaggRodeoScreenPreview() {
    SchneaggRodeoPreviewContent()
}

/** Phone in landscape: lower, wider track at the bottom, HUD top right. */
@Preview(showBackground = true, widthDp = 800, heightDp = 360)
@Composable
private fun SchneaggRodeoScreenLandscapePreview() {
    SchneaggRodeoPreviewContent()
}
