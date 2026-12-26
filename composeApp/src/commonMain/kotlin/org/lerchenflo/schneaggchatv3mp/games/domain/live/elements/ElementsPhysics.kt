package org.lerchenflo.schneaggchatv3mp.games.domain.live.elements

import kotlin.math.abs
import kotlin.math.floor

// This file, ElementsLevel.kt and ElementsMachines.kt are the same in the app and on the server, see there.

const val ELEMENTS_STEPS_PER_SECOND = 120
const val ELEMENTS_STEP_MILLIS = 1000.0 / ELEMENTS_STEPS_PER_SECOND
private const val STEP = 1.0 / ELEMENTS_STEPS_PER_SECOND

const val FIGURE_WIDTH = 0.9
const val FIGURE_HEIGHT = 1.5
const val BOX_SIZE = 1.4

/** All speeds in fields per second. */
const val WALK_SPEED = 7.0
const val PUSH_SPEED = 3.5
private const val GROUND_GRIP = 70.0
private const val AIR_GRIP = 45.0

/** A jump gets 2.6 fields high and 5 wide: steps of two fields can be climbed, steps of three can't. */
private const val JUMP_SPEED = 14.8
private const val GRAVITY = 42.0
private const val MAX_FALL_SPEED = 18.0

/** Letting go of the button early ends the way up. */
private const val SHORT_JUMP_SPEED = 5.0

/** A jump counts when it was pressed a bit too early or a bit after the edge. */
private const val JUMP_PATIENCE = 0.1

private const val DOWNHILL_BONUS = 1.3
private const val UPHILL_SHARE = 0.8
private const val SLIDE_SPEED = 5.0
private const val SLIDE_GRIP = 14.0

private const val FAN_SPEED = 7.0
private const val FAN_GRIP = 30.0

/** Lower edges are climbed without a jump, also out of a pool. */
private const val STEP_HEIGHT = 0.3
private const val SLOPE_REACH = 0.6
private const val SINK_PER_STEP = 0.12
private const val SLIP_STEP = 0.05
private const val NEAR = 0.01

/** A block that carries and stops bodies. Remembers where it was before this step. */
class ElementsSolid(val width: Double, val height: Double) {
    var left = 0.0
        private set
    var top = 0.0
        private set
    var lastLeft = 0.0
        private set
    var lastTop = 0.0
        private set

    val right: Double get() = left + width
    val bottom: Double get() = top + height
    val shiftX: Double get() = left - lastLeft

    fun moveTo(left: Double, top: Double) {
        lastLeft = this.left
        lastTop = this.top
        this.left = left
        this.top = top
    }

    /** Without having moved. */
    fun placeAt(left: Double, top: Double) {
        moveTo(left, top)
        moveTo(left, top)
    }
}

/** What a body can meet. */
interface ElementsSurroundings {
    val level: ElementsLevel
    val solids: List<ElementsSolid>

    fun isBlownAt(x: Double, y: Double): Boolean
}

