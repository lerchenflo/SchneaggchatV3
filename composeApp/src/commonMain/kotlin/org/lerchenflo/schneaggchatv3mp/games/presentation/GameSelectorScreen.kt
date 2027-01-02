package org.lerchenflo.schneaggchatv3mp.games.presentation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ViewQuilt
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BedroomBaby
import androidx.compose.material.icons.filled.Blind
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Grid3x3
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Hive
import androidx.compose.material.icons.filled.House
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SignalCellularAlt1Bar
import androidx.compose.material.icons.filled.SignalCellularAlt2Bar
import androidx.compose.material.icons.filled.Skateboarding
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lerchenflo.taptarget.tapTarget
import kotlin.time.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.CenteredMessage
import org.lerchenflo.schneaggchatv3mp.games.domain.BoardAxis
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficulty
import org.lerchenflo.schneaggchatv3mp.games.domain.GameId
import org.lerchenflo.schneaggchatv3mp.games.domain.leaderboard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGameId
import org.lerchenflo.schneaggchatv3mp.games.domain.live.description
import org.lerchenflo.schneaggchatv3mp.games.domain.live.title
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.PlayOnlineCard
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.icon
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.isFoundBy
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.formatCountdown
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.rememberCountdownMillis
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.SearchPillTextField
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.matchesSearch
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.difficulty
import schneaggchatv3mp.composeapp.generated.resources.games_daily_section
import schneaggchatv3mp.composeapp.generated.resources.games_search
import schneaggchatv3mp.composeapp.generated.resources.games_search_empty
import schneaggchatv3mp.composeapp.generated.resources.games_search_online
import schneaggchatv3mp.composeapp.generated.resources.games_difficulty_info_countdown
import schneaggchatv3mp.composeapp.generated.resources.games_difficulty_info_global
import schneaggchatv3mp.composeapp.generated.resources.games_difficulty_info_hint
import schneaggchatv3mp.composeapp.generated.resources.games_difficulty_info_language
import schneaggchatv3mp.composeapp.generated.resources.games_random_game
import schneaggchatv3mp.composeapp.generated.resources.games_tab_multiplayer
import schneaggchatv3mp.composeapp.generated.resources.games_tab_solo
import schneaggchatv3mp.composeapp.generated.resources.games_tab_tools
import schneaggchatv3mp.composeapp.generated.resources.games_without_highscores
import schneaggchatv3mp.composeapp.generated.resources.show_global_ranking
import schneaggchatv3mp.composeapp.generated.resources.show_highscores
import schneaggchatv3mp.composeapp.generated.resources.tools_and_games

/** A phone held sideways. */
private val LOW_SCREEN_HEIGHT = 480.dp

private fun timeRemainingUntilNextMidnight(): Long {
    val tz = TimeZone.currentSystemDefault()
    val now = Clock.System.now()
    val today = now.toLocalDateTime(tz).date
    val tomorrow = today.plus(DatePeriod(days = 1))
    val nextMidnight = tomorrow.atStartOfDayIn(tz)
    return (nextMidnight.toEpochMilliseconds() - now.toEpochMilliseconds()).coerceAtLeast(0L)
}

@Composable
private fun dailyChallengeTimeRemainingText(): String {
    val timeRemaining = rememberCountdownMillis(key = Unit) { timeRemainingUntilNextMidnight() }
    return formatCountdown(timeRemaining)
}

@Composable
fun GameSelectorRoot(
    onBackClick: () -> Unit,
    onGameSelection: (Route) -> Unit,
    viewModel: GameSelectorViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SessionCache.authStateValue // reactive read: recompose once autologin finishes instead of staying blank
    val dev = SessionCache.requireLoggedIn()?.developer ?: return

    GameSelectorScreen(
        state = state,
        dev = dev,
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
        onGameSelection = onGameSelection,
    )

    state.highscoreGame?.let { game ->
        HighscoresDialog(
            game = game,
            initialDifficulty = game.initialBoard(state.selectedDifficulty),
            onDismiss = { viewModel.onAction(GameSelectorAction.OnHideHighscores) }
        )
    }

    if (state.showGlobalRanking) {
        GlobalRankingDialog(onDismiss = { viewModel.onAction(GameSelectorAction.OnHideGlobalRanking) })
    }
}

