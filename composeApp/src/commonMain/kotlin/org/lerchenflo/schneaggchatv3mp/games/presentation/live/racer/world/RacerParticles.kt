package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.world

import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.ParticleLook
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.WindZone
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.meshShape
import kotlin.math.sqrt

/** From metal on metal. */
internal val MetalSparks = ParticleLook(life = 0.55f, gravity = 13f, spin = 14f, aside = 5f, slowestUp = 0.8f, fastestUp = 5f, sizeAt = { 1f - it }, scatter = 0.12f)

/** From tires that slide and from a wreck. */
internal val Smoke = ParticleLook(life = 1.3f, gravity = -0.5f, spin = 0.8f, aside = 1.1f, slowestUp = 0.3f, fastestUp = 1.2f, sizeAt = { SMOKE_SPREADS * sqrt(it) }, scatter = 0.45f)

/** From plastic and glass that breaks. They stay on the road. */
internal val BrokenParts = ParticleLook(life = 9f, gravity = 13f, spin = 9f, aside = 6f, slowestUp = 2f, fastestUp = 8f, sizeAt = ::untilItIsGone, bounce = 0.35f)
internal val Splinters = ParticleLook(life = 7f, gravity = 13f, spin = 15f, aside = 7f, slowestUp = 1f, fastestUp = 7f, sizeAt = ::untilItIsGone, bounce = 0.25f)

/** From a bale of hay. */
internal val Straw = ParticleLook(life = 1.7f, gravity = 7f, spin = 7f, aside = 5f, slowestUp = 1.5f, fastestUp = 7f, sizeAt = ::untilItIsGone, scatter = 0.6f)

private fun untilItIsGone(share: Float): Float = minOf(1f, 10f * (1f - share))

/** Behind the exhaust during a boost. */
internal val Flames = ParticleLook(life = 0.16f, gravity = 0f, spin = 20f, aside = 0.4f, slowestUp = -0.2f, fastestUp = 0.4f, sizeAt = { 1.6f * (1f - it) })

/** During a boost the grain of the asphalt runs together into lines, only on the road and beside the followed car. */
internal val RoadWind = WindZone(lines = 34, metersPerSecond = 58f, farthestAhead = 75f, nearestAside = 1.3f, farthestAside = 7f, lowest = 0.014f, highest = 0.02f)

private val SparkColor = Color(0xFFFFC46A)
private val PartColor = Color(0xFF1D2024)
private val SplinterColor = Color(0xFFCFE4EA)
private val SmokeColor = Color(0xFFD6D8DA)

/** Of a broken engine. */
internal val EngineSmokeColor = Color(0xFF3A3C3F)
private val FlameColor = Color(0xFF7FC4FF)
private val StreakColor = Color(0xFF8B8E94)
private const val STREAK_LENGTH = 9f

/** So many times as big as at first it is gone, see runner_glass.mat. */
private const val SMOKE_SPREADS = 2.4f

internal fun sparkShape(): MeshShape = meshShape { box(Point3.Zero, 0.022f, 0.022f, 0.2f, SparkColor, glow = 1f) }

internal fun smokeShape(color: Color = SmokeColor): MeshShape = meshShape { ellipsoid(Point3.Zero, Point3(0.42f, 0.34f, 0.42f), color, rings = 7, sides = 12) }

internal fun partShape(): MeshShape = meshShape { box(Point3.Zero, 0.34f, 0.05f, 0.2f, PartColor, topShare = 0.7f) }

internal fun strawShape(): MeshShape = meshShape { box(Point3.Zero, 0.3f, 0.07f, 0.16f, RacerStyle.hay, topColor = RacerStyle.hayEnd, topShare = 0.6f) }

internal fun splinterShape(): MeshShape = meshShape { box(Point3.Zero, 0.07f, 0.02f, 0.06f, SplinterColor, glow = 0.35f, topShare = 0.5f) }

internal fun flameShape(): MeshShape = meshShape { ellipsoid(Point3.Zero, Point3(0.07f, 0.07f, 0.2f), FlameColor, rings = 5, sides = 8, glow = 1f) }

internal fun streakShape(): MeshShape = meshShape { box(Point3(0f, 0f, -STREAK_LENGTH / 2), 0.035f, 0.004f, STREAK_LENGTH, StreakColor) }
