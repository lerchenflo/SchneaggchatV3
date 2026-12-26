package org.lerchenflo.schneaggchatv3mp.games.domain.live.elements

// This file, ElementsPhysics.kt and ElementsMachines.kt are the same in the app and on the server (only the
// package differs), so that a phone and the server see the same level. Distances are in fields of the grid:
// x counts to the right, y counts DOWN from the top edge. Times are in milliseconds.

enum class ElementsElement { FIRE, WATER, EARTH, LIGHTNING }

/** What lies in a pool. [harmlessFor] null: kills everybody. */
enum class ElementsPool(val sign: Char, val harmlessFor: ElementsElement?) {
    LAVA('f', ElementsElement.FIRE),
    WATER('w', ElementsElement.WATER),
    THORNS('e', ElementsElement.EARTH),
    CURRENT('l', ElementsElement.LIGHTNING),
    SLIME('s', null),
}

/** A place in the grid for one [element], null for anybody. [x] is the middle of the field, [y] its lower edge. */
data class ElementsSpot(val element: ElementsElement?, val x: Double, val y: Double)

/** What somebody or a box can work. */
sealed interface ElementsSwitch {
    val id: String
}

/** Works while somebody or a box stands on it, and [stays] milliseconds longer. */
data class ElementsButton(override val id: String, val x: Double, val y: Double, val width: Double, val stays: Long) : ElementsSwitch

/** Whoever walks past it to the right turns it on, to the left turns it off. */
data class ElementsLever(override val id: String, val x: Double, val y: Double, val isOnAtStart: Boolean) : ElementsSwitch

/** What a mover or a fan waits for. Without [switchIds] it always works. */
data class ElementsTrigger(val switchIds: List<String>, val needsAll: Boolean, val isReversed: Boolean) {
    val isAlwaysOn: Boolean get() = switchIds.isEmpty()

    fun isOn(activeSwitchIds: Set<String>): Boolean {
        val isActive = if (needsAll) switchIds.all { it in activeSwitchIds } else switchIds.any { it in activeSwitchIds }
        return isAlwaysOn || isActive != isReversed
    }
}

enum class ElementsMoverLook { LIFT, WALL }

/**
 * A solid block that slides from [x], [y] (its upper left corner) by [wayX], [wayY] while its [trigger] is on and back
 * when it is off. One that is always on goes back and forth. [speed] in fields per second; [color] is shared with its switches.
 */
data class ElementsMover(
    val id: String,
    val look: ElementsMoverLook,
    val x: Double,
    val y: Double,
    val width: Double,
    val height: Double,
    val wayX: Double,
    val wayY: Double,
    val speed: Double,
    val trigger: ElementsTrigger,
    val color: Int,
)

/** Blows everybody and every box in its area upwards. */
data class ElementsFan(
    val id: String,
    val x: Double,
    val y: Double,
    val width: Double,
    val height: Double,
    val trigger: ElementsTrigger,
    val color: Int,
)

/** [x] is its middle, [y] its lower edge. */
data class ElementsBoxStart(val id: String, val x: Double, val y: Double)

/** Which field is what in the rows of a level. */
private object ElementsSigns {
    const val EMPTY = '.'
    const val WALL = '#'
    const val PLANK = '='
    const val SLOPE_UP_RIGHT = '/'
    const val SLOPE_UP_LEFT = '\\'
    const val STARTS = "1234"
    const val DOORS = "FWEL"
    const val GEMS = "abcd"
    const val WHITE_GEM = '*'
}

/**
 * One level: [rows] are the grid, everything that moves or switches is on top of it.
 *
 * The grid: `#` wall, `=` a thin plank at the top of its field, `.` nothing, `/` and `\` slopes (the high side has to be next to a wall, and a wall below),
 * `f w e l s` pools in the floor (lava, water, thorns, current, slime; at least two fields wide), `1 2 3 4` starts,
 * `F W E L` doors and `a b c d` gems of fire, water, earth and lightning, `*` a gem for anybody.
 */
