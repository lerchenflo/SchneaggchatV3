package org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackHandState
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackPhase
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BlackjackTable
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.Vibration
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.rememberVibrator
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ConfettiBurst
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_scene_all_in
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_scene_bank_blackjack
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_scene_bank_bust
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_scene_blackjack
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_scene_bust
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_scene_other_all_in
import schneaggchatv3mp.composeapp.generated.resources.live_blackjack_scene_other_blackjack
import schneaggchatv3mp.composeapp.generated.resources.Res

private const val SCENE_MILLIS = 1_300L
private const val START_SCALE = 0.4f
private const val SHAKE_MILLIS = 450
private const val SHAKES = 4
private val SHAKE_WAY = 10.dp

private enum class SceneKind { ALL_IN, BLACKJACK, BUST, BANK_BLACKJACK, BANK_BUST }

/** Something everybody should notice. [userId] null for the bank. */
private data class BlackjackScene(val round: Int, val kind: SceneKind, val userId: String? = null, val hand: Int = 0)

/** All that is true on the table now. Of the others only what is rare: with seven players somebody is bust in every round. */
private fun BlackjackTable.scenes(ownUserId: String): List<BlackjackScene> {
    if (phase == BlackjackPhase.BETTING) return emptyList()
    val playing = seats.filter { it.hands.isNotEmpty() }
    // The chips of the last bet come back with the result
    val allIn = if (phase == BlackjackPhase.ROUND_DONE) emptyList() else playing.filter { it.chips == 0 }.map { BlackjackScene(round, SceneKind.ALL_IN, it.userId) }
    val ofHands = playing.flatMap { seat ->
        seat.hands.mapIndexedNotNull { index, hand ->
            when {
                hand.state == BlackjackHandState.BLACKJACK -> BlackjackScene(round, SceneKind.BLACKJACK, seat.userId, index)
                hand.state == BlackjackHandState.BUST && seat.userId == ownUserId -> BlackjackScene(round, SceneKind.BUST, seat.userId, index)
                else -> null
            }
        }
    }
    val ofBank = listOfNotNull(
        BlackjackScene(round, SceneKind.BANK_BLACKJACK).takeIf { bank.isBlackjack },
        BlackjackScene(round, SceneKind.BANK_BUST).takeIf { bank.isBust },
    )
    return allIn + ofHands + ofBank
}

private class WaitingScene(val scene: BlackjackScene, val waitMillis: Long)

/** One scene after the other. What is already true at the [first] look is no news. */
private class SceneQueue(first: List<BlackjackScene>) {
    private val seen = first.toMutableSet()
    private val waiting = Channel<WaitingScene>(Channel.UNLIMITED)
    private var round = 0

    var shown by mutableStateOf<BlackjackScene?>(null)
        private set

    fun add(scenes: List<BlackjackScene>, newRound: Int, landMillis: Long) {
        round = newRound
        scenes.filter { seen.add(it) }.forEach { scene ->
            waiting.trySend(WaitingScene(scene, waitMillis = if (scene.kind == SceneKind.ALL_IN) 0L else landMillis))
        }
    }

    suspend fun play() {
        for (next in waiting) {
            // Else the scene tells what the turning card is
            delay(next.waitMillis)
            if (next.scene.round != round) continue
            shown = next.scene
            delay(SCENE_MILLIS)
            shown = null
        }
    }
}

/** Over the table: a blackjack, a bust and all-in for a moment in big letters. Never takes a touch, the game goes on below it. */
@Composable
internal fun BlackjackScenes(state: BlackjackState, table: BlackjackTable, dealing: BlackjackDealing, modifier: Modifier = Modifier) {
    val queue = remember { SceneQueue(table.scenes(state.ownUserId)) }
    LaunchedEffect(table) { queue.add(table.scenes(state.ownUserId), table.round, dealing.landMillis) }
    LaunchedEffect(queue) { queue.play() }
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        queue.shown?.let { scene ->
            key(scene) { SceneBanner(scene = scene, isOwn = scene.userId == state.ownUserId, text = sceneText(scene, state)) }
        }
    }
}

@Composable
private fun sceneText(scene: BlackjackScene, state: BlackjackState): String {
    val isOwn = scene.userId == state.ownUserId
    val name = state.users[scene.userId]?.name.text()
    return when (scene.kind) {
        SceneKind.ALL_IN -> if (isOwn) stringResource(Res.string.live_blackjack_scene_all_in) else stringResource(Res.string.live_blackjack_scene_other_all_in, name)
        SceneKind.BLACKJACK -> if (isOwn) stringResource(Res.string.live_blackjack_scene_blackjack) else stringResource(Res.string.live_blackjack_scene_other_blackjack, name)
        SceneKind.BUST -> stringResource(Res.string.live_blackjack_scene_bust)
        SceneKind.BANK_BLACKJACK -> stringResource(Res.string.live_blackjack_scene_bank_blackjack)
        SceneKind.BANK_BUST -> stringResource(Res.string.live_blackjack_scene_bank_bust)
    }
}

@Composable
private fun SceneBanner(scene: BlackjackScene, isOwn: Boolean, text: String) {
    val scale = remember { Animatable(START_SCALE) }
    val shake = remember { Animatable(0f) }
    val vibrator = rememberVibrator()
    val isBad = scene.kind == SceneKind.BUST || scene.kind == SceneKind.BANK_BLACKJACK
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
    LaunchedEffect(Unit) {
        if (isOwn) vibrator.play(Vibration.PUSH)
        if (scene.kind == SceneKind.BUST) shake.animateTo(1f, tween(SHAKE_MILLIS))
    }
    if (scene.kind == SceneKind.BLACKJACK) ConfettiBurst(key = scene)
    Surface(
        color = if (isBad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        contentColor = if (isBad) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
        shape = MaterialTheme.shapes.extraLarge,
        shadowElevation = 8.dp,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                translationX = sin(shake.value * SHAKES * 2 * PI.toFloat()) * (1f - shake.value) * SHAKE_WAY.toPx()
            }
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            text = text,
            style = if (isOwn) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 320.dp).padding(horizontal = 24.dp, vertical = 12.dp),
        )
    }
}
