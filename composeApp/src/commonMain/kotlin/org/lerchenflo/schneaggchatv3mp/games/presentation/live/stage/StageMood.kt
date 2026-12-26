package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

/** Light, sky and haze of a part of the world. Going from one to the next is a [mix] of both. */
internal data class StageMood(
    val sun: LightColor,
    val ambient: LightColor,
    val ground: LightColor,
    val zenith: LightColor,
    val horizon: LightColor,
    val mountains: LightColor,
    /** 0: none, 1: as high as those beside a wide valley. */
    val mountainHeight: Float,
    /** From 0 to 1. */
    val clouds: Float,
    val hazeStart: Float,
    val hazeDensity: Float,
    /** What everything far away fades into. */
    val haze: LightColor = horizon,
    /** Where the light of the sun goes to. */
    val sunDirection: Point3 = HighSun,
    /** How narrow the haze is lit around the sun, 0: not at all. */
    val sunInHaze: Float = 0f,
)

private val HighSun = Point3(-0.45f, -0.8f, -0.4f).normalized()

/** Light adds up only in linear numbers; [strength] can go far above the white of a screen. */
internal data class LightColor(val red: Float, val green: Float, val blue: Float) {
    constructor(color: Color, strength: Float = 1f) : this(
        red = color.red.toLinearLight() * strength,
        green = color.green.toLinearLight() * strength,
        blue = color.blue.toLinearLight() * strength,
    )

    fun mix(other: LightColor, share: Float) = LightColor(
        red = red.mix(other.red, share),
        green = green.mix(other.green, share),
        blue = blue.mix(other.blue, share),
    )
}

internal fun StageMood.mix(other: StageMood, share: Float) = StageMood(
    sun = sun.mix(other.sun, share),
    ambient = ambient.mix(other.ambient, share),
    ground = ground.mix(other.ground, share),
    zenith = zenith.mix(other.zenith, share),
    horizon = horizon.mix(other.horizon, share),
    mountains = mountains.mix(other.mountains, share),
    mountainHeight = mountainHeight.mix(other.mountainHeight, share),
    clouds = clouds.mix(other.clouds, share),
    hazeStart = hazeStart.mix(other.hazeStart, share),
    hazeDensity = hazeDensity.mix(other.hazeDensity, share),
    haze = haze.mix(other.haze, share),
    sunDirection = (sunDirection * (1f - share) + other.sunDirection * share).normalized(),
    sunInHaze = sunInHaze.mix(other.sunInHaze, share),
)

private fun Float.mix(other: Float, share: Float) = this + (other - this) * share

private fun Float.toLinearLight(): Float = if (this <= 0.04045f) this / 12.92f else ((this + 0.055f) / 1.055f).pow(2.4f)
