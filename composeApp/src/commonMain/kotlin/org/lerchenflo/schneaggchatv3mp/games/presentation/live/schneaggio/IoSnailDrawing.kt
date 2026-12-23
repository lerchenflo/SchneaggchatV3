package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPose
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSnail
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar

private const val PROTECTED_ALPHA = 0.55f

/** Of the shell, in snail units. */
private const val SHELL_REACH = 0.5f

/** In tiles. */
private const val SHELL_HEIGHT = 0.3f

/** What the picture leaves free is the rim of the shell. */
private const val PICTURE_SHARE = 0.86f

/** Only the size the picture is loaded in, it is drawn as big as the shell. */
private val SHELL_PICTURE_SIZE = 40.dp

private val LABEL_MAX_WIDTH = 110.dp

/** Lies upright on the shell of its snail and follows it, invisible while the snail is gone. */
@Composable
internal fun ShellPicture(user: UserIdentity?, slot: Int, scene: IoScene, boardSize: () -> Size) {
    LiveAvatar(
        user = user,
        size = SHELL_PICTURE_SIZE,
        modifier = Modifier.graphicsLayer {
            scene.frame
            val snail = scene.snails.find { it.slot == slot }
            if (snail == null) {
                alpha = 0f
                return@graphicsLayer
            }
            val pose = scene.shownPose(snail)
            val view = BoardView(scene, boardSize())
            val shell = shellCenter(pose, view)
            translationX = shell.x - size.width / 2
            translationY = shell.y - size.height / 2
            scaleX = view.snailUnit * SHELL_REACH * 2 * PICTURE_SHARE / size.width
            scaleY = scaleX
            alpha = if (snail.isProtected) PROTECTED_ALPHA else 1f
        },
    )
}


/** Middle of the top of the shell. It sits a little behind the middle of the snail and stands up from the ground. */
private fun shellCenter(pose: IoPose, view: BoardView): Offset {
    val behind = view.snailUnit * 0.12f
    val angle = view.screenAngle(pose.angle)
    return view.point(pose.x, pose.y, SHELL_HEIGHT) - Offset(cos(angle), sin(angle)) * behind
}

/** A flat foot with two feelers, and the raised shell with its spiral; a shadow holds them on the ground. */
internal fun DrawScope.drawSnail(pose: IoPose, snail: IoSnail, view: BoardView, colors: IoColors) {
    val unit = view.snailUnit
    val center = view.point(pose.x, pose.y)
    val alpha = if (snail.isProtected) PROTECTED_ALPHA else 1f
    val color = colors.snail(snail.slot)
    val body = lerp(color, Color.White, 0.5f).copy(alpha = alpha)
    val dark = colors.landWall(snail.slot).copy(alpha = alpha)
    val top = shellCenter(pose, view)
    val bottom = top + Offset(0f, SHELL_HEIGHT * view.tile)
    drawCircle(colors.shadow, unit * SHELL_REACH * 1.15f, bottom + Offset(0f, unit * 0.12f))
    rotateRad(view.screenAngle(pose.angle), pivot = center) {
        if (snail.isBoosted) drawSpeedLines(center, unit, color)
        drawRoundRect(body, center - Offset(unit * 0.75f, unit * 0.3f), Size(unit * 1.6f, unit * 0.6f), CornerRadius(unit * 0.3f))
        listOf(-0.2f, 0.2f).forEach { side ->
            val tip = center + Offset(unit * 1.15f, unit * side * 1.4f)
            drawLine(body, center + Offset(unit * 0.7f, unit * side), tip, strokeWidth = unit * 0.1f, cap = StrokeCap.Round)
            drawCircle(dark, unit * 0.09f, tip)
        }
    }
    // The side of the shell from the ground up to its top
    drawLine(dark, bottom, top, strokeWidth = unit * SHELL_REACH * 2, cap = StrokeCap.Round)
    drawCircle(body, unit * SHELL_REACH, top)
    drawSpiral(top, unit, dark)
    if (snail.isProtected) drawCircle(color, unit, center, style = Stroke(unit * 0.08f))
}

/** Only seen on computer players, the others have their picture there. */
private fun DrawScope.drawSpiral(middle: Offset, unit: Float, color: Color) {
    val reach = Offset(unit * 0.25f, unit * 0.25f)
    drawArc(
        color = color,
        startAngle = 0f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = middle - reach,
        size = Size(reach.x * 2, reach.y * 2),
        style = Stroke(unit * 0.08f, cap = StrokeCap.Round),
    )
}

/** Behind a snail that looks to the right. */
private fun DrawScope.drawSpeedLines(center: Offset, unit: Float, color: Color) {
    listOf(-0.4f, 0f, 0.4f).forEach { side ->
        val start = center + Offset(-unit * (if (side == 0f) 1.1f else 0.8f), unit * side)
        drawLine(color, start, start - Offset(unit * 0.7f, 0f), strokeWidth = unit * 0.12f, cap = StrokeCap.Round)
    }
}

/** Above the snail in its color. */
internal fun DrawScope.drawName(measurer: TextMeasurer, name: String, style: TextStyle, pose: IoPose, slot: Int, view: BoardView, colors: IoColors) {
    val text = measurer.measure(
        text = name,
        style = style,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
        constraints = Constraints(maxWidth = LABEL_MAX_WIDTH.roundToPx()),
    )
    val topLeft = view.point(pose.x, pose.y) - Offset(text.size.width / 2f, view.snailUnit * 1.2f + text.size.height)
    drawOutlinedText(text, topLeft, colors.name(slot), colors.ground)
}
