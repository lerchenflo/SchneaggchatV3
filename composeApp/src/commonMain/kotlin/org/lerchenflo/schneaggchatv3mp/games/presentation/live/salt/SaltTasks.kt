package org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.NormalButton
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.live_salt_task_1
import schneaggchatv3mp.composeapp.generated.resources.live_salt_task_2
import schneaggchatv3mp.composeapp.generated.resources.live_salt_task_3
import schneaggchatv3mp.composeapp.generated.resources.live_salt_task_4
import schneaggchatv3mp.composeapp.generated.resources.live_salt_task_5
import schneaggchatv3mp.composeapp.generated.resources.live_salt_task_6
import schneaggchatv3mp.composeapp.generated.resources.live_salt_task_7
import schneaggchatv3mp.composeapp.generated.resources.live_salt_task_8
import schneaggchatv3mp.composeapp.generated.resources.live_salt_task_done

/** The server doesn't believe anybody who is faster. */
private const val MIN_TASK_MILLIS = 4_300L
private const val TICK_MILLIS = 50L

private val taskTexts: List<StringResource> = listOf(
    Res.string.live_salt_task_1,
    Res.string.live_salt_task_2,
    Res.string.live_salt_task_3,
    Res.string.live_salt_task_4,
    Res.string.live_salt_task_5,
    Res.string.live_salt_task_6,
    Res.string.live_salt_task_7,
    Res.string.live_salt_task_8,
)

internal fun taskText(station: Int): StringResource = taskTexts[station - 1]

/** One strange thing to do, over the map. [onDone] comes once, when it worked. [isSideways]: text and button beside it, there is no room below. */
@Composable
internal fun SaltTaskPanel(station: Int, onDone: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier, isSideways: Boolean = false) {
    var isDone by remember(station) { mutableStateOf(false) }
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(station) {
        delay(MIN_TASK_MILLIS)
        while (!isDone) delay(TICK_MILLIS)
        currentOnDone()
    }
    val title = @Composable {
        Text(
            text = stringResource(if (isDone) Res.string.live_salt_task_done else taskText(station)),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
    val game = @Composable { gameModifier: Modifier ->
        Box(contentAlignment = Alignment.Center, modifier = gameModifier) {
            if (isDone) Sign("✅", isBig = true) else TaskGame(station = station, onDone = { isDone = true })
        }
    }
    val cancel = @Composable { NormalButton(text = stringResource(Res.string.cancel), onClick = onClose, primary = false, modifier = Modifier.fillMaxWidth()) }
    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large, shadowElevation = 8.dp, modifier = modifier.fillMaxWidth()) {
        if (isSideways) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                game(Modifier.weight(1f).height(GAME_HEIGHT_SIDEWAYS))
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.width(TEXT_WIDTH_SIDEWAYS)) {
                    title()
                    cancel()
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
                title()
                game(Modifier.fillMaxWidth().height(GAME_HEIGHT))
                cancel()
            }
        }
    }
}

private val GAME_HEIGHT = 260.dp
private val GAME_HEIGHT_SIDEWAYS = 208.dp
private val TEXT_WIDTH_SIDEWAYS = 200.dp

@Composable
private fun TaskGame(station: Int, onDone: () -> Unit) = when (station) {
    1 -> StrokeTheCow(onDone)
    2 -> CheeseToSleep(onDone)
    3 -> CountTheSheep(onDone)
    4 -> IronTheSnail(onDone)
    5 -> SortTheSocks(onDone)
    6 -> MakeTheGnomeSmile(onDone)
    7 -> StampTheLetters(onDone)
    else -> PullThePlug(onDone)
}

@Composable
private fun Sign(sign: String, modifier: Modifier = Modifier, isBig: Boolean = false) {
    Text(text = sign, fontSize = if (isBig) 88.sp else 40.sp, modifier = modifier)
}

@Composable
private fun Progress(share: Float) {
    LinearProgressIndicator(progress = { share }, trackColor = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth().height(8.dp))
}

