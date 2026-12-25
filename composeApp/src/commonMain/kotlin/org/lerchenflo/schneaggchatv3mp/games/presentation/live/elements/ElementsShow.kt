package org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.lerchenflo.schneaggchatv3mp.games.domain.live.ElementsPlayer
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsElement
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsPlay
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsPose

private const val LONGEST_STEP_MILLIS = 100L
private const val TRAIL_EVERY_SECONDS = 0.055f
private const val RIVAL_ALPHA = 0.28f
private const val SHAKE_SECONDS = 0.35f
private const val SHAKE_WAY = 0.22f

/** A figure in the picture, with what its look remembers. */
internal class ElementsActor(val player: ElementsPlayer, val isOwn: Boolean, val isRival: Boolean) {
    val pose = ElementsPose()
    val look = ElementsFigureLook()
    var secondsSinceTrail = 0f
}

/** All that moves in the picture of one start of a level, from one picture to the next. */
internal class ElementsShow(private val play: ElementsPlay, ownUserId: String) {
    /** The own figure is the last one, over the others. */
    val actors: List<ElementsActor> = (play.stage.rivals + play.stage.ownTeam)
        .map { ElementsActor(it, isOwn = it.userId == ownUserId, isRival = it.team != play.stage.team) }
        .sortedWith(compareBy({ !it.isRival }, { it.isOwn }))

    /** Whom the picture follows: the own figure, for who watches the first one. */
    val followed: ElementsActor? = actors.lastOrNull { it.isOwn } ?: actors.firstOrNull { !it.isRival }
    private val sparks = ElementsSparks()
    private var lastNow: Long? = null
    private var shakeLeft = 0f

    /** Runs on for flames and waves. */
    var seconds = 0f
        private set

    /** How long the last step was. */
    var stepSeconds = 0f
        private set

    /** Right after a death, in fields. */
    val shake: Offset
        get() = if (shakeLeft <= 0f) Offset.Zero else Offset(sin(shakeLeft * 90f), cos(shakeLeft * 70f)) * (SHAKE_WAY * shakeLeft / SHAKE_SECONDS)

    fun advance(now: Long, onHappening: (ElementsHappening) -> Unit) {
        stepSeconds = ((now - (lastNow ?: now)).coerceIn(0, LONGEST_STEP_MILLIS)) / 1000f
        lastNow = now
        seconds += stepSeconds
        play.advance(now)
        for (actor in actors) {
            play.poseOf(actor.player, now, actor.pose)
            actor.look.update(actor.pose, stepSeconds.toDouble())
            if (!actor.isRival) leaveTrail(actor)
        }
        play.readHappenings {
            show(it)
            onHappening(it)
        }
        sparks.advance(stepSeconds)
        shakeLeft -= stepSeconds
    }

    fun drawFigures(scope: DrawScope, painter: ElementsFigurePainter) {
        for (actor in actors) {
            if (!actor.pose.isVisible || !play.isSomewhere(actor.player)) continue
            when {
                actor.isRival -> painter.draw(scope, actor.player.element, actor.pose, actor.look, seconds, RIVAL_ALPHA)
                actor.player.userId in play.stoneIds -> painter.drawStone(scope, actor.pose)
                else -> painter.draw(scope, actor.player.element, actor.pose, actor.look, seconds)
            }
        }
    }

    fun drawSparks(scope: DrawScope) = sparks.draw(scope)

    private fun leaveTrail(actor: ElementsActor) {
        val pose = actor.pose
        val isMoving = abs(pose.speedX) > 2 || abs(pose.speedY) > 2
        actor.secondsSinceTrail += stepSeconds
        if (!isMoving || !pose.isVisible || actor.secondsSinceTrail < TRAIL_EVERY_SECONDS) return
        actor.secondsSinceTrail = 0f
        val element = actor.player.element
        val isRising = element == ElementsElement.FIRE || element == ElementsElement.LIGHTNING
        sparks.trail(pose.x.toFloat(), pose.y.toFloat() - 0.7f, element.colors.light, weight = if (isRising) -0.25f else 0.5f)
    }

    private fun show(happening: ElementsHappening) {
        when (happening) {
            is ElementsHappening.GemTaken -> {
                val gem = play.level.gems.getOrNull(happening.gem) ?: return
                val colors = gem.element?.colors
                sparks.burst(gem.x.toFloat(), gem.y.toFloat() - 0.5f, colors?.main ?: ElementsColors.whiteGem, colors?.light ?: ElementsColors.glass, count = 16, speed = 5f)
            }
            is ElementsHappening.Died -> {
                val colors = play.stage.players.find { it.userId == happening.userId }?.element?.colors ?: return
                sparks.burst(happening.x.toFloat(), happening.y.toFloat() - 0.7f, colors.main, colors.light, count = 46, speed = 9f)
                shakeLeft = SHAKE_SECONDS
            }
        }
    }
}
