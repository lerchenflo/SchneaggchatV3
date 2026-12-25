package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import kotlin.random.Random

private const val STARS = 48
private const val LIFE_SECONDS = 0.75f
private const val GRAVITY = 14f
private const val SPIN = 9f

/** Stars that burst out of a crash or a push. */
internal class StarsView(stage: RunnerStage) {
    private class Star {
        var age = LIFE_SECONDS
        var x = 0f
        var y = 0f
        var z = 0f
        var speedX = 0f
        var speedY = 0f
        var speedZ = 0f
    }

    private val crowd = stage.addCrowd(stage.mesh(starShape()), STARS, castsShadow = false)
    private val stars = List(STARS) { Star() }
    private val random = Random(0)
    private var next = 0

    /** [forwardSpeed]: how fast who bursts them out goes, in meters per second. */
    fun burst(count: Int, x: Float, y: Float, z: Float, forwardSpeed: Float) = repeat(count) {
        val star = stars[next]
        next = (next + 1) % STARS
        star.age = 0f
        star.x = x
        star.y = y
        star.z = z
        star.speedX = between(-6f, 6f)
        star.speedY = between(2f, 8f)
        star.speedZ = between(-4f, 3f) - forwardSpeed
    }

    fun show(seconds: Float) {
        var isAnyShown = false
        stars.forEachIndexed { index, star ->
            star.age += seconds
            if (star.age >= LIFE_SECONDS) return@forEachIndexed crowd.hide(index)
            isAnyShown = true
            star.speedY -= GRAVITY * seconds
            star.x += star.speedX * seconds
            star.y += star.speedY * seconds
            star.z += star.speedZ * seconds
            crowd.place(index, star.x, star.y, star.z, turn = star.age * SPIN + index, scale = 1.3f * (1f - star.age / LIFE_SECONDS))
        }
        if (isAnyShown) crowd.commit()
        crowd.thing.isShown = isAnyShown
    }

    private fun between(from: Float, to: Float) = from + random.nextFloat() * (to - from)
}