/** Counts up every [TICK_MILLIS] with [change] until it reaches 1. */
@Composable
private fun rememberGauge(onFull: () -> Unit, change: (Float) -> Float): Float {
    var share by remember { mutableFloatStateOf(0f) }
    val currentChange by rememberUpdatedState(change)
    LaunchedEffect(Unit) {
        while (share < 1f) {
            delay(TICK_MILLIS)
            share = currentChange(share).coerceIn(0f, 1f)
        }
        onFull()
    }
    return share
}

private const val BEAT_MILLIS = 900L

/** Only strokes while she breathes in count, any other one annoys her. */
@Composable
private fun StrokeTheCow(onDone: () -> Unit) {
    var strokes by remember { mutableIntStateOf(0) }
    var isBreathingIn by remember { mutableStateOf(false) }
    var wasStroked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(BEAT_MILLIS)
            isBreathingIn = !isBreathingIn
            wasStroked = false
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Sign(
            sign = "🐄",
            isBig = true,
            modifier = Modifier.scale(if (isBreathingIn) 1.25f else 0.9f).clickable {
                if (wasStroked) return@clickable
                wasStroked = true
                strokes = if (isBreathingIn) strokes + 1 else (strokes - 1).coerceAtLeast(0)
                if (strokes == STROKES_NEEDED) onDone()
            },
        )
        Text(text = "💚".repeat(strokes) + "🤍".repeat(STROKES_NEEDED - strokes), fontSize = 24.sp)
    }
}

private const val STROKES_NEEDED = 5
private const val STILL_MILLIS = 5_000f
private const val TWITCH_PIXELS = 3f

/** The finger has to lie still; a twitch wakes it up again. */
@Composable
private fun CheeseToSleep(onDone: () -> Unit) {
    var isTouched by remember { mutableStateOf(false) }
    var hasTwitched by remember { mutableStateOf(false) }
    val sleep = rememberGauge(onFull = onDone) { share ->
        when {
            hasTwitched -> 0f.also { hasTwitched = false }
            isTouched -> share + TICK_MILLIS / STILL_MILLIS
            else -> share - TICK_MILLIS / STILL_MILLIS
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(180.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape).pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    isTouched = true
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.any { it.positionChange().getDistance() > TWITCH_PIXELS }) hasTwitched = true
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    isTouched = false
                }
            },
        ) { Sign(if (sleep > 0.5f) "🧀💤" else if (isTouched) "🧀🥱" else "🧀👀") }
        Progress(sleep)
    }
}

private const val JUMP_MILLIS = 450L

/** Some turn back in the air; only those on the other side count. */
@Composable
private fun CountTheSheep(onDone: () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    val isJumping = remember(attempt) { List(9) { Random.nextInt(3) > 0 } }
    var shown by remember(attempt) { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        while (shown < isJumping.size * 2) {
            delay(JUMP_MILLIS)
            shown++
        }
    }
    val count = isJumping.count { it }
    val answers = remember(attempt) { listOf(count - 1, count, count + 1).shuffled() }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val half = maxWidth / 2
            Sign("🚧", modifier = Modifier.align(Alignment.BottomCenter))
            val sheep = shown / 2
            if (sheep < isJumping.size) {
                val isInTheAir = shown % 2 == 1
                val x = if (!isInTheAir) half * 0.3f else if (isJumping[sheep]) half * 1.5f else half * 0.6f
                Sign("🐑", modifier = Modifier.offset(x = x, y = if (isInTheAir) 0.dp else 60.dp))
            }
        }
        if (shown >= isJumping.size * 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                answers.forEach { answer ->
                    NormalButton(text = answer.toString(), onClick = { if (answer == count) onDone() else attempt++ }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private const val IRON_MILLIS = 2_500f
private const val FLAT_FROM = 0.65f
private const val BURNT_FROM = 0.9f

/** Hold the iron and let go while the snail is flat, but not burnt. */
@Composable
private fun IronTheSnail(onDone: () -> Unit) {
    var heat by remember { mutableFloatStateOf(0f) }
    var isIroning by remember { mutableStateOf(false) }
    LaunchedEffect(isIroning) {
        while (isIroning) {
            delay(TICK_MILLIS)
            heat = (heat + TICK_MILLIS / IRON_MILLIS).coerceAtMost(1f)
        }
        if (heat in FLAT_FROM..BURNT_FROM) onDone() else heat = 0f
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape).holdable { isIroning = it }) {
            Sign(if (heat > BURNT_FROM) "🔥" else if (heat > FLAT_FROM) "🥞" else "🐌", isBig = true)
        }
        Progress(heat)
    }
}

/** Every pair smells the same. */
@Composable
private fun SortTheSocks(onDone: () -> Unit) {
    val smells = remember { (listOf("🌸", "🧄", "🐟") + listOf("🌸", "🧄", "🐟")).shuffled() }
    var sorted by remember { mutableStateOf(setOf<Int>()) }
    var open by remember { mutableStateOf(listOf<Int>()) }
    LaunchedEffect(open) {
        if (open.size < 2) return@LaunchedEffect
        delay(600)
        if (smells[open[0]] == smells[open[1]]) sorted = sorted + open
        open = emptyList()
        if (sorted.size == smells.size) onDone()
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        smells.indices.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { index ->
                    val isOpen = index in open || index in sorted
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(80.dp).background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium).clickable(enabled = !isOpen && open.size < 2) { open = open + index },
                    ) { Sign(if (isOpen) smells[index] else "🧦") }
                }
            }
        }
    }
}