/** Something that falls, stands and is stopped by walls. [x] is its middle, [y] its lower edge. */
class ElementsBody(
    val width: Double,
    val height: Double,
    private val climbsSlopes: Boolean,
    /** Its own block, when it is one for the others. */
    private val ownSolid: ElementsSolid? = null,
) {
    var x = 0.0
        private set
    var y = 0.0
        private set
    var speedX = 0.0
    var speedY = 0.0
    var isGrounded = false
        private set

    /** Downhill direction of the slope it stands on, else 0. */
    var downhill = 0
        private set

    /** The block it stands on. */
    var support: ElementsSolid? = null
        private set

    /** The block that stopped it sideways in this step. */
    var stoppedBy: ElementsSolid? = null
        private set

    private val halfWidth = width / 2
    private var isOnSlope = false

    fun placeAt(x: Double, y: Double) {
        this.x = x
        this.y = y
        speedX = 0.0
        speedY = 0.0
        leaveGround()
    }

    fun leaveGround() {
        isGrounded = false
        isOnSlope = false
        downhill = 0
        support = null
    }

    fun step(surroundings: ElementsSurroundings) {
        stoppedBy = null
        ride(surroundings)
        giveWay(surroundings)
        pull(surroundings)
        moveSideways(surroundings, speedX * STEP)
        if (!followSlope(surroundings.level)) moveUpOrDown(surroundings)
    }

    private fun ride(surroundings: ElementsSurroundings) {
        val carrier = support ?: return
        moveSideways(surroundings, carrier.shiftX)
        stoppedBy = null
        when {
            carrier.top == y -> return
            isFree(surroundings, x, carrier.top, carrier) -> y = carrier.top
            carrier.top < y -> slipFromCeiling(surroundings, carrier)
            // With one foot already on the floor beside a lift that goes down
            else -> leaveGround()
        }
    }

    /** A lift takes the body up to a ceiling: past its edge when that is near, else the lift goes on alone. */
    private fun slipFromCeiling(surroundings: ElementsSurroundings, carrier: ElementsSolid) {
        var way = SLIP_STEP
        while (way <= width + SLIP_STEP) {
            val side = if (isFree(surroundings, x - way, carrier.top, carrier)) -way else way
            if (side < 0 || isFree(surroundings, x + way, carrier.top, carrier)) {
                x += side
                y = carrier.top
                return
            }
            way += SLIP_STEP
        }
        leaveGround()
    }

    private fun pull(surroundings: ElementsSurroundings) {
        speedY = if (surroundings.isBlownAt(x, y - height / 2)) {
            maxOf(speedY - FAN_GRIP * STEP, -FAN_SPEED)
        } else {
            minOf(speedY + GRAVITY * STEP, MAX_FALL_SPEED)
        }
    }

    // ── Blocks that move into the body ──

    private fun giveWay(surroundings: ElementsSurroundings) {
        for (index in surroundings.solids.indices) {
            val solid = surroundings.solids[index]
            if (solid !== ownSolid && solid !== support && overlaps(solid, x, y)) giveWayTo(solid, surroundings)
        }
    }

    private fun giveWayTo(solid: ElementsSolid, surroundings: ElementsSurroundings) {
        if (y <= solid.lastTop + NEAR && isFree(surroundings, x, solid.top, solid)) {
            // Who has just jumped off a lift that goes up has to get away from it
            val isLeaving = speedY * STEP < solid.top - solid.lastTop
            if (isLeaving) y = solid.top else standOn(solid.top, solid)
            return
        }
        val isPressedDown = y - height >= solid.lastTop + solid.height - NEAR
        val below = solid.bottom + height
        if (isPressedDown && isFree(surroundings, x, below, solid)) {
            y = below
            speedY = maxOf(speedY, 0.0)
            return
        }
        // Nobody gets crushed: out to the nearer side that is free
        val toLeft = solid.left - halfWidth
        val toRight = solid.right + halfWidth
        val (near, far) = if (x - toLeft < toRight - x) toLeft to toRight else toRight to toLeft
        when {
            isFree(surroundings, near, y, solid) -> x = near
            isFree(surroundings, far, y, solid) -> x = far
        }
    }

    private fun overlaps(solid: ElementsSolid, x: Double, y: Double): Boolean =
        x + halfWidth > solid.left + NEAR && x - halfWidth < solid.right - NEAR && y > solid.top + NEAR && y - height < solid.bottom - NEAR

    private fun isFree(surroundings: ElementsSurroundings, x: Double, y: Double, except: ElementsSolid?): Boolean {
        val level = surroundings.level
        for (row in fieldOf(y - height + NEAR)..fieldOf(y - NEAR)) for (column in fieldOf(x - halfWidth + NEAR)..fieldOf(x + halfWidth - NEAR)) {
            if (isInTheWay(level, column, row, y)) return false
        }
        for (index in surroundings.solids.indices) {
            val solid = surroundings.solids[index]
            if (solid !== except && solid !== ownSolid && overlaps(solid, x, y)) return false
        }
        return true
    }

    // ── Sideways ──

    private fun moveSideways(surroundings: ElementsSurroundings, way: Double) {
        if (way == 0.0) return
        val target = x + way
        val wall = wallOnTheWay(surroundings.level, way)
        val block = blockOnTheWay(surroundings, way)
        val wallEdge = wall?.let { if (way > 0) it.toDouble() else it + 1.0 }
        val blockEdge = block?.let { if (way > 0) it.left else it.right }
        val edge = when {
            wallEdge == null -> blockEdge
            blockEdge == null -> wallEdge
            way > 0 -> minOf(wallEdge, blockEdge)
            else -> maxOf(wallEdge, blockEdge)
        }
        if (edge == null) {
            x = target
            return
        }
        if (edge == blockEdge) stoppedBy = block
        x = if (way > 0) edge - halfWidth else edge + halfWidth
        speedX = 0.0
    }

    /** The column of a wall that stops the body; one it can step onto doesn't, then it stands on it already. */
    private fun wallOnTheWay(level: ElementsLevel, way: Double): Int? {
        val frontBefore = if (way > 0) x + halfWidth else x - halfWidth
        val column = if (way > 0) fieldOf(frontBefore + way - NEAR) else fieldOf(frontBefore + way + NEAR)
        val isEntered = if (way > 0) frontBefore <= column + NEAR else frontBefore >= column + 1 - NEAR
        if (!isEntered) return null
        for (row in fieldOf(y - height + NEAR)..fieldOf(y - NEAR)) {
            if (!isInTheWay(level, column, row, y)) continue
            val top = level.topOf(column, row)
            val isPassed = isOnSlope && top >= y - SLOPE_REACH
            if (!isPassed && !stepsOnto(level, top, column)) return column
        }
        return null
    }

    private fun stepsOnto(level: ElementsLevel, top: Double, column: Int): Boolean {
        val canStep = top >= y - STEP_HEIGHT && speedY >= 0
        if (!canStep) return false
        for (row in fieldOf(top - height + NEAR) until fieldOf(top + NEAR)) if (isInTheWay(level, column, row, top)) return false
        y = top
        return true
    }

    private fun blockOnTheWay(surroundings: ElementsSurroundings, way: Double): ElementsSolid? {
        for (index in surroundings.solids.indices) {
            val solid = surroundings.solids[index]
            if (solid === ownSolid || solid === support || solid.top >= y - NEAR || solid.bottom <= y - height + NEAR) continue
            val isEntered = if (way > 0) {
                x + halfWidth <= solid.left + NEAR && x + halfWidth + way > solid.left
            } else {
                x - halfWidth >= solid.right - NEAR && x - halfWidth + way < solid.right
            }
            if (!isEntered) continue
            val isLowStep = solid.top >= y - STEP_HEIGHT && speedY >= 0 && isFree(surroundings, x, solid.top, solid)
            if (!isLowStep) return solid
            y = solid.top
        }
        return null
    }

    // ── Slopes ──

    /** Keeps whoever walks on a slope on it, also over its upper and lower end. */
    private fun followSlope(level: ElementsLevel): Boolean {
        if (!climbsSlopes || !isGrounded || speedY < 0 || support != null) return false
        val column = fieldOf(x)
        val row = (fieldOf(y - SLOPE_REACH)..fieldOf(y + SLOPE_REACH)).firstOrNull { level.isSlope(column, it) || level.isSolid(column, it) } ?: return stopFollowing()
        val isSlope = level.isSlope(column, row)
        val surface = if (isSlope) level.slopeTop(column, row, x) else level.topOf(column, row)
        val difference = surface - y
        val isStillSinking = isOnSlope && difference > NEAR
        if (abs(difference) > SLOPE_REACH || !isSlope && !isOnSlope) return stopFollowing()
        y += minOf(difference, SINK_PER_STEP)
        speedY = 0.0
        isOnSlope = isSlope || isStillSinking
        downhill = level.downhillAt(column, row)
        return true
    }

    private fun stopFollowing(): Boolean {
        isOnSlope = false
        downhill = 0
        return false
    }

    // ── Up and down ──

    private fun moveUpOrDown(surroundings: ElementsSurroundings) {
        val target = y + speedY * STEP
        if (speedY < 0) rise(surroundings, target) else fall(surroundings, target)
    }

    private fun rise(surroundings: ElementsSurroundings, target: Double) {
        leaveGround()
        val head = y - height
        var ceiling = Double.NEGATIVE_INFINITY
        val level = surroundings.level
        for (row in fieldOf(target - height)..fieldOf(head)) for (column in fieldOf(x - halfWidth + NEAR)..fieldOf(x + halfWidth - NEAR)) {
            if (isWall(level, column, row) && head >= level.bottomOf(column, row) - NEAR) ceiling = maxOf(ceiling, level.bottomOf(column, row))
        }
        for (index in surroundings.solids.indices) {
            val solid = surroundings.solids[index]
            if (solid !== ownSolid && isAbove(solid) && head >= solid.bottom - NEAR && target - height < solid.bottom) ceiling = maxOf(ceiling, solid.bottom)
        }
        if (target - height < ceiling) {
            y = ceiling + height
            speedY = 0.0
        } else {
            y = target
        }
    }

    private fun fall(surroundings: ElementsSurroundings, target: Double) {
        val level = surroundings.level
        var floor = Double.POSITIVE_INFINITY
        var carrier: ElementsSolid? = null
        for (row in fieldOf(y - NEAR)..fieldOf(target)) for (column in fieldOf(x - halfWidth + NEAR)..fieldOf(x + halfWidth - NEAR)) {
            if (isWall(level, column, row) && y <= level.topOf(column, row) + NEAR) floor = minOf(floor, level.topOf(column, row))
        }
        val slope = slopeUnderMiddle(level, target)
        floor = minOf(floor, slope)
        for (index in surroundings.solids.indices) {
            val solid = surroundings.solids[index]
            if (solid === ownSolid || !isAbove(solid) || y > solid.top + NEAR || solid.top > floor) continue
            floor = solid.top
            carrier = solid
        }
        if (target < floor) {
            leaveGround()
            y = target
            return
        }
        standOn(floor, carrier)
        isOnSlope = floor == slope
    }

    private fun slopeUnderMiddle(level: ElementsLevel, target: Double): Double {
        if (!climbsSlopes) return Double.POSITIVE_INFINITY
        val column = fieldOf(x)
        for (row in fieldOf(y - STEP_HEIGHT)..fieldOf(target)) {
            if (!level.isSlope(column, row)) continue
            val surface = level.slopeTop(column, row, x)
            if (y <= surface + STEP_HEIGHT && target >= surface) return surface
        }
        return Double.POSITIVE_INFINITY
    }

    private fun isAbove(solid: ElementsSolid): Boolean = x + halfWidth > solid.left + NEAR && x - halfWidth < solid.right - NEAR

    private fun standOn(floor: Double, carrier: ElementsSolid?) {
        y = floor
        speedY = 0.0
        isGrounded = true
        isOnSlope = false
        downhill = 0
        support = carrier
    }

    /** Somebody who can't climb slopes is stopped by them. */
    private fun isWall(level: ElementsLevel, column: Int, row: Int): Boolean = level.isSolid(column, row) || !climbsSlopes && level.isSlope(column, row)

    /** For a body that stands at [y]. */
    private fun isInTheWay(level: ElementsLevel, column: Int, row: Int, y: Double): Boolean =
        isWall(level, column, row) && level.topOf(column, row) < y - NEAR && level.bottomOf(column, row) > y - height + NEAR

    /** What it stands in; only when no part of it is on dry ground. */
    fun poolUnder(level: ElementsLevel): ElementsPool? {
        if (!isGrounded || support != null) return null
        val row = fieldOf(y + NEAR)
        return level.poolAt(fieldOf(x), row)?.takeIf { y > row + NEAR }
    }
}

