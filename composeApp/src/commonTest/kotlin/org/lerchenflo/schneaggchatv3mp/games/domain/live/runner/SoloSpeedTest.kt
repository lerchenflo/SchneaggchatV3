package org.lerchenflo.schneaggchatv3mp.games.domain.live.runner

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isBetween
import assertk.assertions.isCloseTo
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMove
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerStatus
import kotlin.random.Random
import kotlin.test.Test

private const val OWN_ID = "anna"
private const val LANE = 1

/** About 100 meters per second. */
private const val VERY_LATE = 600_000L

/** Snail Rush alone gets faster without end, and also then everything on the track counts. */
class SoloSpeedTest {

    private val solo = RunnerPace(SoloSpeed)

    private fun RunnerPace.speedAfter(seconds: Int): Double = speedAt(distanceAt(seconds * 1000L))

    /** Runs straight on through [objects] and tells what was sent. The pictures come every [frameMillis]. */
    private fun runThrough(objects: List<RunnerObject>, frameMillis: Long, millis: Long): Pair<RunnerRace, List<RunnerMove>> {
        val sent = mutableListOf<RunnerMove>()
        val match = RunnerMatch(speed = SoloSpeed, lanes = 3, runners = listOf(RunnerStatus(OWN_ID, lane = LANE, lives = 1)), objects = objects)
        val race = RunnerRace(match, OWN_ID, serverNow = VERY_LATE, send = sent::add)
        for (now in VERY_LATE..VERY_LATE + millis step frameMillis) race.advance(now)
        return race to sent
    }

    @Test
    fun startsAt13IsAt26After90SecondsAndNeverStopsGettingFaster() {
        assertThat(solo.speedAfter(0)).isCloseTo(13.0, 0.01)
        assertThat(solo.speedAfter(90)).isCloseTo(26.0, 0.01)
        assertThat(solo.speedAfter(300)).isCloseTo(56.3, 0.1)
        assertThat(solo.speedAfter(301)).isGreaterThan(solo.speedAfter(300))
        assertThat(solo.speedAfter(3_600)).isGreaterThan(500.0)
        assertThat(solo.secondsAt(solo.distanceAt(300_000))).isCloseTo(300.0, 0.001)
    }

    @Test
    fun theOnlineSpeedsAreAsBefore() {
        val speeds = RunnerSpeed.entries.map { speed -> RunnerPace(speed).let { listOf(it.speedAfter(0), it.speedAfter(600), it.distanceAt(200_000)) } }
        val expected = listOf(listOf(9.0, 20.0, 3135.714), listOf(11.0, 26.0, 4075.0), listOf(13.0, 30.0, 4888.462))
        for ((speed, values) in speeds.zip(expected)) for ((actual, value) in speed.zip(values)) assertThat(actual).isCloseTo(value, 0.001)
    }

    @Test
    fun noObstacleIsSkippedAtAVeryHighSpeed() {
        for (frameMillis in listOf(16L, 1_000L)) for (offset in 0..20) {
            val at = solo.distanceAt(VERY_LATE) + 60 + offset * 0.37
            val bar = RunnerObject(1, ObjectKind.LOW, LANE, at, length = 1.0)
            val crashes = runThrough(listOf(bar), frameMillis, millis = 2_000).second.filterIsInstance<RunnerMove.Crash>()
            assertThat(crashes.map { it.thingId }).containsExactly(1)
            assertThat(solo.distanceAt(crashes.single().at)).isBetween(at - 1, at + 2)
        }
    }

    @Test
    fun aRampStillLeadsOntoThePlatformAtAVeryHighSpeed() {
        for (frameMillis in listOf(16L, 40L)) for (offset in 0..20) {
            val at = solo.distanceAt(VERY_LATE) + 60 + offset * 0.37
            val ramp = RunnerObject(1, ObjectKind.RAMP, LANE, at, length = 8.0)
            val platform = RunnerObject(2, ObjectKind.PLATFORM, LANE, at + 8, length = 400.0, height = PLATFORM_HEIGHT)
            val (race, sent) = runThrough(listOf(ramp, platform), frameMillis, millis = 2_000)
            assertThat(sent).isEmpty()
            assertThat(race.own?.heightAt(race.now)).isEqualTo(PLATFORM_HEIGHT)
        }
    }

    @Test
    fun theTrackIsBuiltFarEnoughAheadAndKeptForAHangingPicture() {
        val match = SoloMatch(OWN_ID, Random(1)).goOn(VERY_LATE + 3_000)
        val obstacles = match.objects.filter { it.kind in Obstacles || it.kind == ObjectKind.PLATFORM }
        assertThat(obstacles.maxOf { it.at }).isGreaterThan(solo.distanceAt(VERY_LATE + 9_000))
        assertThat(solo.distanceAt(VERY_LATE - 1_000)).isGreaterThan(obstacles.minOf { it.at })
    }
}