/** [dev] also shows the games that are still in development. */
@Composable
fun GameSelectorScreen(
    state: GameSelectorState,
    dev: Boolean,
    onAction: (GameSelectorAction) -> Unit,
    onBackClick: () -> Unit,
    onGameSelection: (Route) -> Unit,
) {
    Column{
        ActivityTitle(
            title = stringResource(Res.string.tools_and_games),
            onBackClick = onBackClick,
            showBackButton = false,
            actions = { GameMusicButton() },
        )

        SelectorHeader(
            state = state,
            onSearchChange = { onAction(GameSelectorAction.OnSearchChange(it)) },
            onSelectTab = { onAction(GameSelectorAction.OnSelectTab(it)) },
            onPlayOnlineClick = { onGameSelection(Route.LiveGames()) },
        )

        if (state.isSearching) {
            SearchResults(state = state, dev = dev, onGameSelection = onGameSelection)
        } else when (state.selectedTab) {
            SelectorTab.SOLO -> GamesTabContent(
                gamesList = state.soloGames,
                dev = dev,
                selectedDifficulty = state.selectedDifficulty,
                onAction = onAction,
                onGameSelection = onGameSelection,
            )

            // No difficulty row: all three shared-device boards ignore it, and the global ranking
            // deliberately excludes them, so neither control would mean anything here
            SelectorTab.MULTIPLAYER -> GamesTabContent(
                gamesList = state.multiplayerGames,
                dev = dev,
                selectedDifficulty = state.selectedDifficulty,
                onAction = onAction,
                onGameSelection = onGameSelection,
                showDifficultyRow = false,
            )

            SelectorTab.TOOLS -> ToolsTabContent(
                toolsList = state.tools,
                dev = dev,
                onToolSelection = onGameSelection,
            )
        }
    }
}

private fun GameScreenElement.icon(): ImageVector = gameId?.icon() ?: when (route) {
    Route.CoinFlip -> Icons.Default.MonetizationOn
    Route.FingerPicker -> Icons.Default.TouchApp
    Route.FuelCalculator -> Icons.Default.LocalGasStation
    else -> Icons.Default.Apps
}

private fun GameId.icon(): ImageVector = when (this) {
    GameId.GRIDRUSH -> Icons.Default.Dataset
    GameId.C_CHALLENGE -> Icons.Default.Code
    GameId.SCHNEAGGGUESS -> Icons.Default.TravelExplore
    GameId.SCHNEAGG_RODEO -> Icons.Default.BedroomBaby // the rocking horse is the closest thing to a horse
    GameId.SNAIL_RUSH -> Icons.Default.Skateboarding
    GameId.CROSSWORD -> Icons.Default.Abc
    GameId.WORDLE -> Icons.Default.Apps
    GameId.SCHNEAGGAHUS -> Icons.Default.House
    GameId.TETRIS -> Icons.AutoMirrored.Filled.ViewQuilt
    GameId.TOWERSTACK -> Icons.Default.Castle
    GameId.GAME_2048 -> Icons.Default.GridOn
    GameId.HONEYCOMB -> Icons.Default.Hive
    GameId.MORSE -> Icons.Default.GraphicEq
    GameId.ODDONEOUT -> Icons.Default.Search
    GameId.FEATURE_QUIZ -> Icons.Default.Psychology
    GameId.DART_COUNTER -> Icons.Default.AdsClick // ma darf sich gern was besseres usdenka
    GameId.JASS_COUNTER -> Icons.Default.Style
    GameId.UNDERCOVER -> Icons.Default.Blind
    GameId.TIC_TAC_TOE -> Icons.Default.Grid3x3
    GameId.FOUR_IN_A_ROW -> Icons.Default.ViewColumn
    GameId.YATZI -> Icons.Default.Star
}

/**
 * The card's difficulty marker. Signal bars for games the app-wide chips really govern - rising with
 * the selection, so the cards follow the chips above - and a tune icon for games whose axis is chosen
 * inside the game instead. Games with no axis at all (and games without a leaderboard) get nothing.
 * The wording that used to be a text line survives as the content description.
 */
@Composable
private fun GameDifficultyIcon(gameId: GameId?, selectedDifficulty: GameDifficulty) {
    val axis = gameId?.leaderboard?.boardAxis ?: return
    val icon = when (axis) {
        BoardAxis.DIFFICULTY -> when (selectedDifficulty) {
            GameDifficulty.LOW -> Icons.Default.SignalCellularAlt1Bar
            GameDifficulty.MEDIUM -> Icons.Default.SignalCellularAlt2Bar
            GameDifficulty.HIGH -> Icons.Default.SignalCellularAlt
        }
        BoardAxis.LANGUAGE, BoardAxis.DART_COUNTDOWN -> Icons.Default.Tune
        BoardAxis.NONE -> return
    }
    val description = when (axis) {
        BoardAxis.DIFFICULTY -> stringResource(
            Res.string.games_difficulty_info_global,
            stringResource(selectedDifficulty.stringRes())
        )
        BoardAxis.LANGUAGE -> stringResource(Res.string.games_difficulty_info_language)
        BoardAxis.DART_COUNTDOWN -> stringResource(Res.string.games_difficulty_info_countdown)
        BoardAxis.NONE -> return
    }

    Icon(
        imageVector = icon,
        contentDescription = description,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp)
    )
}

