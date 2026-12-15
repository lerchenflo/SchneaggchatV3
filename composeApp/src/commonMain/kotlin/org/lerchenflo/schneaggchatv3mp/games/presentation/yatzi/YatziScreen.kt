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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.readableOn
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameResetButton
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadDialog
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadDoneText
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoreUploadState
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayerSelector.PlayerSelector
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.yatzi_add_manage_players
import schneaggchatv3mp.composeapp.generated.resources.yatzi_back_to_menu
import schneaggchatv3mp.composeapp.generated.resources.yatzi_bonus
import schneaggchatv3mp.composeapp.generated.resources.yatzi_category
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
    val onAction = viewModel::onAction

    //Setup and game share the same nav entry (and viewmodel), switching is plain UI state
    var showGame by rememberSaveable { mutableStateOf(false) }

    // A game restored from the last visit opens directly instead of on the setup screen
    LaunchedEffect(state.openRestoredGame) {
        if (state.openRestoredGame) {
            showGame = true
            onAction(YatziAction.OnRestoredGameOpened)
        }
    }

    // Leaving the screen (e.g. opening a chat from a notification) keeps the running game
    DisposableEffect(Unit) {
        onDispose { viewModel.persist() }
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
                if (state.gameStarted) GameResetButton(onReset = { onAction(YatziAction.OnEndGameToSetup) })
            }
        )

        Column(modifier = Modifier.weight(1f).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { onAction(YatziAction.OnShowPlayerSelector) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.gameStarted
                ) {
                   Text(stringResource(Res.string.yatzi_add_manage_players))
                }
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
                Button(
                    onClick = {
                        if (state.players.isNotEmpty()) {
                            onAction(YatziAction.OnStartGame)
                            onStartGame()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.players.isNotEmpty()
                ) {
                    Text(stringResource(Res.string.yatzi_start_game))
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onStartGame,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(Res.string.yatzi_continue))
                    }
                    Button(
                        onClick = {
                            onAction(YatziAction.OnRestartGame)
                            onStartGame()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(Res.string.yatzi_restart))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { onAction(YatziAction.OnResetAll) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(Res.string.yatzi_new_game))
                }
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
    Column(modifier = Modifier.fillMaxSize()) {
         ActivityTitle(
             title = stringResource(Res.string.yatzi_game_title),
             onBackClick = onBack,
             actions = {
                 if (state.gameStarted) {
                     // Keeps the players, clears the scores and the saved game, back to setup
                     GameResetButton(onReset = {
                         onAction(YatziAction.OnEndGameToSetup)
                         onBack()
                     })
                 }
             }
         )

         if (state.winner != null) {
             WinnerScreen(state.winner, state.highscoreUpload, onBack)
         } else if (state.players.isEmpty()) {
             Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                 Text(stringResource(Res.string.yatzi_no_active_game))
             }
         } else {
             Column(modifier = Modifier.weight(1f)) {
                 // Scorecard - takes most of the space but is scrollable
                 Scorecard(
                     modifier = Modifier.weight(1f),
                     players = state.players,
                     currentPlayerIndex = state.currentPlayerIndex,
                     onCategorySelect = { onAction(YatziAction.OnSelectCategory(it)) },
                     canScore = state.canScore,
                     state = state
                 )
                 
                 Spacer(modifier = Modifier.height(16.dp))
                 
                 // Game Header (Current Player, Rolls left)
                 state.currentPlayer
                 
                 // Dice Area - fixed size at bottom
                 DiceArea(
                     dice = state.dice,
                     onToggleDie = { onAction(YatziAction.OnToggleDie(it)) },
                     canRoll = state.canRoll,
                     onRoll = { onAction(YatziAction.OnRollDice) },
                     state = state,
                     rollCount = state.currentRollCount
                 )
             }
         }
    }
}

@Composable
fun WinnerScreen(winner: YatziPlayer, highscoreUploadState: HighscoreUploadState, onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.yatzi_game_over), style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(Res.string.yatzi_winner, winner.name), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(Res.string.yatzi_score, winner.totalScore.toString()), style = MaterialTheme.typography.headlineMedium)
            HighscoreUploadDoneText(state = highscoreUploadState, modifier = Modifier.padding(top = 8.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onBack) {
                Text(stringResource(Res.string.yatzi_back_to_menu))
            }
        }
    }
}