/** What the player wants: [direction] -1, 0 or 1. */
data class ElementsInput(val direction: Int = 0, val isJumpPressed: Boolean = false)

/** A figure that is moved on this device. */
class ElementsFigure(val element: ElementsElement) {
    val body = ElementsBody(FIGURE_WIDTH, FIGURE_HEIGHT, climbsSlopes = true)

    private var wasJumpPressed = false
    private var isJumping = false
    private var sinceJumpWish = Double.MAX_VALUE
    private var sinceGround = Double.MAX_VALUE

    fun placeAt(x: Double, y: Double) {
        body.placeAt(x, y)
        isJumping = false
        sinceJumpWish = Double.MAX_VALUE
        sinceGround = Double.MAX_VALUE
    }

    /** One step of [ELEMENTS_STEP_MILLIS], after the world made its own. */
    fun step(world: ElementsWorld, input: ElementsInput) {
        sinceJumpWish = if (input.isJumpPressed && !wasJumpPressed) 0.0 else sinceJumpWish + STEP
        sinceGround = if (body.isGrounded) 0.0 else sinceGround + STEP
        wasJumpPressed = input.isJumpPressed
        walk(input.direction)
        jump(input.isJumpPressed)
        body.step(world)
        if (body.isGrounded) isJumping = false
        push(world, input.direction)
    }

