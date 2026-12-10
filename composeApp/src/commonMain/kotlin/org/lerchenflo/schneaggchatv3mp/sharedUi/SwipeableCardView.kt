package org.lerchenflo.schneaggchatv3mp.sharedUi

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.ProminentButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.picker_back
import schneaggchatv3mp.composeapp.generated.resources.swipecardview_continue
import schneaggchatv3mp.composeapp.generated.resources.swipecardview_finish

/**
 * Step-by-step flow for account creation, group creation etc. Every step fills the whole screen:
 * progress dots on top, an optional question header, the step's content, and at the bottom a small
 * back button next to a big Continue button.
 *
 * @param canContinue whether Continue is enabled on a page that is not the last one
 * @param finishEnabled whether the button on the last page is enabled
 * @param backEnabled whether Back on the first page (which calls [onBack]) is enabled
 * @param isLoading shows a spinner in the last page's button and ignores its taps
 * @param swipeEnabled lets the user swipe between steps; off by default, steps change by button only
 */
@Composable
fun SwipeableCardView(
    onFinished: () -> Unit,
    onBack: () -> Unit,
    finishEnabled: Boolean,
    backEnabled: Boolean,
    canContinue: (page: Int) -> Boolean = { true },
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    swipeEnabled: Boolean = false,
    contentAlignment: Alignment.Vertical = Alignment.Top,
    content: @Composable CardContainerScope.() -> Unit
) {

    val scope = remember { CardContainerScopeImpl() }

    // Collect cards
    scope.collect(content)

    val pagerState = rememberPagerState(pageCount = { scope.cards.size })
    val coroutineScope = rememberCoroutineScope()

    val isLastPage = pagerState.currentPage == scope.cards.size - 1
    val currentCard = scope.cards.getOrNull(pagerState.currentPage)

    // System back goes one step back instead of leaving the flow; on the first step it falls
    // through to the normal back navigation
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = pagerState.currentPage > 0,
        onBackCompleted = {
            coroutineScope.launch {
                pagerState.animateScrollToPage(pagerState.currentPage - 1)
            }
        }
    )

    Column(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        if (scope.cards.size > 1) {
            StepProgressDots(
                pageCount = scope.cards.size,
                currentPage = pagerState.currentPage,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 8.dp)
            )
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .nestedScroll(rememberForwardSwipeBlocker(canContinue, pagerState.currentPage)),
            userScrollEnabled = swipeEnabled
        ) { page ->
            val item = scope.cards[page]
            val alignment = item.verticalAlignment ?: contentAlignment

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = if (alignment == Alignment.Top) Alignment.TopCenter else Alignment.Center
            ) {
                // Scrolls when the step is taller than the page (keyboard open, landscape):
                // a fixed Column would squash its last children instead
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (item.scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                        .then(item.modifier)
                ) {
                    if (item.title != null) {
                        StepHeader(
                            title = item.title,
                            description = item.description,
                            icon = item.icon,
                            modifier = Modifier.padding(bottom = 28.dp)
                        )
                    }
                    item.content()
                }
            }
        }

        StepBottomBar(
            backEnabled = pagerState.currentPage > 0 || backEnabled,
            onBackClick = {
                if (pagerState.currentPage > 0) {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                    }
                } else {
                    onBack()
                }
            },
            showContinue = currentCard?.showContinueButton ?: true,
            continueText = currentCard?.continueText
                ?: if (isLastPage) stringResource(Res.string.swipecardview_finish) else stringResource(Res.string.swipecardview_continue),
            continueEnabled = if (isLastPage) finishEnabled else canContinue(pagerState.currentPage),
            continueLoading = isLastPage && isLoading,
            onContinueClick = {
                if (isLastPage) {
                    onFinished()
                } else {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                }
            }
        )
    }
}

/**
 * Blocks a forward swipe while the current step can't continue yet (only matters with swiping on).
 * Swiping back always works.
 */
@Composable
private fun rememberForwardSwipeBlocker(
    canContinue: (page: Int) -> Boolean,
    currentPage: Int
): NestedScrollConnection {
    val canContinueState = rememberUpdatedState(canContinue)
    val currentPageState = rememberUpdatedState(currentPage)

    return remember {
        var dragWasBlocked = false
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                return if (available.x < 0
                    && source == NestedScrollSource.UserInput
                    && !canContinueState.value(currentPageState.value)
                ) {
                    dragWasBlocked = true
                    available
                } else {
                    if (source == NestedScrollSource.UserInput) dragWasBlocked = false
                    Offset.Zero
                }
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                return if (available.x < 0 && dragWasBlocked) {
                    dragWasBlocked = false
                    available
                } else {
                    dragWasBlocked = false
                    Velocity.Zero
                }
            }
        }
    }
}

