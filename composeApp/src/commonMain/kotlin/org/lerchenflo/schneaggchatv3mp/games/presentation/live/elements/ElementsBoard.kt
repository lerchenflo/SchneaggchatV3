package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.sin
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsPlay
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.FrameClock
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.text

/** Of the width, on a phone held upright. */
private const val MAP_SHARE = 0.5f
private const val NAME_HEIGHT = 1.95f

/** So long after the start an arrow shows which figure is the own one. */
private const val OWN_ARROW_MILLIS = 5_000L
private const val SIGN_RADIUS_DP = 13

/** The running level. Everything in it is drawn anew with each frame, nothing is composed again for it. */
@Composable
internal fun ElementsBoard(play: ElementsPlay, players: List<ElementsPlayer>, users: Map<String, UserIdentity>, ownUserId: String, serverNow: () -> Long, modifier: Modifier = Modifier) {
    val level = play.level
    val show = remember(play, players) { ElementsShow(play, ownUserId).apply { advance(serverNow(), onHappening = {}) } }
    val frame = remember { mutableLongStateOf(0L) }
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val isClose = isTooNarrowFor(level, maxWidth)
        val mapWidth = maxWidth * MAP_SHARE
        val mapHeight = if (isClose) mapWidth * level.rowCount / level.columns else 0.dp
        val pictureHeight = maxHeight - mapHeight
        val camera = remember(level, maxWidth, maxHeight, density) {
            ElementsCamera(with(density) { Size(maxWidth.toPx(), pictureHeight.toPx()) }, level, isClose)
        }
        val painter = remember(level, camera.field) { ElementsPainter(level, camera.field) }
        RunFrames(show, camera, serverNow, onFrame = { frame.longValue = it })
        Column(modifier = Modifier.fillMaxSize()) {
            if (isClose) SmallMap(show, camera, painter, frame, modifier = Modifier.fillMaxWidth().wrapContentWidth().size(mapWidth, mapHeight))
            LevelPicture(play, show, camera, painter, users, frame, modifier = Modifier.fillMaxWidth().height(pictureHeight))
        }
    }
}

@Composable
private fun RunFrames(show: ElementsShow, camera: ElementsCamera, serverNow: () -> Long, onFrame: (Long) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val clock = remember { FrameClock(serverNow) }
    val currentOnFrame by rememberUpdatedState(onFrame)
    val ownUserId = show.followed?.takeIf { it.isOwn }?.player?.userId
    LaunchedEffect(show, camera, haptic) {
        val feel = { happening: ElementsHappening -> vibrationOf(happening, ownUserId)?.let(haptic::performHapticFeedback) ?: Unit }
        while (true) withFrameMillis { millis ->
            show.advance(clock.timeAt(millis), feel)
            show.followed?.pose?.let { camera.follow(it.x, it.y, show.stepSeconds.toDouble()) }
            currentOnFrame(millis)
        }
    }
}

/** A death is one of the whole team, everybody feels it. */
private fun vibrationOf(happening: ElementsHappening, ownUserId: String?): HapticFeedbackType? = when (happening) {
    is ElementsHappening.GemTaken -> HapticFeedbackType.Confirm.takeIf { happening.userId == ownUserId }
    is ElementsHappening.Died -> HapticFeedbackType.LongPress.takeIf { ownUserId != null }
}

/** What is drawn of a [level] and how: the temple once into a picture, the rest above it. */
private class ElementsPainter(val level: ElementsLevel, field: Float) {
    private val torches = level.torches()
    val temple: ImageBitmap = templePicture(level, torches, field)
    val machines = ElementsMachinePainter(level, torches)
    val figures = ElementsFigurePainter()
}

private fun templePicture(level: ElementsLevel, torches: List<Offset>, field: Float): ImageBitmap {
    val picture = ImageBitmap(ceil(level.columns * field).toInt().coerceAtLeast(1), ceil(level.rowCount * field).toInt().coerceAtLeast(1))
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(picture), Size(picture.width.toFloat(), picture.height.toFloat())) {
        scale(field, pivot = Offset.Zero) { drawTemple(level, torches) }
    }
    return picture
}

