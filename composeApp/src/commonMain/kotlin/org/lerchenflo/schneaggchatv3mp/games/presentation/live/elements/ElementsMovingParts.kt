package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.BOX_SIZE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsBox
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsButton
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsFan
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsLever
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsMover
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsMoverLook
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsPool
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsSolid
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsSpot
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsSwitch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsWorld
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val GLOW_HEIGHT = 2.4f
private const val GLOW_ASIDE = 0.8f
private const val WAVE_STEP = 0.25f

/** A pool in one piece, from [left] to [right] in the floor at [row]. Its brushes are made once. */
private class PoolStrip(val pool: ElementsPool, val left: Int, val right: Int, val row: Int) {
    val surface = row + ElementsLevel.POOL_DEPTH.toFloat()
    val liquid = Brush.verticalGradient(listOf(pool.colors.main, pool.colors.deep), startY = surface, endY = row + 0.85f)

    /** Around the origin with a radius of 1, whoever draws stretches it. */
    val glow = Brush.radialGradient(listOf(pool.colors.main.copy(alpha = 0.5f), Color.Transparent), center = Offset.Zero, radius = 1f)
}

/** Draws everything of a level that moves or changes but the figures. All sizes are in fields of the grid. */
internal class ElementsMachinePainter(private val level: ElementsLevel, private val torches: List<Offset>) {
    private val path = Path()
    private val pools = level.poolStrips()
    private val switchColors: Map<String, Color> = level.switches.associate { switch -> switch.id to colorOf(switch) }

    /** A switch has the color of the first machine it works. */
    private fun colorOf(switch: ElementsSwitch): Color {
        val index = level.movers.find { switch.id in it.trigger.switchIds }?.color ?: level.fans.find { switch.id in it.trigger.switchIds }?.color ?: 0
        return machineColor(index)
    }

    private fun machineColor(index: Int): Color = ElementsColors.machines[index % ElementsColors.machines.size]

    fun drawBehindFigures(scope: DrawScope, world: ElementsWorld, activeSwitchIds: Set<String>, isGemTaken: (Int) -> Boolean, seconds: Float, stepShare: Double) = with(scope) {
        for (torch in torches) drawTorchFlame(torch, seconds)
        for (index in level.fans.indices) drawFan(level.fans[index], isOn = world.isFanOn(index), seconds)
        for (lever in level.levers) drawLever(lever, isOn = lever.id in activeSwitchIds)
        for (button in level.buttons) drawButton(button, isPressed = button.id in activeSwitchIds)
        for (box in world.boxes) drawBox(box, stepShare)
        for (index in level.gems.indices) if (!isGemTaken(index)) drawGem(level.gems[index], seconds + index * 0.7f)
    }

    /** The figures stand in the pools, and plates swim on them. */
    fun drawBeforeFigures(scope: DrawScope, world: ElementsWorld, seconds: Float, stepShare: Double) = with(scope) {
        for (strip in pools) drawPool(strip, seconds)
        for (index in level.movers.indices) {
            val mover = level.movers[index]
            drawMover(world.solidOf(index), mover, stepShare)
        }
    }

    // ── Pools ──

    private fun DrawScope.drawPool(strip: PoolStrip, seconds: Float) {
        val halfWidth = (strip.right - strip.left) / 2f
        val pulse = 0.8f + 0.2f * sin(seconds * 2.1f + strip.left)
        withTransform({
            translate(strip.left + halfWidth, strip.surface)
            scale(halfWidth + GLOW_ASIDE, GLOW_HEIGHT, pivot = Offset.Zero)
            clipRect(left = -1f, top = -1f, right = 1f, bottom = 0f)
        }) { drawCircle(strip.glow, radius = 1f, center = Offset.Zero, alpha = pulse, blendMode = BlendMode.Screen) }
        when (strip.pool) {
            ElementsPool.THORNS -> drawThorns(strip, seconds)
            ElementsPool.CURRENT -> drawCurrent(strip, seconds)
            else -> drawLiquid(strip, seconds)
        }
    }