@Composable
fun Scorecard(
    modifier: Modifier = Modifier,
    players: List<YatziPlayer>,
    currentPlayerIndex: Int,
    onCategorySelect: (YatziCategory) -> Unit,
    canScore: Boolean,
    state: YatziState
) {
    val scrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()
    val colors = MaterialTheme.colorScheme
    // The sum rows have the stronger background, what is readable there is readable in every row
    val sumRowBackground = colors.surfaceVariant.compositeOver(colors.surface)
    val aboveTargetColor = Color.Green.readableOn(sumRowBackground, textColor = colors.onSurface)
    val belowTargetColor = Color.Red.readableOn(sumRowBackground, textColor = colors.onSurface)
    
    // Auto-scroll to current player when turn changes
    LaunchedEffect(currentPlayerIndex) {
        val playerColumnWidth = 80.dp
        val headerWidth = 120.dp
        val targetOffset = headerWidth + (currentPlayerIndex * playerColumnWidth)
        horizontalScrollState.animateScrollTo(targetOffset.value.toInt())
    }
    
    // Header Row
    Row(
        modifier = modifier
            .horizontalScroll(horizontalScrollState)
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Header
            Row(modifier = Modifier.weight(1.2f).background(MaterialTheme.colorScheme.surface)) {
                Box(modifier = Modifier.width(120.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                    Text(stringResource(Res.string.yatzi_category), fontWeight = FontWeight.Bold)
                }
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
                            player.name,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            
            // Categories
            YatziCategory.entries.forEach { category ->
                Row(modifier = Modifier.weight(1f).background(MaterialTheme.colorScheme.surface)) {
                    // Category Name
                    Box(modifier = Modifier.width(120.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                        Text(category.displayName, style = MaterialTheme.typography.bodyMedium)
                    }
                    
                    // Player Scores
                    players.forEachIndexed { index, player ->
                        val isCurrent = index == currentPlayerIndex
                        val score = player.scores[category]
                        val isSelectable = isCurrent && score == null && YatziCategory.selectable.contains(category)
                        
                        Box(
                            modifier = Modifier
                                .width(80.dp)
                                .fillMaxHeight()
                                .background(if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f) else Color.Transparent)
                                .clickable(enabled = isSelectable && canScore) {
                                     if (isSelectable) onCategorySelect(category)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (score != null) {
                                val textColor = if (category.isUpper) {
                                    val expectedScore = when (category) {
                                        YatziCategory.ONES -> 3
                                        YatziCategory.TWOS -> 6
                                        YatziCategory.THREES -> 9
                                        YatziCategory.FOURS -> 12
                                        YatziCategory.FIVES -> 15
                                        YatziCategory.SIXES -> 18
                                        else -> 0
                                    }
                                    when {
                                        score == expectedScore -> MaterialTheme.colorScheme.onSurface
                                        score > expectedScore -> aboveTargetColor
                                        else -> belowTargetColor
                                    }
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                                
                                Text(
                                    score.toString(), 
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                            } else if (isCurrent && state.currentRollCount > 0) {
                                val potential = state.potentialScores[category] ?: 0
                                Text(
                                    potential.toString(),
                                    color = if (isSelectable && canScore) 
                                        MaterialTheme.colorScheme.primary
                                    else 
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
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
                                    color = if (player.upperScore >= 63) aboveTargetColor else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    
                    // Bonus Row
                    Row(modifier = Modifier.weight(1f).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(modifier = Modifier.width(120.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                            Text(stringResource(Res.string.yatzi_bonus), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        }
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
                    
                    // Separator Row - more subtle boundary
                    Row(modifier = Modifier.height(2.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))) {
                        Box(modifier = Modifier.fillMaxWidth()) {}
                    }
                }
            }
            
            // Totals
            Row(modifier = Modifier.weight(1.2f).background(MaterialTheme.colorScheme.secondaryContainer)) {
                 Box(modifier = Modifier.width(120.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                    Text(stringResource(Res.string.yatzi_total), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                 }
                 players.forEach { player ->
                     Box(modifier = Modifier.width(80.dp).fillMaxHeight().padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                         Text(player.totalScore.toString(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                     }
                 }
            }
        }
    }
}

@Composable
fun DiceArea(
    dice: List<YatziDie>,
    onToggleDie: (Int) -> Unit,
    canRoll: Boolean,
    onRoll: () -> Unit,
    state: YatziState,
    rollCount: Int
) {
    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            dice.forEachIndexed { index, die ->
                DieView(die, onClick = { onToggleDie(index) }, rollCount = rollCount)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onRoll,
            enabled = canRoll,
            modifier = Modifier.fillMaxWidth(0.5f)
        ) {
            Text(if (rollCount == 0) stringResource(Res.string.yatzi_roll_dice, 3 - state.currentRollCount) else stringResource(Res.string.yatzi_roll_again, 3 - state.currentRollCount))
        }
    }
}

@Composable
fun DieView(die: YatziDie, onClick: () -> Unit, rollCount: Int) {
    val backgroundColor = if (die.isKept) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val contentColor = if (die.isKept) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    
    val rotation by animateFloatAsState(
        targetValue = if (die.isKept) 0f else rollCount * 360f,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
    )

    Box(
        modifier = Modifier
            .size(60.dp)
            .graphicsLayer(rotationZ = rotation)
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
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