@Composable
private fun LevelPicture(
    play: ElementsPlay,
    show: ElementsShow,
    camera: ElementsCamera,
    painter: ElementsPainter,
    users: Map<String, UserIdentity>,
    frame: LongState,
    modifier: Modifier = Modifier,
) {
    val names = rememberNames(show, users)
    val isGemTaken = remember(play) { play::isGemTaken }
    val path = remember { Path() }
    Canvas(modifier = modifier.clipToBounds()) {
        frame.longValue
        val corner = Offset(-camera.left, -camera.top) + show.shake
        drawImage(painter.temple, topLeft = corner * camera.field)
        withTransform({
            scale(camera.field, camera.field, pivot = Offset.Zero)
            translate(corner.x, corner.y)
        }) {
            painter.machines.drawBehindFigures(this, play.world, play.activeSwitchIds, isGemTaken, show.seconds, play.stepShare)
            show.drawFigures(this, painter.figures)
            painter.machines.drawBeforeFigures(this, play.world, show.seconds, play.stepShare)
            show.drawSparks(this)
            if (play.now - play.stage.startsAt < OWN_ARROW_MILLIS) show.followed?.takeIf { it.isOwn }?.let { drawOwnArrow(it, show.seconds, path) }
        }
        for (actor in show.actors) {
            if (actor.isOwn || actor.isRival || !actor.pose.isVisible) continue
            val foot = Offset(actor.pose.x.toFloat(), actor.pose.y.toFloat()) + corner
            val isOutside = camera.isClose && (foot.x < 0 || foot.x > camera.shownColumns)
            if (isOutside) drawSign(actor, foot * camera.field, path) else names[actor.player.userId]?.let { drawName(it, foot * camera.field, camera.field, actor) }
        }
    }
}

/** Of the others in the own team, measured once. */
@Composable
private fun rememberNames(show: ElementsShow, users: Map<String, UserIdentity>): Map<String, TextLayoutResult> {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
    val shownNames = show.actors.filter { !it.isOwn && !it.isRival }.associate { it.player.userId to users[it.player.userId]?.name.text() }
    return remember(shownNames, style, measurer) { shownNames.mapValues { (_, name) -> measurer.measureName(name, style) } }
}

private fun TextMeasurer.measureName(name: String, style: TextStyle) = measure(name, style, softWrap = false, maxLines = 1)

private fun DrawScope.drawName(name: TextLayoutResult, foot: Offset, field: Float, actor: ElementsActor) {
    val margin = 5.dp.toPx()
    val width = name.size.width + margin * 2
    val left = (foot.x - width / 2).coerceIn(0f, (size.width - width).coerceAtLeast(0f))
    val top = (foot.y - NAME_HEIGHT * field - name.size.height).coerceAtLeast(0f)
    drawRoundRect(ElementsColors.shadow, Offset(left, top), Size(width, name.size.height.toFloat()), CornerRadius(margin), alpha = 0.6f)
    drawText(name, color = actor.player.element.colors.light, topLeft = Offset(left + margin, top))
}

private fun DrawScope.drawOwnArrow(actor: ElementsActor, seconds: Float, path: Path) {
    val tip = Offset(actor.pose.x.toFloat(), actor.pose.y.toFloat() - 2.1f + sin(seconds * 6f) * 0.12f)
    path.rewind()
    path.moveTo(tip.x, tip.y)
    path.lineTo(tip.x - 0.42f, tip.y - 0.6f)
    path.lineTo(tip.x + 0.42f, tip.y - 0.6f)
    path.close()
    drawPath(path, actor.player.element.colors.light)
    drawPath(path, ElementsColors.shadow, style = ArrowEdge)
}

private val ArrowEdge = Stroke(width = 0.08f)

/** At the edge, where somebody is whom the picture doesn't show. */
private fun DrawScope.drawSign(actor: ElementsActor, foot: Offset, path: Path) {
    val radius = SIGN_RADIUS_DP.dp.toPx()
    val side = if (foot.x < 0) -1f else 1f
    val edge = if (side < 0) 0f else size.width
    val center = Offset(edge - side * radius * 2f, (foot.y - radius).coerceIn(radius, size.height - radius))
    val colors = actor.player.element.colors
    path.rewind()
    path.moveTo(edge - side * radius * 0.3f, center.y)
    path.lineTo(center.x, center.y - radius)
    path.lineTo(center.x, center.y + radius)
    path.close()
    drawPath(path, colors.main)
    drawCircle(colors.main, radius, center)
    drawCircle(colors.light, radius * 0.5f, center)
}

/** All of the level with a frame around what the big picture shows. */
@Composable
private fun SmallMap(show: ElementsShow, camera: ElementsCamera, painter: ElementsPainter, frame: LongState, modifier: Modifier = Modifier) {
    val frameLine = remember { Stroke(width = 0.35f) }
    Canvas(modifier = modifier.border(1.dp, ElementsColors.stoneEdge).clipToBounds()) {
        frame.longValue
        drawImage(painter.temple, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
        val field = size.width / painter.level.columns
        scale(field, pivot = Offset.Zero) {
            for (actor in show.actors) {
                if (!actor.pose.isVisible || actor.isRival) continue
                val middle = Offset(actor.pose.x.toFloat(), actor.pose.y.toFloat() - 0.8f)
                drawCircle(ElementsColors.shadow, 1.25f, middle)
                drawCircle(actor.player.element.colors.main, 0.95f, middle)
            }
            drawRect(ElementsColors.glass, Offset(camera.left, camera.top), Size(camera.shownColumns, camera.shownRows), alpha = 0.7f, style = frameLine)
        }
    }
}