class ElementsLevel(
    val rows: List<String>,
    val switches: List<ElementsSwitch>,
    val movers: List<ElementsMover>,
    val fans: List<ElementsFan>,
    val boxes: List<ElementsBoxStart>,
) {
    val columns: Int = rows.first().length
    val rowCount: Int = rows.size

    val starts: List<ElementsSpot> = spots(ElementsSigns.STARTS)
    val doors: List<ElementsSpot> = spots(ElementsSigns.DOORS)

    /** A gem's place in the list is its id. */
    val gems: List<ElementsSpot> = spots(ElementsSigns.GEMS + ElementsSigns.WHITE_GEM)

    /** Who is needed here. */
    val elements: List<ElementsElement> = starts.mapNotNull { it.element }.sorted()

    val buttons: List<ElementsButton> = switches.filterIsInstance<ElementsButton>()
    val levers: List<ElementsLever> = switches.filterIsInstance<ElementsLever>()

    /** Asked for in every step, so nothing is searched then. */
    private val pools: List<ElementsPool?> = rows.flatMap { row -> row.map { sign -> ElementsPool.entries.find { it.sign == sign } } }

    private fun isInside(column: Int, row: Int): Boolean = row in 0 until rowCount && column in 0 until columns

    /** Everything outside of the grid is wall. */
    private fun signAt(column: Int, row: Int): Char = if (isInside(column, row)) rows[row][column] else ElementsSigns.WALL

    fun poolAt(column: Int, row: Int): ElementsPool? = if (isInside(column, row)) pools[row * columns + column] else null

    /** Pools carry too, their surface is a bit lower than the floor beside them. */
    fun isSolid(column: Int, row: Int): Boolean = signAt(column, row).let { it == ElementsSigns.WALL || it == ElementsSigns.PLANK } || poolAt(column, row) != null

    /** The upper edge of a solid field. */
    fun topOf(column: Int, row: Int): Double = if (poolAt(column, row) == null) row.toDouble() else row + POOL_DEPTH

    /** The lower edge of a solid field. */
    fun bottomOf(column: Int, row: Int): Double = if (signAt(column, row) == ElementsSigns.PLANK) row + PLANK_HEIGHT else row + 1.0

    fun isSlope(column: Int, row: Int): Boolean = signAt(column, row).let { it == ElementsSigns.SLOPE_UP_RIGHT || it == ElementsSigns.SLOPE_UP_LEFT }

    /** 1 when the slope there goes down to the right, -1 when it goes down to the left, 0 without a slope. */
    fun downhillAt(column: Int, row: Int): Int = when (signAt(column, row)) {
        ElementsSigns.SLOPE_UP_RIGHT -> -1
        ElementsSigns.SLOPE_UP_LEFT -> 1
        else -> 0
    }

    /** The surface of the slope in this field at [x]. */
    fun slopeTop(column: Int, row: Int, x: Double): Double {
        val share = (x - column).coerceIn(0.0, 1.0)
        return if (signAt(column, row) == ElementsSigns.SLOPE_UP_RIGHT) row + 1 - share else row + share
    }

    private fun spots(signs: String): List<ElementsSpot> = rows.flatMapIndexed { row, text ->
        text.mapIndexedNotNull { column, sign ->
            val index = signs.indexOf(sign)
            if (index < 0) null else ElementsSpot(ElementsElement.entries.getOrNull(index), column + 0.5, row + 1.0)
        }
    }

    /** What is wrong with this level, empty when it can be used. */
    fun mistakes(): List<String> = buildList {
        if (rows.any { it.length != columns }) add("Rows of different lengths")
        if (elements.size !in 2..4 || elements.distinct() != elements) add("Needs one start for each of 2 to 4 elements")
        if (doors.mapNotNull { it.element }.sorted() != elements) add("Needs one door for each element")
        if (gems.any { it.element != null && it.element !in elements }) add("A gem nobody can take")
        addAll(gridMistakes())
        addAll(machineMistakes())
    }

    private fun gridMistakes(): List<String> = buildList {
        for (row in 0 until rowCount) for (column in 0 until columns) {
            val sign = signAt(column, row)
            val place = "column $column, row $row"
            if (sign !in KNOWN_SIGNS) add("Unknown sign $sign at $place")
            if (poolAt(column, row) != null && poolAt(column - 1, row) != poolAt(column, row) && poolAt(column + 1, row) != poolAt(column, row)) add("Pool too narrow at $place")
            val downhill = downhillAt(column, row)
            if (downhill != 0 && !(isSolid(column, row + 1) && isSolid(column - downhill, row))) add("Slope without a wall at $place")
        }
    }

    private fun machineMistakes(): List<String> = buildList {
        val ids = switches.map { it.id } + movers.map { it.id } + fans.map { it.id } + boxes.map { it.id }
        if (ids.distinct() != ids) add("Two machines with the same id")
        val triggers = movers.map { it.id to it.trigger } + fans.map { it.id to it.trigger }
        triggers.forEach { (id, trigger) -> trigger.switchIds.filter { wanted -> switches.none { it.id == wanted } }.forEach { add("$id waits for $it, which is not there") } }
        switches.filter { switch -> triggers.none { switch.id in it.second.switchIds } }.forEach { add("${it.id} switches nothing") }
        movers.filter { it.speed <= 0 || it.wayX == 0.0 && it.wayY == 0.0 }.forEach { add("${it.id} can't move") }
    }

    companion object {
        /** So deep the surface of a pool lies below the floor. */
        const val POOL_DEPTH = 0.25

        const val PLANK_HEIGHT = 0.4

        private val KNOWN_SIGNS = ElementsPool.entries.map { it.sign }.joinToString("") + ElementsSigns.EMPTY + ElementsSigns.WALL + ElementsSigns.PLANK +
            ElementsSigns.SLOPE_UP_RIGHT + ElementsSigns.SLOPE_UP_LEFT + ElementsSigns.STARTS + ElementsSigns.DOORS + ElementsSigns.GEMS + ElementsSigns.WHITE_GEM

        /**
         * [machines]: one line each, a kind, an id and its values, in any order:
         * ```
         * button b1 x=12 y=17 width=2 stays=3000     x is the left edge, y the floor it lies on; stays in milliseconds
         * lever  h1 x=5.5 y=9 on=true                x is the middle, y the floor
         * lift   l1 x=10 y=12 width=4 height=0.5 wayX=0 wayY=-6 speed=3 by=b1,h1 needs=all reversed=true color=2
         * wall   w1 (as a lift)
         * fan    f1 x=4 y=6 width=3 height=10 by=b2 color=1
         * box    k1 x=20.5 y=17                      x is the middle, y the floor it stands on
         * ```
         */
        fun of(rows: List<String>, machines: List<String>): ElementsLevel {
            val lines = machines.filter { it.isNotBlank() }.map(::MachineLine)
            return ElementsLevel(
                rows = rows,
                switches = lines.mapNotNull { it.toSwitch() },
                movers = lines.mapNotNull { it.toMover() },
                fans = lines.filter { it.kind == "fan" }.map { it.toFan() },
                boxes = lines.filter { it.kind == "box" }.map { ElementsBoxStart(it.id, it.number("x"), it.number("y")) },
            )
        }
    }
}