private val gnomeFaces = listOf("😛", "😱", "😴", "🤪")

/** He shows some faces, the same ones in the same order make him smile. */
@Composable
private fun MakeTheGnomeSmile(onDone: () -> Unit) {
    var attempt by remember { mutableIntStateOf(0) }
    val faces = remember(attempt) { List(4) { gnomeFaces.random() } }
    var shown by remember(attempt) { mutableIntStateOf(0) }
    var copied by remember(attempt) { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        while (shown < faces.size * 2) {
            delay(JUMP_MILLIS)
            shown++
        }
    }
    val isOver = shown >= faces.size * 2
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // A short break between two faces, else twice the same looks like one
        Sign(if (!isOver && shown % 2 == 1) faces[shown / 2] else "🧙", isBig = true)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            gnomeFaces.forEach { face ->
                Sign(
                    sign = face,
                    modifier = Modifier.clickable(enabled = isOver) {
                        if (face == faces[copied]) copied++ else attempt++
                        if (copied == faces.size) onDone()
                    },
                )
            }
        }
        Progress(copied / faces.size.toFloat())
    }
}

private const val STAMPS_NEEDED = 6
private const val DESK_MILLIS = 900L

/** The desk doesn't stand still. */
@Composable
private fun StampTheLetters(onDone: () -> Unit) {
    var stamped by remember { mutableIntStateOf(0) }
    var place by remember { mutableStateOf(0.5f to 0.5f) }
    LaunchedEffect(stamped) {
        while (true) {
            place = Random.nextFloat() to Random.nextFloat()
            delay(DESK_MILLIS)
        }
    }
    Column {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Sign(
                sign = "✉️",
                modifier = Modifier.offset(x = (maxWidth - 64.dp) * place.first, y = (maxHeight - 64.dp) * place.second).clickable {
                    stamped++
                    if (stamped == STAMPS_NEEDED) onDone()
                },
            )
        }
        Progress(stamped / STAMPS_NEEDED.toFloat())
    }
}

private const val PULL_MILLIS = 4_000f

/** Pull only while he sleeps; when he looks, everything was in vain. */
@Composable
private fun PullThePlug(onDone: () -> Unit) {
    var isPulling by remember { mutableStateOf(false) }
    var isAwake by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(1_200, 2_600))
            isAwake = true
            delay(Random.nextLong(700, 1_300))
            isAwake = false
        }
    }
    val pulled = rememberGauge(onFull = onDone) { share ->
        if (!isPulling) share else if (isAwake) 0f else share + TICK_MILLIS / PULL_MILLIS
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape).holdable { isPulling = it }) {
            Sign(if (isAwake) "👴👀" else "👴💤")
        }
        Progress(pulled)
    }
}

/** Tells when a finger comes down and when it is gone again. */
private fun Modifier.holdable(onHold: (Boolean) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown().consume()
        onHold(true)
        do {
            val event = awaitPointerEvent()
            event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
        onHold(false)
    }
}

@Preview
@Composable
private fun SaltTaskPanelPreview() {
    SchneaggchatTheme { SaltTaskPanel(station = 5, onDone = {}, onClose = {}) }
}