    private fun DrawScope.drawLiquid(strip: PoolStrip, seconds: Float) {
        val height = if (strip.pool == ElementsPool.WATER) 0.07f else 0.05f
        val speed = if (strip.pool == ElementsPool.WATER) 3f else 1.6f
        fun waveAt(x: Float) = strip.surface - 0.05f + sin(x * 2.3f + seconds * speed) * height + sin(x * 4.1f - seconds * speed * 0.7f) * height * 0.5f
        path.rewind()
        path.moveTo(strip.left.toFloat(), strip.row + 0.86f)
        var x = strip.left.toFloat()
        while (x <= strip.right) {
            path.lineTo(x, waveAt(x))
            x += WAVE_STEP
        }
        path.lineTo(strip.right.toFloat(), strip.row + 0.86f)
        path.close()
        drawPath(path, strip.liquid, alpha = 0.92f)
        x = strip.left.toFloat()
        while (x < strip.right) {
            drawLine(strip.pool.colors.light, Offset(x, waveAt(x)), Offset(x + WAVE_STEP, waveAt(x + WAVE_STEP)), strokeWidth = 0.09f, cap = StrokeCap.Round)
            x += WAVE_STEP
        }
        for (column in strip.left until strip.right) drawBubble(strip, column, seconds)
    }

    private fun DrawScope.drawBubble(strip: PoolStrip, column: Int, seconds: Float) {
        val life = (seconds * (0.35f + 0.3f * noise(column, strip.row, salt = 50)) + noise(column, strip.row, salt = 51)) % 1f
        val size = 0.05f + 0.08f * noise(column, strip.row, salt = 52)
        val center = Offset(column + 0.2f + 0.6f * noise(column, strip.row, salt = 53), strip.row + 0.75f - life * 0.5f)
        drawCircle(strip.pool.colors.light, size * (0.5f + life), center, alpha = 0.75f * (1f - life))
    }

    private fun DrawScope.drawThorns(strip: PoolStrip, seconds: Float) {
        drawRect(strip.pool.colors.deep, Offset(strip.left.toFloat(), strip.surface + 0.1f), Size((strip.right - strip.left).toFloat(), 0.5f))
        for (index in 0 until (strip.right - strip.left) * 3) {
            val foot = Offset(strip.left + (index + 0.5f) / 3f, strip.row + 0.75f)
            val sway = sin(seconds * 1.8f + index) * 0.05f
            val height = 0.55f + 0.25f * noise(index, strip.row, salt = 60)
            path.rewind()
            path.moveTo(foot.x - 0.13f, foot.y)
            path.lineTo(foot.x + sway + (index % 3 - 1) * 0.1f, foot.y - height)
            path.lineTo(foot.x + 0.13f, foot.y)
            path.close()
            drawPath(path, if (index % 2 == 0) strip.pool.colors.main else strip.pool.colors.light)
        }
    }

    private fun DrawScope.drawCurrent(strip: PoolStrip, seconds: Float) {
        drawRect(strip.pool.colors.deep, Offset(strip.left.toFloat(), strip.surface), Size((strip.right - strip.left).toFloat(), 0.6f), alpha = 0.85f)
        repeat(2) { wire ->
            var from = Offset(strip.left.toFloat(), strip.surface + 0.25f)
            for (index in 1..(strip.right - strip.left) * 3) {
                val jump = (noise(index, (seconds * 14).toInt(), salt = 70 + wire) - 0.5f) * 0.62f
                val to = Offset(strip.left + index / 3f, strip.surface + 0.22f + jump)
                drawLine(if (wire == 0) strip.pool.colors.light else strip.pool.colors.main, from, to, strokeWidth = 0.09f, cap = StrokeCap.Round)
                from = to
            }
        }
    }

    // ── Things ──

    private fun DrawScope.drawTorchFlame(torch: Offset, seconds: Float) {
        val time = seconds + torch.x
        val flicker = sin(time * 11f) * 0.06f + sin(time * 6.1f) * 0.05f
        drawFlameDrop(torch, width = 0.24f, height = 0.75f + flicker, tip = flicker, color = ElementsColors.torch)
        drawFlameDrop(torch, width = 0.13f, height = 0.42f + flicker, tip = flicker * 0.6f, color = ElementsColors.torchCore)
    }