    /** Deadly for this figure. */
    fun deadlyPool(level: ElementsLevel): ElementsPool? = body.poolUnder(level)?.takeIf { it.harmlessFor != element }

    private fun walk(direction: Int) {
        val downhill = body.downhill
        val isSliding = direction == 0 && downhill != 0
        val wanted = when {
            isSliding -> downhill * SLIDE_SPEED
            downhill == 0 -> direction * WALK_SPEED
            direction == downhill -> direction * WALK_SPEED * DOWNHILL_BONUS
            else -> direction * WALK_SPEED * UPHILL_SHARE
        }
        val grip = if (isSliding) SLIDE_GRIP else if (body.isGrounded) GROUND_GRIP else AIR_GRIP
        body.speedX += (wanted - body.speedX).coerceIn(-grip * STEP, grip * STEP)
    }

    private fun jump(isPressed: Boolean) {
        if (sinceJumpWish <= JUMP_PATIENCE && sinceGround <= JUMP_PATIENCE && !isJumping) {
            body.leaveGround()
            body.speedY = -JUMP_SPEED
            isJumping = true
            sinceJumpWish = Double.MAX_VALUE
        }
        if (isJumping && !isPressed) body.speedY = maxOf(body.speedY, -SHORT_JUMP_SPEED)
    }

    private fun push(world: ElementsWorld, direction: Int) {
        val box = body.stoppedBy?.let(world::boxOf) ?: return
        if (direction == 0 || !body.isGrounded) return
        box.push(direction)
        body.speedX = direction * PUSH_SPEED
    }
}

private fun fieldOf(place: Double): Int = floor(place).toInt()
