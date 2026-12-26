package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.MaterialInstance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val PARTICLES = 48

/** Meters from the camera. */
private const val GONE_WITHIN = 2.2f
private const val WHOLE_FROM = 3.6f

/** What has fallen down: its height, how fast it has to fall to jump up again, and what is left of its speed each time. */
private const val LIES_AT = 0.03f
private const val SLOWEST_BOUNCE = 1f
private const val SLIDES_ON = 0.55f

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
    /** Of its speed when it falls on the road, null: it falls through. */
    val bounce: Float? = null,
    /** In meters around the place they burst out of. */
    val scatter: Float = 0f,
)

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
        var angle = 0f

        fun fly(seconds: Float) {
            speedY -= look.gravity * seconds
            x += speedX * seconds
            y += speedY * seconds
            z += speedZ * seconds
            if (look.bounce == null) angle += look.spin * seconds else bounceOn(look.bounce, seconds)
        }

        /** Tumbles through the air and lies flat in the end. */
        private fun bounceOn(bounce: Float, seconds: Float) {
            if (y <= LIES_AT && speedY < 0f) {
                y = LIES_AT
                speedY = if (speedY < -SLOWEST_BOUNCE) -speedY * bounce else 0f
                speedX *= SLIDES_ON
                speedZ *= SLIDES_ON
            }
            val isLying = y <= LIES_AT && speedY == 0f
            angle = if (isLying) 0f else angle + look.spin * seconds
        }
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
        particle.x = x + between(-look.scatter, look.scatter)
        particle.y = y + between(-look.scatter, look.scatter) / 2
        particle.z = z + between(-look.scatter, look.scatter)
        particle.speedX = speedX
        particle.speedY = between(look.slowestUp, look.fastestUp)
        particle.speedZ = speedZ
        particle.angle = next.toFloat()
    }

    /**
     * @param carriedAlong how far those they belong to moved on.
     * @param clearAround whoever looks from there sees none right in front of them.
     */
    fun show(seconds: Float, carriedAlong: Float = 0f, clearAround: Point3? = null) {
        var isAnyShown = false
        particles.forEachIndexed { index, particle ->
            particle.age += seconds
            if (particle.age >= look.life) return@forEachIndexed crowd.hide(index)
            isAnyShown = true
            particle.fly(seconds)
            particle.z += carriedAlong
            val tumbles = if (look.bounce == null) 0f else particle.angle
            crowd.place(index, particle.x, particle.y, particle.z, turn = particle.angle + index, pitch = tumbles, scale = look.sizeAt(particle.age / look.life) * particle.shareFrom(clearAround))
        }
        if (isAnyShown) crowd.commit()
        crowd.thing.isShown = isAnyShown
    }

    private fun Particle.shareFrom(eye: Point3?): Float =
        if (eye == null) 1f else shareBetween((Point3(x, y, z) - eye).length, GONE_WITHIN, WHOLE_FROM)

    private fun between(from: Float, to: Float) = from + random.nextFloat() * (to - from)
}
