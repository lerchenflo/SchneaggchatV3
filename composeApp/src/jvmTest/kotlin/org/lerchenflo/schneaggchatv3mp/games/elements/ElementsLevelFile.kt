package org.lerchenflo.schneaggchatv3mp.games.elements

import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsElement
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsInput
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsLevel

/** `key=value` lines, then `grid` and its rows, then `machines` and their lines. */
class ElementsLevelFile(text: String) {
    private val lines = text.lines()
    private val gridAt = lines.indexOf("grid")
    private val machinesAt = lines.indexOf("machines")
    private val values = lines.take(gridAt).filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }

    val targetSeconds: Int = values.getValue("target").toInt()
    val names: Map<String, String> = listOf("en", "de", "it").associateWith { values.getValue("name.$it") }
    val level: ElementsLevel = ElementsLevel.of(rows = lines.subList(gridAt + 1, machinesAt), machines = lines.drop(machinesAt + 1))
}

/** One line for each figure: `FIRE 0> 84>^ 96> 200-` is the step in which it changes what it does, `<`, `>` or `-` to stand, and `^` for the jump. */
class ElementsProof(text: String) {
    private val changes: Map<ElementsElement, List<Pair<Int, ElementsInput>>> = text.lines().filter { it.isNotBlank() }.associate { line ->
        val words = line.split(' ')
        ElementsElement.valueOf(words[0]) to words.drop(1).map(::change)
    }

    private fun change(word: String): Pair<Int, ElementsInput> {
        val step = word.takeWhile { it.isDigit() }
        return step.toInt() to ElementsInput(direction = "<->".indexOf(word[step.length]) - 1, isJumpPressed = word.endsWith('^'))
    }

    val lastStep: Int = changes.values.flatten().maxOf { it.first }

    fun inputsAt(step: Int): Map<ElementsElement, ElementsInput> =
        changes.mapNotNull { (element, list) -> list.lastOrNull { it.first <= step }?.let { element to it.second } }.toMap()
}
