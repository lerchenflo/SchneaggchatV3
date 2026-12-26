package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsElement
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsPose
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.WALK_SPEED
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

private const val HEAD_RADIUS = 0.46f
private const val HEAD_HEIGHT = 1.02f
private const val STEPS_PER_FIELD = 2.4f
private const val SOFTNESS_SECONDS = 0.07
private const val LANDING_SQUASH = 0.28f

/** What a figure's look remembers from one picture to the next, so that it turns, stretches and lands softly. */
internal class ElementsFigureLook {
    /** From -1, looking left, to 1. */
    var facing = 1f
        private set

    /** Above 0 it is flat and wide, below 0 long and thin. */
    var squash = 0f
        private set
    var stride = 0f
        private set
    private var wantedFacing = 1f
    private var wasGrounded = true
    private var lastX = Double.NaN

    fun update(pose: ElementsPose, seconds: Double) {
        val softness = (1 - exp(-seconds / SOFTNESS_SECONDS)).toFloat()
        if (abs(pose.speedX) > 0.5) wantedFacing = if (pose.speedX > 0) 1f else -1f
        facing += (wantedFacing - facing) * softness
        if (pose.isGrounded && !wasGrounded) squash = LANDING_SQUASH
        wasGrounded = pose.isGrounded
        val wantedSquash = if (pose.isGrounded) 0f else (-abs(pose.speedY) / 90).toFloat()
        squash += (wantedSquash - squash) * softness
        if (!lastX.isNaN() && pose.isGrounded) stride += (pose.x - lastX).toFloat() * STEPS_PER_FIELD
        lastX = pose.x
    }
}

/** Draws the figures, always with the same paths. [seconds] run on for the flames and waves. */
internal class ElementsFigurePainter {
    private val path = Path()

    fun draw(scope: DrawScope, element: ElementsElement, pose: ElementsPose, look: ElementsFigureLook, seconds: Float, alpha: Float = 1f) = with(scope) {
        val x = pose.x.toFloat()
        val y = pose.y.toFloat()
        withTransform({
            translate(x, y)
            scale(1f + look.squash, 1f - look.squash, pivot = Offset.Zero)
        }) {
            val colors = element.colors
            val lean = (pose.speedX / WALK_SPEED).toFloat() * 0.12f
            drawLegs(colors, look, isGrounded = pose.isGrounded, isWalking = abs(pose.speedX) > 0.5, alpha)
            drawTorso(colors, lean, alpha)
            val bob = if (pose.isGrounded && abs(pose.speedX) > 0.5) abs(sin(look.stride * PI.toFloat() / 2)) * 0.05f else sin(seconds * 2.4f) * 0.015f
            val head = Offset(lean, -HEAD_HEIGHT - bob)
            val drift = -(pose.speedX / WALK_SPEED).toFloat() * 0.3f
            val lift = (pose.speedY / 16).toFloat() * -0.25f
            when (element) {
                ElementsElement.FIRE -> drawFlame(head, colors, seconds, drift, lift, alpha)
                ElementsElement.WATER -> drawDrop(head, colors, seconds, drift, lift, alpha)
                ElementsElement.EARTH -> drawLeaves(head, colors, seconds, drift, lift, alpha)
                ElementsElement.LIGHTNING -> drawSpikes(head, colors, seconds, drift, alpha)
            }
            drawFace(head, look.facing, isFalling = pose.speedY > 6, blink = isBlinking(seconds, element), alpha)
        }
    }

    /** Whoever is gone for long: the same figure in stone, fast asleep. */
    fun drawStone(scope: DrawScope, pose: ElementsPose) = with(scope) {
        withTransform({ translate(pose.x.toFloat(), pose.y.toFloat()) }) {
            drawRoundRect(ElementsColors.darkStone, Offset(-0.42f, -0.24f), Size(0.84f, 0.24f), CornerRadius(0.06f))
            drawRoundRect(ElementsColors.stone, Offset(-0.25f, -0.72f), Size(0.5f, 0.54f), CornerRadius(0.16f))
            drawCircle(ElementsColors.stone, HEAD_RADIUS, Offset(0f, -HEAD_HEIGHT))
            drawCircle(ElementsColors.stoneEdge, HEAD_RADIUS * 0.8f, Offset(-0.06f, -HEAD_HEIGHT - 0.06f), alpha = 0.45f)
            for (side in -1..1 step 2) {
                drawLine(ElementsColors.mortar, Offset(side * 0.17f - 0.08f, -HEAD_HEIGHT), Offset(side * 0.17f + 0.08f, -HEAD_HEIGHT), strokeWidth = 0.05f, cap = StrokeCap.Round)
            }
        }
    }

