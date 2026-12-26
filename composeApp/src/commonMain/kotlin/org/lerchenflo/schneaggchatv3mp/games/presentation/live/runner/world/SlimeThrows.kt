package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ParticleLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ParticlesView
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage

private const val MOST_AT_ONCE = 8
private const val BOW_HEIGHT = 1.6f
private const val DROPS = 10

/** How long slime is in the air. */
internal const val THROW_MILLIS = 380L

private val Drops = ParticleLook(life = 0.5f, gravity = 16f, spin = 5f, aside = 3.5f, slowestUp = 2f, fastestUp = 5f, sizeAt = { 1.2f * (1f - it) })

/** Slime on its bow from who threw it to its place on the road, where it splashes. */
internal class SlimeThrows(stage: RunnerStage) {
    private class Throw(val from: Point3, val to: Point3, val startedAt: Long)

    private val drop = stage.mesh(slimeDropShape())
    private val blobs = stage.addCrowd(drop, MOST_AT_ONCE, castsShadow = false)
    private val drops = ParticlesView(stage, drop, Drops)
    private val inAir = ArrayDeque<Throw>()

    fun start(from: Point3, to: Point3, now: Long) {
        if (inAir.size == MOST_AT_ONCE) inAir.removeFirst()
        inAir.addLast(Throw(from, to, now))
    }

    fun show(now: Long, seconds: Float) {
        while (inAir.isNotEmpty() && now - inAir.first().startedAt >= THROW_MILLIS) {
            inAir.removeFirst().to.let { drops.burst(DROPS, it.x, it.y, it.z, forwardSpeed = 0f) }
        }
        drops.show(seconds)
        blobs.thing.isShown = inAir.isNotEmpty()
        if (inAir.isEmpty()) return
        for (index in 0 until MOST_AT_ONCE) {
            val flying = inAir.getOrNull(index)
            if (flying == null) blobs.hide(index) else place(index, flying, now)
        }
        blobs.commit()
    }

    private fun place(index: Int, flying: Throw, now: Long) {
        val way = (now - flying.startedAt).toFloat() / THROW_MILLIS
        val at = flying.from * (1f - way) + flying.to * way
        blobs.place(index, at.x, at.y + BOW_HEIGHT * 4 * way * (1f - way), at.z, turn = way * 6f, scale = 3f)
    }
}
