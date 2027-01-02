package org.lerchenflo.schneaggchatv3mp.games.presentation.yatzi

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.app.theme.readableOn
import org.lerchenflo.schneaggchatv3mp.games.domain.GamePlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameTrack
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziCategory
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziDie
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziGame
import org.lerchenflo.schneaggchatv3mp.games.domain.yatzi.YatziPlayer
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameMusicButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameResetButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadDialog
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadDoneText
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadState
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayGameMusic
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayerSelector.PlayerSelector
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.yatzi_add_manage_players
import schneaggchatv3mp.composeapp.generated.resources.yatzi_back_to_menu
import schneaggchatv3mp.composeapp.generated.resources.yatzi_bonus
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_chance
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_fives
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_four_of_a_kind
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_fours
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_full_house
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_large_straight
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_one_pair
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_ones
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_sixes
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_small_straight
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_three_of_a_kind
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_threes
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_two_pairs
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_twos
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category_yahtzee
import schneaggchatv3mp.composeapp.generated.resources.yatzi_continue
import schneaggchatv3mp.composeapp.generated.resources.yatzi_game_over
import schneaggchatv3mp.composeapp.generated.resources.yatzi_game_title
import schneaggchatv3mp.composeapp.generated.resources.yatzi_new_game
import schneaggchatv3mp.composeapp.generated.resources.yatzi_no_active_game
import schneaggchatv3mp.composeapp.generated.resources.yatzi_players
import schneaggchatv3mp.composeapp.generated.resources.yatzi_restart
import schneaggchatv3mp.composeapp.generated.resources.yatzi_roll_again
import schneaggchatv3mp.composeapp.generated.resources.yatzi_roll_dice
import schneaggchatv3mp.composeapp.generated.resources.yatzi_score
import schneaggchatv3mp.composeapp.generated.resources.yatzi_setup_title
import schneaggchatv3mp.composeapp.generated.resources.yatzi_start_game
import schneaggchatv3mp.composeapp.generated.resources.yatzi_total
import schneaggchatv3mp.composeapp.generated.resources.yatzi_upper_sum
import schneaggchatv3mp.composeapp.generated.resources.yatzi_winner