@Composable
fun GameElementView(
    icon: ImageVector,
    text: String,
    subtext: String? = null,
    /** Small marker shown at the end of the row, before [rightSideIcon]. */
    badgeIcon: @Composable () -> Unit = {},
    onClick: () -> Unit,
    rightSideIcon: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(24.dp)
        )
    }
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.5f)
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp,
            pressedElevation = 2.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon container with background
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Text content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (subtext != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtext,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            badgeIcon()

            // Right side icon
            rightSideIcon()
        }
    }
}


/**
 * The board the highscores dialog should open on. The app-wide chips only mean a difficulty for
 * games keyed by one - for a language or a dart countdown they would silently pick English or 501,
 * so those games open on their own first board instead.
 */
private fun GameId.initialBoard(selectedDifficulty: GameDifficulty): GameDifficulty {
    val spec = leaderboard
    return if (spec.boardAxis == BoardAxis.DIFFICULTY) selectedDifficulty
    else spec.boards.first()
}

/**
 * Above every tab: the search, the way to the online games and the tabs, side by side when the screen has little height. During a search only the search is left,
 * so the results have the room.
 * Keywords: games, header, search, tabs, online, landscape
 */
@Composable
private fun SelectorHeader(state: GameSelectorState, onSearchChange: (String) -> Unit, onSelectTab: (SelectorTab) -> Unit, onPlayOnlineClick: () -> Unit) {
    val isLow = LocalWindowInfo.current.containerDpSize.height < LOW_SCREEN_HEIGHT
    val card = @Composable { modifier: Modifier ->
        PlayOnlineCard(overview = state.liveOverview, onClick = onPlayOnlineClick, modifier = modifier)
    }
    val tabs = @Composable { modifier: Modifier ->
        SelectorTabSwitch(selected = state.selectedTab, onSelect = onSelectTab, modifier = modifier)
    }
    val search = @Composable {
        SearchPillTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = stringResource(Res.string.games_search),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (isLow) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            if (!state.isSearching) card(Modifier.weight(1f))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                if (!state.isSearching) tabs(Modifier)
                search()
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            search()
            if (!state.isSearching) {
                card(Modifier)
                tabs(Modifier)
            }
        }
    }
}

/** Games and tools share one screen; the switch mirrors the shared-content tabs in chat. */
@Composable
private fun SelectorTabSwitch(
    selected: SelectorTab,
    onSelect: (SelectorTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = SelectorTab.entries

    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        tabs.forEachIndexed { index, tab ->
            SegmentedButton(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size)
            ) {
                Text(text = stringResource(tab.labelRes()), maxLines = 1)
            }
        }
    }
}

private fun SelectorTab.labelRes(): StringResource = when (this) {
    SelectorTab.SOLO -> Res.string.games_tab_solo
    SelectorTab.MULTIPLAYER -> Res.string.games_tab_multiplayer
    SelectorTab.TOOLS -> Res.string.games_tab_tools
}

/**
 * The games half: the app-wide difficulty, the daily challenges and every game with a leaderboard.
 */
