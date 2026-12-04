package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine

import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.RodeoSectionUi
import kotlin.random.Random

// Stretches of landscape the track runs through now and then: a forest, with trees in the
// background and magic mushrooms on the ground. Sections lie on the track like fences: they scroll
// with the ground, [x] is where they begin.

/** Game seconds until the first section, and between the end of one and the next. */
private const val SECTION_FIRST_SECONDS = 55f
private const val SECTION_INTERVAL_MIN = 45f
private const val SECTION_INTERVAL_RANDOM = 30f

internal const val FOREST_WIDTH = 1500f

internal class LandscapeSection(var x: Float, val width: Float) {
    val seed = Random.nextInt(1000)
}

internal class RodeoLandscape {
    val sections = mutableListOf<LandscapeSection>()
    private var nextIn = SECTION_FIRST_SECONDS

    /** Nothing of a section is ahead or in the picture. */
    val isClear: Boolean get() = sections.isEmpty()

    private val forest: LandscapeSection? get() = sections.firstOrNull()

    fun reset() {
        sections.clear()
        nextIn = SECTION_FIRST_SECONDS
    }

    fun scroll(scroll: Float, worldWidth: Float) {
        sections.forEach { it.x -= scroll }
        // Kept until it is well out of the picture on the left, so the parallax backdrop can slide out
        sections.removeAll { it.x + it.width < -worldWidth }
    }

    /** Counts down while [allowed] and nothing is in view, then places a forest at the right edge. */
    fun tick(dt: Float, worldWidth: Float, allowed: Boolean) {
        if (!allowed || !isClear) return
        nextIn -= dt
        if (nextIn > 0f) return
        nextIn = SECTION_INTERVAL_MIN + Random.nextFloat() * SECTION_INTERVAL_RANDOM
        sections.add(LandscapeSection(x = worldWidth, width = FOREST_WIDTH))
    }

    /** The stretch from [from] to [to] lies (partly) in a forest. */
    fun inForest(from: Float, to: Float): Boolean {
        val forest = forest ?: return false
        return forest.x < to && forest.x + forest.width > from
    }

    fun ui(): List<RodeoSectionUi> = sections.map {
        RodeoSectionUi(x = it.x, width = it.width, seed = it.seed)
    }
}