    private fun DrawScope.drawFlameDrop(foot: Offset, width: Float, height: Float, tip: Float, color: Color) {
        path.rewind()
        path.moveTo(foot.x, foot.y + 0.08f)
        path.cubicTo(foot.x - width * 1.6f, foot.y - height * 0.2f, foot.x - width * 0.4f, foot.y - height * 0.55f, foot.x + tip, foot.y - height)
        path.cubicTo(foot.x + width * 0.5f, foot.y - height * 0.55f, foot.x + width * 1.6f, foot.y - height * 0.2f, foot.x, foot.y + 0.08f)
        path.close()
        drawPath(path, color)
    }

    private fun DrawScope.drawGem(gem: ElementsSpot, seconds: Float) {
        val colors = gem.element?.colors
        val center = Offset(gem.x.toFloat(), gem.y.toFloat() - 0.5f + sin(seconds * 2.2f) * 0.08f)
        val turn = 0.75f + 0.25f * abs(sin(seconds * 1.3f))
        withTransform({
            translate(center.x, center.y)
            scale(turn, 1f, pivot = Offset.Zero)
        }) {
            drawCircle(colors?.main ?: ElementsColors.whiteGem, 0.62f, Offset.Zero, alpha = 0.16f)
            gemOutline(1f)
            drawPath(path, colors?.main ?: ElementsColors.whiteGem)
            gemFacet()
            drawPath(path, colors?.light ?: ElementsColors.glass, alpha = 0.75f)
            gemOutline(1f)
            drawPath(path, colors?.deep ?: ElementsColors.lightIron, style = ThinLine)
        }
    }

    private fun gemOutline(size: Float) {
        path.rewind()
        path.moveTo(-0.2f * size, -0.34f * size)
        path.lineTo(0.2f * size, -0.34f * size)
        path.lineTo(0.38f * size, -0.1f * size)
        path.lineTo(0f, 0.4f * size)
        path.lineTo(-0.38f * size, -0.1f * size)
        path.close()
    }

    private fun gemFacet() {
        path.rewind()
        path.moveTo(-0.2f, -0.34f)
        path.lineTo(0.08f, -0.34f)
        path.lineTo(-0.06f, -0.1f)
        path.lineTo(-0.38f, -0.1f)
        path.close()
    }

    private fun DrawScope.drawButton(button: ElementsButton, isPressed: Boolean) {
        val color = switchColors.getValue(button.id)
        val height = if (isPressed) 0.1f else 0.26f
        val left = button.x.toFloat() + 0.08f
        val width = button.width.toFloat() - 0.16f
        val floor = button.y.toFloat()
        drawRoundRect(lerp(color, ElementsColors.shadow, 0.35f), Offset(left, floor - height), Size(width, height), CornerRadius(0.1f))
        drawRoundRect(if (isPressed) lerp(color, ElementsColors.glass, 0.45f) else color, Offset(left, floor - height), Size(width, height * 0.55f), CornerRadius(0.1f))
        drawRoundRect(ElementsColors.iron, Offset(left - 0.1f, floor - 0.07f), Size(width + 0.2f, 0.09f), CornerRadius(0.04f))
    }

    private fun DrawScope.drawLever(lever: ElementsLever, isOn: Boolean) {
        val color = switchColors.getValue(lever.id)
        val foot = Offset(lever.x.toFloat(), lever.y.toFloat())
        val knob = foot + Offset(if (isOn) 0.5f else -0.5f, -0.95f)
        drawLine(ElementsColors.lightIron, foot - Offset(0f, 0.15f), knob, strokeWidth = 0.13f, cap = StrokeCap.Round)
        drawCircle(lerp(color, ElementsColors.shadow, if (isOn) 0f else 0.3f), 0.2f, knob)
        drawCircle(ElementsColors.glass, 0.07f, knob - Offset(0.06f, 0.07f), alpha = if (isOn) 0.9f else 0.4f)
        drawArc(ElementsColors.iron, startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = foot - Offset(0.38f, 0.28f), size = Size(0.76f, 0.56f))
    }

