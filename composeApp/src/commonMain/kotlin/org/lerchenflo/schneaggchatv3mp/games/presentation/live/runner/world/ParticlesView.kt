package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world

import io.github.erkko68.filament.MaterialInstance
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.stage.StageMesh
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val PARTICLES = 48

/** How the parts of a burst fly, in meters and seconds. */
internal class ParticleLook(
    val life: Float,
    val gravity: Float,
    val spin: Float,
    val aside: Float,
    val slowestUp: Float,
    val fastestUp: Float,
    /** For how much of its life it has passed already. */
    val sizeAt: (Float) -> Float,
)

internal val Stars = ParticleLook(life = 0.75f, gravity = 14f, spin = 9f, aside = 6f, slowestUp = 2f, fastestUp = 8f, sizeAt = { 1.3f * (1f - it) })

/** From wheels that are pressed down. */
internal val Sparks = ParticleLook(life = 0.3f, gravity = 12f, spin = 20f, aside = 2f, slowestUp = 0.6f, fastestUp = 2.8f, sizeAt = { 0.45f * (1f - it) })

/** Swells a bit and slowly becomes nothing. */
internal val Dust = ParticleLook(life = 0.5f, gravity = -1f, spin = 2f, aside = 2.2f, slowestUp = 0.2f, fastestUp = 1.1f, sizeAt = { sin(PI.toFloat() * (0.25f + 0.75f * it)) })

internal val Confetti = ParticleLook(life = 1.6f, gravity = 7f, spin = 7f, aside = 3.2f, slowestUp = 3f, fastestUp = 7.5f, sizeAt = { minOf(1f, 3f * (1f - it)) })

/** Many small things that burst out of a place. */
internal class ParticlesView(stage: RunnerStage, mesh: StageMesh, private val look: ParticleLook, paint: MaterialInstance = stage.matte) {
    private inner class Particle {
        var age = look.life
        var x = 0f
        var y = 0f
        var z = 0f
        var speedX = 0f
        var speedY = 0f
        var speedZ = 0f
    }

    private val crowd = stage.addCrowd(mesh, PARTICLES, paint, castsShadow = false)
    private val particles = List(PARTICLES) { Particle() }
    private val random = Random(0)
    private var next = 0

    /** [forwardSpeed]: how fast who bursts them out goes. */
    fun burst(count: Int, x: Float, y: Float, z: Float, forwardSpeed: Float) = repeat(count) {
        throwOut(x, y, z, speedX = between(-look.aside, look.aside), speedZ = between(-look.aside, look.aside) * 0.6f - forwardSpeed)
    }

    /** Evenly to all sides, with [speed]. */
    fun burstRing(count: Int, x: Float, y: Float, z: Float, speed: Float, forwardSpeed: Float) = repeat(count) { index ->
        val angle = index * 2 * PI.toFloat() / count
        throwOut(x, y, z, speedX = sin(angle) * speed, speedZ = cos(angle) * speed - forwardSpeed)
    }

    private fun throwOut(x: Float, y: Float, z: Float, speedX: Float, speedZ: Float) {
        val particle = particles[next]
        next = (next + 1) % PARTICLES
        particle.age = 0f
        particle.x = x
        particle.y = y
        particle.z = z
        particle.speedX = speedX
        particle.speedY = between(look.slowestUp, look.fastestUp)
        particle.speedZ = speedZ
    }

    fun show(seconds: Float) {
        var isAnyShown = false
        particles.forEachIndexed { index, particle ->
            particle.age += seconds
            if (particle.age >= look.life) return@forEachIndexed crowd.hide(index)
            isAnyShown = true
            particle.speedY -= look.gravity * seconds
            particle.x += particle.speedX * seconds
            particle.y += particle.speedY * seconds
            particle.z += particle.speedZ * seconds
            crowd.place(index, particle.x, particle.y, particle.z, turn = particle.age * look.spin + index, scale = look.sizeAt(particle.age / look.life))
        }
        if (isAnyShown) crowd.commit()
        crowd.thing.isShown = isAnyShown
    }

    private fun between(from: Float, to: Float) = from + random.nextFloat() * (to - from)
}
