package org.lerchenflo.schneaggchatv3mp.games.elements

import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ELEMENTS_STEP_MILLIS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsElement
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsFigure
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsInput
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsSwitchboard
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsWorld
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.BOX_SIZE
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.FIGURE_WIDTH
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.isDoorOf
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.isGemTouchedBy
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.isUnder
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.turnedBy

/** Plays a level with the real physics and the rules of the server, without a net in between. */
class ElementsTrial(val level: ElementsLevel) {
    val figures = level.starts.map { start -> ElementsFigure(start.element!!).apply { placeAt(start.x, start.y) } }
    val world = ElementsWorld(level, startsAt = 0.0)
    val board = ElementsSwitchboard(level)
    val takenGems = mutableSetOf<Int>()

    var steps = 0
        private set
    var isFinished = false
        private set

    /** Who died of what. */
    var death: String? = null
        private set

    val millis: Double get() = steps * ELEMENTS_STEP_MILLIS

    fun figure(element: ElementsElement): ElementsFigure = figures.first { it.element == element }

    fun step(inputs: Map<ElementsElement, ElementsInput>) {
        steps++
        world.moveMachines(millis)
        world.boxes.forEach { it.step(world) }
        figures.forEach { figure ->
            val xBefore = figure.body.x
            figure.step(world, inputs[figure.element] ?: ElementsInput())
            passLevers(figure, xBefore)
            takeGems(figure)
            figure.deadlyPool(level)?.let { death = "${figure.element} in $it at ${figure.body.x}, ${figure.body.y}" }
        }
        work()
        isFinished = figures.all { figure -> level.doors.any { it.isDoorOf(figure.element, figure.body.x, figure.body.y) } }
    }

    private fun passLevers(figure: ElementsFigure, xBefore: Double) = level.levers.forEach { lever ->
        lever.turnedBy(xBefore, figure.body.x, figure.body.y)?.let { board.turn(lever.id, it) }
    }

    private fun takeGems(figure: ElementsFigure) = level.gems.forEachIndexed { id, gem ->
        val isForFigure = gem.element == null || gem.element == figure.element
        if (isForFigure && gem.isGemTouchedBy(figure.body.x, figure.body.y)) takenGems += id
    }

    private fun work() {
        val started = board.update(millis) { button ->
            figures.any { button.isUnder(it.body.x, it.body.y, FIGURE_WIDTH) } || world.boxes.any { button.isUnder(it.body.x, it.body.y, BOX_SIZE) }
        }
        started.forEach { world.start(it, board.runOf(it)) }
        level.fans.indices.forEach { world.turnFan(it, board.isFanOn(it)) }
    }
}
