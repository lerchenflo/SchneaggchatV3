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
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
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

/** What the picture leaves free is the colored rim of the shell. */
private const val PICTURE_SHARE = 0.8f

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


/** The shell sits a little behind the middle of the snail. */
private fun shellCenter(pose: IoPose, view: BoardView): Offset {
    val behind = view.snailUnit * 0.12f
    val angle = view.screenAngle(pose.angle)
    return view.point(pose.x, pose.y) - Offset(cos(angle), sin(angle)) * behind
}

/** Seen from above: foot, two feelers, and the shell with its spiral. */
internal fun DrawScope.drawSnail(pose: IoPose, snail: IoSnail, view: BoardView, colors: IoColors) {
    val unit = view.snailUnit
    val center = view.point(pose.x, pose.y)
    val alpha = if (snail.isProtected) PROTECTED_ALPHA else 1f
    val color = colors.snail(snail.slot)
    val body = lerp(color, colors.labelBackground, 0.4f).copy(alpha = alpha)
    val outline = lerp(color, colors.label, 0.6f).copy(alpha = alpha)
    rotateRad(view.screenAngle(pose.angle), pivot = center) {
        if (snail.isBoosted) drawSpeedLines(center, unit, color)
        drawRoundRect(body, center - Offset(unit * 0.75f, unit * 0.3f), Size(unit * 1.6f, unit * 0.6f), CornerRadius(unit * 0.3f))
        listOf(-0.2f, 0.2f).forEach { side ->
            val tip = center + Offset(unit * 1.15f, unit * side * 1.4f)
            drawLine(body, center + Offset(unit * 0.7f, unit * side), tip, strokeWidth = unit * 0.1f, cap = StrokeCap.Round)
            drawCircle(outline, unit * 0.09f, tip)
        }
    }
    val shell = shellCenter(pose, view)
    val spiral = Offset(unit * 0.25f, unit * 0.25f)
    drawCircle(color.copy(alpha = alpha), unit * SHELL_REACH, shell)
    drawArc(
        color = outline,
        startAngle = 0f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = shell - spiral,
        size = Size(spiral.x * 2, spiral.y * 2),
        style = Stroke(unit * 0.08f, cap = StrokeCap.Round),
    )
    drawCircle(outline, unit * SHELL_REACH, shell, style = Stroke(unit * 0.06f))
    if (snail.isProtected) drawCircle(color, unit, center, style = Stroke(unit * 0.08f))
}

/** Behind a snail that looks to the right. */
private fun DrawScope.drawSpeedLines(center: Offset, unit: Float, color: Color) {
    listOf(-0.4f, 0f, 0.4f).forEach { side ->
        val start = center + Offset(-unit * (if (side == 0f) 1.1f else 0.8f), unit * side)
        drawLine(color, start, start - Offset(unit * 0.7f, 0f), strokeWidth = unit * 0.12f, cap = StrokeCap.Round)
    }
}

internal fun DrawScope.drawName(
    measurer: TextMeasurer,
    name: String,
    style: TextStyle,
    pose: IoPose,
    view: BoardView,
    background: Color,
) {
    val text: TextLayoutResult = measurer.measure(
        text = name,
        style = style,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
        constraints = Constraints(maxWidth = LABEL_MAX_WIDTH.roundToPx()),
    )
    val padding = 4.dp.toPx()
    val topLeft = view.point(pose.x, pose.y) - Offset(text.size.width / 2f, view.snailUnit * 1.2f + text.size.height)
    drawRoundRect(
        color = background.copy(alpha = 0.75f),
        topLeft = topLeft - Offset(padding, 0f),
        size = Size(text.size.width + padding * 2, text.size.height.toFloat()),
        cornerRadius = CornerRadius(padding),
    )
    drawText(text, topLeft = topLeft)
}