private class MachineLine(line: String) {
    private val words = line.trim().split(' ').filter { it.isNotEmpty() }
    private val values = words.drop(2).associate { it.substringBefore('=') to it.substringAfter('=') }

    val kind: String = words[0]
    val id: String = words[1]

    fun number(name: String, default: Double? = null): Double =
        values[name]?.toDouble() ?: requireNotNull(default) { "$kind $id has no $name" }

    private fun flag(name: String): Boolean = values[name] == "true"

    private val color: Int get() = number("color", default = 0.0).toInt()

    private fun trigger() = ElementsTrigger(
        switchIds = values["by"]?.split(',').orEmpty(),
        needsAll = values["needs"] == "all",
        isReversed = flag("reversed"),
    )

    fun toSwitch(): ElementsSwitch? = when (kind) {
        "button" -> ElementsButton(id, number("x"), number("y"), width = number("width", default = 1.0), stays = number("stays", default = 0.0).toLong())
        "lever" -> ElementsLever(id, number("x"), number("y"), isOnAtStart = flag("on"))
        else -> null
    }

    fun toMover(): ElementsMover? {
        val look = when (kind) {
            "lift" -> ElementsMoverLook.LIFT
            "wall" -> ElementsMoverLook.WALL
            else -> return null
        }
        return ElementsMover(
            id = id,
            look = look,
            x = number("x"),
            y = number("y"),
            width = number("width"),
            height = number("height"),
            wayX = number("wayX", default = 0.0),
            wayY = number("wayY", default = 0.0),
            speed = number("speed", default = 3.0),
            trigger = trigger(),
            color = color,
        )
    }

    fun toFan() = ElementsFan(id, number("x"), number("y"), number("width"), number("height"), trigger(), color)
}