@Composable
private fun GamesTabContent(
    gamesList: List<GameScreenElement>,
    dev: Boolean,
    selectedDifficulty: GameDifficulty,
    onAction: (GameSelectorAction) -> Unit,
    onGameSelection: (Route) -> Unit,
    showDifficultyRow: Boolean = true,
) {
    val visibleGames = gamesList.filter { !it.inDev || dev }
    val (dailyGames, regularGames) = visibleGames.partition { it.daily }
    val (leaderboardGames, otherGames) = regularGames.partition { it.gameId != null }

    // The difficulty row scrolls with the games: pinned above the list it ate most of a landscape screen
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
    ) {
        if (showDifficultyRow) {
            item {
                Column(modifier = Modifier.padding(bottom = 16.dp)) {
                    Text(
                        text = stringResource(Res.string.difficulty),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DifficultySelector(
                            selected = selectedDifficulty,
                            onSelect = { onAction(GameSelectorAction.OnSelectDifficulty(it)) },
                            modifier = Modifier.weight(1f).tapTarget("games_difficulty_selector")
                        )

                        // Starts any game of this tab, daily ones included
                        IconButton(
                            onClick = { visibleGames.randomOrNull()?.let { onGameSelection(it.route) } },
                            modifier = Modifier.tapTarget("games_random_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Quiz,
                                contentDescription = stringResource(Res.string.games_random_game),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(
                            onClick = { onAction(GameSelectorAction.OnShowGlobalRanking) },
                            modifier = Modifier.tapTarget("games_global_ranking_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Leaderboard,
                                contentDescription = stringResource(Res.string.show_global_ranking),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // The chips above only reach games whose board really is keyed by difficulty
                    Text(
                        text = stringResource(Res.string.games_difficulty_info_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (dailyGames.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(Res.string.games_daily_section, dailyChallengeTimeRemainingText()),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                )
            }

            items(dailyGames) { game ->
                GameElementView(
                    icon = game.icon(),
                    text = stringResource(game.title),
                    subtext = game.description?.let { stringResource(it) },
                    badgeIcon = { GameDifficultyIcon(game.gameId, selectedDifficulty) },
                    onClick = { onGameSelection(game.route) },
                    rightSideIcon = {
                        if (game.gameId != null && game.hasHighscoreButton) {
                            IconButton(onClick = { onAction(GameSelectorAction.OnShowHighscores(game.gameId)) }) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = stringResource(Res.string.show_highscores),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
            }
        }

        items(leaderboardGames) { game ->
            GameElementView(
                icon = game.icon(),
                text = stringResource(game.title),
                subtext = game.description?.let { stringResource(it) },
                badgeIcon = { GameDifficultyIcon(game.gameId, selectedDifficulty) },
                onClick = { onGameSelection(game.route) },
                rightSideIcon = {
                    IconButton(onClick = { game.gameId?.let { onAction(GameSelectorAction.OnShowHighscores(it)) } }) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = stringResource(Res.string.show_highscores),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        if (otherGames.isNotEmpty()) {
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Text(
                    text = stringResource(Res.string.games_without_highscores),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            items(otherGames) { game ->
                GameElementView(
                    icon = game.icon(),
                    text = stringResource(game.title),
                    subtext = game.description?.let { stringResource(it) },
                    badgeIcon = { GameDifficultyIcon(game.gameId, selectedDifficulty) },
                    onClick = { onGameSelection(game.route) }
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Everything the search finds in one list: the games and tools of all tabs, then the online games with a mark. A tap on one of those opens a lobby for it.
 * Keywords: search, results, games, tools, online, list, empty
 */
@Composable
private fun SearchResults(state: GameSelectorState, dev: Boolean, onGameSelection: (Route) -> Unit) {
    val foundElements = (state.soloGames + state.multiplayerGames + state.tools).filter { (!it.inDev || dev) && it.isFoundBy(state.searchQuery) }
    val foundOnlineGames = LiveGameId.entries.filter { it.isFoundBy(state.searchQuery) }

    if (foundElements.isEmpty() && foundOnlineGames.isEmpty()) {
        CenteredMessage(text = stringResource(Res.string.games_search_empty, state.searchQuery.trim()), icon = Icons.Default.Search)
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(foundElements, key = { it.title.key }) { element ->
            GameElementView(
                icon = element.icon(),
                text = stringResource(element.title),
                subtext = element.description?.let { stringResource(it) },
                onClick = { onGameSelection(element.route) },
            )
        }
        items(foundOnlineGames, key = { it.name }) { game ->
            GameElementView(
                icon = game.icon,
                text = stringResource(game.title),
                subtext = stringResource(game.description),
                badgeIcon = {
                    Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                        Text(text = stringResource(Res.string.games_search_online), modifier = Modifier.padding(horizontal = 4.dp))
                    }
                },
                onClick = { onGameSelection(Route.LiveGames(gameToHost = game)) },
            )
        }
    }
}

/**
 * Whether the search for [query] finds this game or tool by its title or its hidden words.
 * Keywords: search, find, game, tool, filter, query
 */
@Composable
private fun GameScreenElement.isFoundBy(query: String): Boolean = matchesSearch(query, listOf(stringResource(title), stringResource(keywords)))

/** The tools half: utilities with no run, no score and therefore no difficulty and no trophy. */
@Composable
private fun ToolsTabContent(
    toolsList: List<GameScreenElement>,
    dev: Boolean,
    onToolSelection: (Route) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
    ) {
        items(toolsList.filter { !it.inDev || dev }) { tool ->
            GameElementView(
                icon = tool.icon(),
                text = stringResource(tool.title),
                subtext = tool.description?.let { stringResource(it) },
                onClick = { onToolSelection(tool.route) }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Preview
@Composable
private fun GameSelectorSearchPreview() {
    SchneaggchatTheme {
        GameSelectorScreen(
            state = GameSelectorState(soloGames = selectorGames, searchQuery = "tetris"),
            dev = false,
            onAction = {},
            onBackClick = {},
            onGameSelection = {},
        )
    }
}

@Preview
@Composable
private fun GameSelectorScreenPreview() {
    SchneaggchatTheme {
        GameSelectorScreen(
            state = GameSelectorState(soloGames = selectorGames),
            dev = false,
            onAction = {},
            onBackClick = {},
            onGameSelection = {},
        )
    }
}