    private fun DrawScope.drawMover(solid: ElementsSolid, mover: ElementsMover, stepShare: Double) {
        val color = machineColor(mover.color)
        val corner = solid.shownAt(stepShare)
        val size = Size(solid.width.toFloat(), solid.height.toFloat())
        drawRoundRect(ElementsColors.iron, corner, size, CornerRadius(0.12f))
        when (mover.look) {
            ElementsMoverLook.LIFT -> {
                drawRoundRect(color, corner, Size(size.width, minOf(0.17f, size.height)), CornerRadius(0.08f))
                var x = 0.4f
                while (x < size.width) {
                    drawCircle(ElementsColors.lightIron, 0.05f, corner + Offset(x, size.height * 0.75f))
                    x += 0.8f
                }
            }
            ElementsMoverLook.WALL -> {
                val isAway = solid.left != mover.x || solid.top != mover.y
                val light = if (isAway) lerp(color, ElementsColors.glass, 0.4f) else lerp(color, ElementsColors.shadow, 0.25f)
                drawRoundRect(light, corner + Offset(size.width * 0.3f, 0.2f), Size(size.width * 0.4f, size.height - 0.4f), CornerRadius(0.12f))
                if (isAway) drawRoundRect(color, corner - Offset(0.1f, 0.1f), Size(size.width + 0.2f, size.height + 0.2f), CornerRadius(0.2f), alpha = 0.35f, style = ThickLine)
                drawRoundRect(ElementsColors.lightIron, corner, size, CornerRadius(0.12f), style = ThinLine)
            }
        }
    }

    private fun DrawScope.drawBox(box: ElementsBox, stepShare: Double) {
        val corner = box.solid.shownAt(stepShare)
        val size = BOX_SIZE.toFloat()
        drawRoundRect(ElementsColors.wood, corner, Size(size, size), CornerRadius(0.1f))
        drawLine(ElementsColors.darkWood, corner + Offset(0.2f, 0.2f), corner + Offset(size - 0.2f, size - 0.2f), strokeWidth = 0.17f)
        drawLine(ElementsColors.darkWood, corner + Offset(size - 0.2f, 0.2f), corner + Offset(0.2f, size - 0.2f), strokeWidth = 0.17f)
        drawRoundRect(ElementsColors.darkWood, corner + Offset(0.08f, 0.08f), Size(size - 0.16f, size - 0.16f), CornerRadius(0.08f), style = ThickLine)
    }

    private fun ElementsSolid.shownAt(stepShare: Double) =
        Offset((lastLeft + (left - lastLeft) * stepShare).toFloat(), (lastTop + (top - lastTop) * stepShare).toFloat())

    private fun DrawScope.drawFan(fan: ElementsFan, isOn: Boolean, seconds: Float) {
        val floor = (fan.y + fan.height).toFloat()
        val left = fan.x.toFloat()
        val width = fan.width.toFloat()
        drawRoundRect(ElementsColors.iron, Offset(left + 0.1f, floor - 0.22f), Size(width - 0.2f, 0.3f), CornerRadius(0.1f))
        drawRoundRect(machineColor(fan.color), Offset(left + 0.1f, floor - 0.22f), Size(width - 0.2f, 0.1f), CornerRadius(0.05f))
        val blades = if (isOn) sin(seconds * 30f) else 0.8f
        drawLine(ElementsColors.lightIron, Offset(left + width / 2 - blades * width * 0.36f, floor - 0.3f), Offset(left + width / 2 + blades * width * 0.36f, floor - 0.3f), strokeWidth = 0.12f, cap = StrokeCap.Round)
        if (!isOn) return
        repeat((width * 3).toInt()) { index ->
            val x = left + (index + 0.5f) / 3f
            val rise = (seconds * (0.7f + 0.4f * noise(index, 1)) + noise(index, 2)) % 1f
            val y = floor - 0.4f - rise * (fan.height.toFloat() - 0.6f)
            drawLine(ElementsColors.glass, Offset(x, y), Offset(x, y - 0.7f), strokeWidth = 0.06f, cap = StrokeCap.Round, alpha = 0.4f * sin(rise * PI.toFloat()))
        }
    }

    private companion object {
        val ThinLine = Stroke(width = 0.06f)
        val ThickLine = Stroke(width = 0.16f)
    }
}

private fun ElementsLevel.poolStrips(): List<PoolStrip> = buildList {
    for (row in 0 until rowCount) {
        var column = 0
        while (column < columns) {
            val pool = poolAt(column, row)
            val left = column
            while (column < columns && poolAt(column, row) == pool) column++
            if (pool != null) add(PoolStrip(pool, left, right = column, row))
        }
    }
}