@Composable
fun YatziScreenRoot(
    onBackClick: () -> Unit,
    viewModel: YatziViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    PlayGameMusic(GameTrack.CARDS)

    // Leaving the screen (e.g. opening a chat from a notification) keeps the running game
    DisposableEffect(Unit) {
        onDispose { viewModel.onAction(YatziAction.OnLeaveScreen) }
    }

    YatziScreen(
        state = state,
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
fun YatziScreen(
    state: YatziState,
    onAction: (YatziAction) -> Unit,
    onBackClick: () -> Unit,
) {
    //Setup and game share the same nav entry (and viewmodel), switching is plain UI state
    var showGame by rememberSaveable { mutableStateOf(false) }

    // A game restored from the last visit opens directly instead of on the setup screen
    LaunchedEffect(state.openRestoredGame) {
        if (state.openRestoredGame) {
            showGame = true
            onAction(YatziAction.OnRestoredGameOpened)
        }
    }

    // Asked once a game is decided - results only reach the leaderboard on explicit confirmation
    HighscoreUploadDialog(
        state = state.highscoreUpload,
        onUpload = { onAction(YatziAction.OnUploadHighscores) },
        onDecline = { onAction(YatziAction.OnDeclineHighscoreUpload) },
    )

    if (showGame) {
        YatziGameScreen(
            state = state,
            onAction = onAction,
            onBack = { showGame = false },
        )
    } else {
        YatziSetupScreen(
            state = state,
            onAction = onAction,
            onBack = onBackClick,
            onStartGame = { showGame = true },
        )
    }
}

@Composable
private fun YatziSetupScreen(
    state: YatziState,
    onAction: (YatziAction) -> Unit,
    onBack: () -> Unit,
    onStartGame: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ActivityTitle(
            title = stringResource(Res.string.yatzi_setup_title),
            onBackClick = onBack,
            actions = {
                GameMusicButton()
                if (state.gameStarted) GameResetButton(onReset = { onAction(YatziAction.OnEndGameToSetup) })
            }
        )

        Column(modifier = Modifier.weight(1f).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NormalButton(
                    text = stringResource(Res.string.yatzi_add_manage_players),
                    onClick = { onAction(YatziAction.OnShowPlayerSelector) },
                    disabled = state.gameStarted,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(stringResource(Res.string.yatzi_players), style = MaterialTheme.typography.titleMedium)
            
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(state.players) { player ->
                    Text(
                        text = player.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    )
                }
            }
            
            if (!state.gameStarted) {
                NormalButton(
                    text = stringResource(Res.string.yatzi_start_game),
                    onClick = {
                        if (state.players.isNotEmpty()) {
                            onAction(YatziAction.OnStartGame)
                            onStartGame()
                        }
                    },
                    disabled = state.players.isEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NormalButton(
                        text = stringResource(Res.string.yatzi_continue),
                        onClick = onStartGame,
                        modifier = Modifier.weight(1f),
                    )
                    NormalButton(
                        text = stringResource(Res.string.yatzi_restart),
                        onClick = {
                            onAction(YatziAction.OnRestartGame)
                            onStartGame()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                NormalButton(
                    text = stringResource(Res.string.yatzi_new_game),
                    onClick = { onAction(YatziAction.OnResetAll) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        }

    if (state.showPlayerSelector) {
        PlayerSelector(
            onDismiss = { onAction(YatziAction.OnHidePlayerSelector) },
            onFinish = { selectedPlayers -> onAction(YatziAction.OnPlayersSelected(selectedPlayers)) }
        )
    }
}

@Composable
private fun YatziGameScreen(
    state: YatziState,
    onAction: (YatziAction) -> Unit,
    onBack: () -> Unit,
) {
    val game = state.game
    val winners = game?.winners.orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
         ActivityTitle(
             title = stringResource(Res.string.yatzi_game_title),
             onBackClick = onBack,
             actions = {
                 GameMusicButton()
                 if (state.gameStarted) {
                     // Keeps the players, clears the scores and the saved game, back to setup
                     GameResetButton(onReset = {
                         onAction(YatziAction.OnEndGameToSetup)
                         onBack()
                     })
                 }
             }
         )

         if (winners.isNotEmpty()) {
             WinnerScreen(winners, state.highscoreUpload, onBack)
         } else if (game == null) {
             Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                 Text(stringResource(Res.string.yatzi_no_active_game))
             }
         } else {
             Column(modifier = Modifier.weight(1f)) {
                 // Scorecard - takes most of the space but is scrollable
                 Scorecard(
                     modifier = Modifier.weight(1f),
                     game = game,
                     onCategorySelect = { onAction(YatziAction.OnSelectCategory(it)) },
                 )
                 
                 Spacer(modifier = Modifier.height(16.dp))
                 
                 // Dice Area - fixed size at bottom
                 DiceArea(
                     game = game,
                     onToggleDie = { onAction(YatziAction.OnToggleDie(it)) },
                     onRoll = { onAction(YatziAction.OnRollDice) },
                 )
             }
         }
    }
}

@Composable
fun WinnerScreen(winners: List<YatziPlayer>, highscoreUploadState: HighscoreUploadState, onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.yatzi_game_over), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(Res.string.yatzi_winner, winners.joinToString { it.player.name }), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(Res.string.yatzi_score, winners.first().totalScore.toString()), style = MaterialTheme.typography.headlineMedium)
            HighscoreUploadDoneText(state = highscoreUploadState, modifier = Modifier.padding(top = 8.dp))
            Spacer(modifier = Modifier.height(16.dp))
            NormalButton(
                text = stringResource(Res.string.yatzi_back_to_menu),
                onClick = onBack,
            )
        }
    }
}



/** Grows with the text size. */
private val SCORECARD_MIN_HEIGHT = 440.sp

/** [isEnabled] false: somebody else's turn on another device, everything is shown but nothing reacts. */
@Composable
fun Scorecard(
    modifier: Modifier = Modifier,
    game: YatziGame,
    onCategorySelect: (YatziCategory) -> Unit,
    isEnabled: Boolean = true,
) {
    val minHeight = with(LocalDensity.current) { SCORECARD_MIN_HEIGHT.toDp() }
    BoxWithConstraints(modifier = modifier) {
        ScorecardTable(
            game = game,
            onCategorySelect = onCategorySelect,
            isEnabled = isEnabled,
            // Fills the space, but on a low screen the rows stay readable and scroll
            modifier = Modifier.verticalScroll(rememberScrollState()).height(maxOf(maxHeight, minHeight)),
        )
    }
}

@Composable
private fun ScorecardTable(
    game: YatziGame,
    onCategorySelect: (YatziCategory) -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val players = game.players
    val currentPlayerIndex = game.currentPlayerIndex
    val horizontalScrollState = rememberScrollState()
    val colors = MaterialTheme.colorScheme
    // The sum rows have the stronger background, what is readable there is readable in every row
    val sumRowBackground = colors.surfaceVariant.compositeOver(colors.surface)
    val aboveTargetColor = Color.Green.readableOn(sumRowBackground, textColor = colors.onSurface)
    val belowTargetColor = Color.Red.readableOn(sumRowBackground, textColor = colors.onSurface)
    
    // Auto-scroll to current player when turn changes
    val playerColumnWidth = with(LocalDensity.current) { 80.dp.roundToPx() }
    LaunchedEffect(currentPlayerIndex) {
        horizontalScrollState.animateScrollTo(currentPlayerIndex * playerColumnWidth)
    }
    
    // The categories stay where they are, only the players scroll
    val playersModifier = Modifier.horizontalScroll(horizontalScrollState)
    Row(modifier = modifier) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Header
            Row(modifier = Modifier.weight(1.2f).background(MaterialTheme.colorScheme.surface)) {
                Box(modifier = Modifier.width(120.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                    Text(stringResource(Res.string.yatzi_category), fontWeight = FontWeight.Bold)
                }
                Row(modifier = playersModifier) {
                    players.forEachIndexed { index, player ->
                        val isCurrent = index == currentPlayerIndex
                        Box(
                            modifier = Modifier
                                .width(80.dp)
                                .fillMaxHeight()
                                .background(if (isCurrent) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                player.player.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            
            // Categories
            YatziCategory.entries.forEach { category ->
                Row(modifier = Modifier.weight(1f).background(MaterialTheme.colorScheme.surface)) {
                    // Category Name
                    Box(modifier = Modifier.width(120.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                        Text(stringResource(category.title), style = MaterialTheme.typography.bodyMedium)
                    }
                    
                    // Player Scores
                    Row(modifier = playersModifier) {
                        players.forEachIndexed { index, player ->
                            val isCurrent = index == currentPlayerIndex
                            val score = player.scores[category]
                            val isSelectable = isCurrent && score == null
                        
                            Box(
                                modifier = Modifier
                                    .width(80.dp)
                                    .fillMaxHeight()
                                    .background(if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f) else Color.Transparent)
                                    .clickable(enabled = isEnabled && isSelectable && game.canScore) {
                                         if (isSelectable) onCategorySelect(category)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (score != null) {
                                    val paceScore = category.bonusPaceScore
                                    val textColor = when {
                                        paceScore == null || score == paceScore -> MaterialTheme.colorScheme.onSurface
                                        score > paceScore -> aboveTargetColor
                                        else -> belowTargetColor
                                    }

                                    Text(
                                        score.toString(), 
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                } else if (isCurrent && game.currentRollCount > 0) {
                                    Text(
                                        game.potentialScore(category).toString(),
                                        color = if (isEnabled && isSelectable && game.canScore) 
                                            MaterialTheme.colorScheme.primary
                                        else 
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
                
                // Add boundary and sum after upper section (after SIXES)
                if (category == YatziCategory.SIXES) {
                    // Upper Section Sum Row
                    Row(modifier = Modifier.weight(1f).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(modifier = Modifier.width(120.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                            Text(stringResource(Res.string.yatzi_upper_sum), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(modifier = playersModifier) {
                            players.forEachIndexed { index, player ->
                                val isCurrent = index == currentPlayerIndex
                                Box(
                                    modifier = Modifier
                                        .width(80.dp)
                                        .fillMaxHeight()
                                        .background(if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f) else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        player.upperScore.toString(), 
                                        fontWeight = FontWeight.Bold,
                                        color = if (player.bonus > 0) aboveTargetColor else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    
                    // Bonus Row
                    Row(modifier = Modifier.weight(1f).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(modifier = Modifier.width(120.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                            Text(stringResource(Res.string.yatzi_bonus), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(modifier = playersModifier) {
                            players.forEachIndexed { index, player ->
                                val isCurrent = index == currentPlayerIndex
                                Box(
                                    modifier = Modifier
                                        .width(80.dp)
                                        .fillMaxHeight()
                                        .background(if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f) else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        if (player.bonus > 0) "+${player.bonus}" else "0", 
                                        fontWeight = FontWeight.Bold,
                                        color = if (player.bonus > 0) aboveTargetColor else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
            
            // Totals
            Row(modifier = Modifier.weight(1.2f).background(MaterialTheme.colorScheme.secondaryContainer)) {
                 Box(modifier = Modifier.width(120.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                    Text(stringResource(Res.string.yatzi_total), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                 }
                 Row(modifier = playersModifier) {
                     players.forEach { player ->
                         Box(modifier = Modifier.width(80.dp).fillMaxHeight().padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                             Text(player.totalScore.toString(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                         }
                     }
                 }
            }
        }
    }
}

@Composable
fun DiceArea(
    game: YatziGame,
    onToggleDie: (Int) -> Unit,
    onRoll: () -> Unit,
    isEnabled: Boolean = true,
) {
    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
        ) {
            game.dice.forEachIndexed { index, die ->
                // All five share the width of a small phone
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).padding(horizontal = 2.dp)) {
                    DieView(die, onClick = { onToggleDie(index) }, rollCount = game.currentRollCount, isEnabled = isEnabled)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        val rollLabel = if (game.currentRollCount == 0) Res.string.yatzi_roll_dice else Res.string.yatzi_roll_again
        NormalButton(
            text = stringResource(rollLabel, game.rollsLeft),
            onClick = onRoll,
            disabled = !isEnabled || !game.canRoll,
            modifier = Modifier.widthIn(min = 200.dp),
        )
    }
}

@Composable
fun DieView(die: YatziDie, onClick: () -> Unit, rollCount: Int, isEnabled: Boolean = true) {
    val backgroundColor = if (die.isKept) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val contentColor = if (die.isKept) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    
    val rotation by animateFloatAsState(
        targetValue = if (die.isKept) 0f else rollCount * 360f,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
    )

    Box(
        modifier = Modifier
            .widthIn(max = 60.dp)
            .aspectRatio(1f)
            .graphicsLayer(rotationZ = rotation)
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .clickable(enabled = isEnabled, onClick = onClick)
            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = die.value.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = contentColor
        )
    }
}

internal val YatziCategory.title: StringResource
    get() = when (this) {
        YatziCategory.ONES -> Res.string.yatzi_category_ones
        YatziCategory.TWOS -> Res.string.yatzi_category_twos
        YatziCategory.THREES -> Res.string.yatzi_category_threes
        YatziCategory.FOURS -> Res.string.yatzi_category_fours
        YatziCategory.FIVES -> Res.string.yatzi_category_fives
        YatziCategory.SIXES -> Res.string.yatzi_category_sixes
        YatziCategory.ONE_PAIR -> Res.string.yatzi_category_one_pair
        YatziCategory.TWO_PAIRS -> Res.string.yatzi_category_two_pairs
        YatziCategory.THREE_OF_A_KIND -> Res.string.yatzi_category_three_of_a_kind
        YatziCategory.FOUR_OF_A_KIND -> Res.string.yatzi_category_four_of_a_kind
        YatziCategory.SMALL_STRAIGHT -> Res.string.yatzi_category_small_straight
        YatziCategory.LARGE_STRAIGHT -> Res.string.yatzi_category_large_straight
        YatziCategory.FULL_HOUSE -> Res.string.yatzi_category_full_house
        YatziCategory.CHANCE -> Res.string.yatzi_category_chance
        YatziCategory.YAHTZEE -> Res.string.yatzi_category_yahtzee
    }

@Preview
@Composable
private fun YatziGameScreenPreview() {
    val players = listOf(GamePlayer("Flo"), GamePlayer("Manu"))
    SchneaggchatTheme {
        YatziGameScreen(
            state = YatziState(
                players = players,
                game = YatziGame(
                    players = players.map {
                        YatziPlayer(it, scores = mapOf(YatziCategory.ONES to 2, YatziCategory.SIXES to 24))
                    },
                    currentRollCount = 1,
                    dice = listOf(2, 2, 5, 5, 5).map { YatziDie(value = it, isKept = it == 5) },
                ),
            ),
            onAction = {},
            onBack = {},
        )
    }
}