    private fun isBlinking(seconds: Float, element: ElementsElement): Boolean = (seconds + element.ordinal * 0.9f) % 3.7f < 0.12f

    private fun DrawScope.drawLegs(colors: ElementColors, look: ElementsFigureLook, isGrounded: Boolean, isWalking: Boolean, alpha: Float) {
        for (side in -1..1 step 2) {
            val swing = when {
                !isGrounded -> side * 0.14f
                isWalking -> sin(look.stride * PI.toFloat() + if (side > 0) PI.toFloat() else 0f) * 0.24f
                else -> 0f
            }
            val lift = if (isGrounded && isWalking) maxOf(0f, cos(look.stride * PI.toFloat() + if (side > 0) PI.toFloat() else 0f)) * 0.1f else 0f
            drawLine(colors.deep, Offset(side * 0.13f, -0.42f), Offset(side * 0.13f + swing, -0.09f - lift), strokeWidth = 0.17f, cap = StrokeCap.Round, alpha = alpha)
        }
    }

    private fun DrawScope.drawTorso(colors: ElementColors, lean: Float, alpha: Float) {
        drawRoundRect(colors.deep, Offset(-0.25f + lean * 0.4f, -0.72f), Size(0.5f, 0.46f), CornerRadius(0.2f), alpha = alpha)
        drawRoundRect(colors.main, Offset(-0.2f + lean * 0.4f, -0.72f), Size(0.34f, 0.38f), CornerRadius(0.17f), alpha = alpha)
    }

    // ── Heads ──

    /** A round head that runs out into a point which waves behind. */
    private fun pointedHead(head: Offset, width: Float, tipX: Float, tipY: Float) {
        val r = HEAD_RADIUS * width
        path.rewind()
        path.moveTo(head.x - r, head.y)
        path.cubicTo(head.x - r, head.y - r * 0.9f, head.x + tipX - 0.1f, head.y - r * 1.2f, head.x + tipX, head.y - tipY)
        path.cubicTo(head.x + tipX + 0.06f, head.y - r * 1.2f, head.x + r, head.y - r * 0.9f, head.x + r, head.y)
        path.cubicTo(head.x + r, head.y + r * 1.25f, head.x - r, head.y + r * 1.25f, head.x - r, head.y)
        path.close()
    }

    private fun DrawScope.drawFlame(head: Offset, colors: ElementColors, seconds: Float, drift: Float, lift: Float, alpha: Float) {
        val flicker = sin(seconds * 13f) * 0.05f + sin(seconds * 7.3f) * 0.05f
        for (side in -1..1 step 2) {
            val sway = sin(seconds * 9f + side) * 0.05f
            path.rewind()
            path.moveTo(head.x + side * 0.42f, head.y + 0.1f)
            path.quadraticTo(head.x + side * 0.6f + drift * 0.4f, head.y - 0.3f, head.x + side * 0.42f + drift * 0.8f + sway, head.y - 0.68f - lift)
            path.quadraticTo(head.x + side * 0.2f, head.y - 0.45f, head.x + side * 0.05f, head.y - 0.3f)
            path.close()
            drawPath(path, colors.deep, alpha)
        }
        pointedHead(head, width = 1f, tipX = drift + flicker, tipY = 0.98f + lift + flicker)
        drawPath(path, colors.main, alpha)
        pointedHead(head + Offset(0f, 0.08f), width = 0.72f, tipX = drift * 0.6f + flicker, tipY = 0.55f + lift * 0.5f)
        drawPath(path, colors.light, alpha * 0.85f)
    }