/** One dot per step; the current one is a wider pill, done and current ones are coloured. */
@Composable
private fun StepProgressDots(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        repeat(pageCount) { index ->
            val width by animateDpAsState(if (index == currentPage) 24.dp else 8.dp)
            Box(
                modifier = Modifier
                    // Width read in the layout phase, so the animation doesn't recompose every frame
                    .layout { measurable, _ ->
                        val widthPx = width.roundToPx()
                        val heightPx = 8.dp.roundToPx()
                        val placeable = measurable.measure(Constraints.fixed(widthPx, heightPx))
                        layout(widthPx, heightPx) { placeable.place(0, 0) }
                    }
                    .clip(CircleShape)
                    .background(
                        if (index <= currentPage) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

/** The big question of a step, an optional icon above it and a short explanation below. */
@Composable
private fun StepHeader(
    title: String,
    description: String?,
    icon: ImageVector?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (description != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Small round back button next to the big Continue button. */
@Composable
private fun StepBottomBar(
    backEnabled: Boolean,
    onBackClick: () -> Unit,
    showContinue: Boolean,
    continueText: String,
    continueEnabled: Boolean,
    continueLoading: Boolean,
    onContinueClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedIconButton(
            onClick = onBackClick,
            enabled = backEnabled,
            modifier = Modifier.size(52.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.picker_back)
            )
        }

        if (showContinue) {
            ProminentButton(
                text = continueText,
                onClick = onContinueClick,
                enabled = continueEnabled,
                isLoading = continueLoading,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

interface CardContainerScope {
    /**
     * One step of the flow.
     *
     * @param scrollable false for content that scrolls itself (e.g. a LazyColumn), which crashes
     * inside a vertical scroll
     * @param title the step's big question ("What should we call you?"); no header when null
     * @param description short explanation under the title
     * @param icon shown in a tinted circle above the title
     * @param continueText replaces the Continue / Finish label (e.g. "Skip" or "Create group")
     * @param showContinueButton false when the step has its own action button in its content
     * @param verticalAlignment overrides the flow's contentAlignment for this step
     */
    @Composable
    fun CardItem(
        modifier: Modifier = Modifier,
        scrollable: Boolean = true,
        title: String? = null,
        description: String? = null,
        icon: ImageVector? = null,
        continueText: String? = null,
        showContinueButton: Boolean = true,
        verticalAlignment: Alignment.Vertical? = null,
        content: @Composable () -> Unit
    )
}

private data class CardItemData(
    val modifier: Modifier,
    val scrollable: Boolean,
    val title: String?,
    val description: String?,
    val icon: ImageVector?,
    val continueText: String?,
    val showContinueButton: Boolean,
    val verticalAlignment: Alignment.Vertical?,
    val content: @Composable () -> Unit
)

private class CardContainerScopeImpl : CardContainerScope {
    // Snapshot state: a step's content can recompose on its own (e.g. typing in a field) and
    // change its label; the bottom bar reads the cards in the outer scope and must follow.
    val cards = mutableStateListOf<CardItemData>()
    private var nextIndex = 0

    /**
     * Runs [content] and stores its cards by position, so a recomposition replaces them instead of
     * appending a second set. When Compose skips [content], the cards of the last run stay.
     */
    @Composable
    fun collect(content: @Composable CardContainerScope.() -> Unit) {
        nextIndex = 0
        content()
        if (nextIndex > 0) {
            while (cards.size > nextIndex) cards.removeAt(cards.lastIndex)
        }
    }

    @Composable
    override fun CardItem(
        modifier: Modifier,
        scrollable: Boolean,
        title: String?,
        description: String?,
        icon: ImageVector?,
        continueText: String?,
        showContinueButton: Boolean,
        verticalAlignment: Alignment.Vertical?,
        content: @Composable () -> Unit
    ) {
        val data = CardItemData(
            modifier, scrollable, title, description, icon, continueText, showContinueButton, verticalAlignment, content
        )
        // Writes only real changes: an equal write would invalidate the readers again and loop
        if (nextIndex >= cards.size) cards.add(data) else if (cards[nextIndex] != data) cards[nextIndex] = data
        nextIndex++
    }
}

@Preview
@Composable
private fun ExampleScreen() {
    var name by remember { mutableStateOf("") }

    SchneaggchatTheme {
        SwipeableCardView(
            onFinished = {},
            onBack = {},
            finishEnabled = true,
            backEnabled = true,
            canContinue = { name.isNotBlank() },
            modifier = Modifier.fillMaxSize(),
            content = {
                CardItem(
                    title = "What should we call you?",
                    description = "This is your username. Friends find you by it.",
                    icon = Icons.Default.Person
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Username") }
                    )
                }

                CardItem(
                    title = "Almost done",
                    continueText = "Create account"
                ) {
                    Text("Last step")
                }
            }
        )
    }
}