    private fun DrawScope.drawDrop(head: Offset, colors: ElementColors, seconds: Float, drift: Float, lift: Float, alpha: Float) {
        val sway = sin(seconds * 3.2f) * 0.05f
        // Drops splash up around the crest of a wave
        for (index in 0 until 4) {
            val life = (seconds * 0.9f + index * 0.25f) % 1f
            val side = if (index % 2 == 0) 1f else -1f
            val place = head + Offset(side * (0.18f + 0.3f * life) + drift, -0.42f - lift - 1.3f * life * (1 - life))
            drawCircle(colors.light, 0.075f * (1f - life * 0.6f), place, alpha = alpha * (1f - life))
        }
        path.rewind()
        path.moveTo(head.x - HEAD_RADIUS, head.y)
        path.cubicTo(head.x - 0.5f, head.y - 0.5f, head.x - 0.2f + drift, head.y - 0.8f - lift, head.x + 0.24f + drift + sway, head.y - 0.66f - lift)
        path.quadraticTo(head.x + 0.02f + drift, head.y - 0.6f, head.x + 0.12f, head.y - 0.44f)
        path.quadraticTo(head.x + 0.44f, head.y - 0.36f, head.x + HEAD_RADIUS, head.y)
        path.cubicTo(head.x + HEAD_RADIUS, head.y + 0.58f, head.x - HEAD_RADIUS, head.y + 0.58f, head.x - HEAD_RADIUS, head.y)
        path.close()
        drawPath(path, colors.main, alpha)
        drawCircle(colors.light, 0.1f, head + Offset(-0.24f, -0.22f), alpha = alpha * 0.9f)
        drawCircle(colors.light, 0.05f, head + Offset(-0.1f, -0.34f), alpha = alpha * 0.9f)
        drawArc(colors.light, startAngle = 20f, sweepAngle = 80f, useCenter = false, topLeft = head - Offset(0.38f, 0.36f), size = Size(0.76f, 0.76f), alpha = alpha * 0.5f, style = Arc)
    }

    private fun DrawScope.drawLeaves(head: Offset, colors: ElementColors, seconds: Float, drift: Float, lift: Float, alpha: Float) {
        for (index in -2..2) {
            val sway = sin(seconds * 2.6f + index) * 0.04f
            val root = head + Offset(index * 0.13f, -0.3f)
            val tip = root + Offset(index * 0.2f + drift * 0.7f + sway, -0.5f + abs(index) * 0.1f - lift)
            path.rewind()
            path.moveTo(root.x - 0.09f, root.y)
            path.quadraticTo((root.x + tip.x) / 2 - 0.17f, (root.y + tip.y) / 2, tip.x, tip.y)
            path.quadraticTo((root.x + tip.x) / 2 + 0.17f, (root.y + tip.y) / 2, root.x + 0.09f, root.y)
            path.close()
            drawPath(path, if (index % 2 == 0) colors.light else colors.main, alpha)
        }
        drawCircle(colors.deep, HEAD_RADIUS, head + Offset(0f, 0.03f), alpha = alpha)
        drawCircle(colors.main, HEAD_RADIUS * 0.94f, head, alpha = alpha)
        drawCircle(colors.light, 0.09f, head + Offset(-0.24f, -0.2f), alpha = alpha * 0.7f)
    }

    private fun DrawScope.drawSpikes(head: Offset, colors: ElementColors, seconds: Float, drift: Float, alpha: Float) {
        val spikes = 9
        path.rewind()
        for (corner in 0 until spikes * 2) {
            val angle = corner * PI.toFloat() / spikes - PI.toFloat() / 2
            val isTip = corner % 2 == 0
            val upwards = maxOf(0f, -sin(angle))
            val jitter = if (isTip) sin(seconds * 21f + corner * 2f) * 0.04f else 0f
            val reach = if (isTip) HEAD_RADIUS * 1.12f + upwards * 0.36f + jitter else HEAD_RADIUS * 0.9f
            val px = head.x + cos(angle) * reach + if (isTip) drift * upwards else 0f
            val py = head.y + sin(angle) * reach
            if (corner == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path, colors.light, alpha)
        drawCircle(colors.main, HEAD_RADIUS * 0.9f, head, alpha = alpha)
        drawCircle(colors.deep, HEAD_RADIUS * 0.9f, head, alpha = alpha * 0.35f, style = Arc)
    }

    /** Large eyes that look where the figure goes. */
    private fun DrawScope.drawFace(head: Offset, facing: Float, isFalling: Boolean, blink: Boolean, alpha: Float) {
        for (side in -1..1 step 2) {
            val eye = head + Offset(side * 0.17f + facing * 0.09f, 0.04f)
            if (blink) {
                drawLine(ElementsColors.pupil, eye - Offset(0.1f, 0f), eye + Offset(0.1f, 0f), strokeWidth = 0.05f, cap = StrokeCap.Round, alpha = alpha)
                continue
            }
            val tall = if (isFalling) 0.36f else 0.31f
            drawOval(ElementsColors.eye, eye - Offset(0.115f, tall / 2), Size(0.23f, tall), alpha = alpha)
            drawOval(ElementsColors.pupil, eye + Offset(facing * 0.045f - 0.065f, -0.08f), Size(0.13f, 0.18f), alpha = alpha)
            drawCircle(ElementsColors.eye, 0.026f, eye + Offset(facing * 0.045f + 0.02f, -0.035f), alpha = alpha)
        }
    }

    private companion object {
        val Arc = Stroke(width = 0.05f, cap = StrokeCap.Round)
    }
}
