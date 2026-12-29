package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Triangles with a color per corner, ready to be uploaded once. The colors' alpha is how much a corner glows. */
internal class MeshShape(
    val positions: FloatArray,
    val normals: FloatArray,
    val colors: ByteArray,
    val indices: IntArray,
) {
    val cornerCount get() = positions.size / 3

    fun cornersWith(finish: Finish): List<Point3> {
        val mark = finish.mark.toColorByte()
        return (0 until cornerCount).filter { colors[it * 4 + 3] == mark }.map { Point3(positions[it * 3], positions[it * 3 + 1], positions[it * 3 + 2]) }
    }
}

/** Puts a figure together out of simple solids. */
internal class MeshBuilder {
    private var positions = FloatArray(START_CORNERS * 3)
    private var normals = FloatArray(START_CORNERS * 3)
    private var colors = ByteArray(START_CORNERS * 4)
    private var indices = IntArray(START_CORNERS * 3)
    private var cornerCount = 0
    private var indexCount = 0

    fun build() = MeshShape(
        positions = positions.copyOf(cornerCount * 3),
        normals = normals.copyOf(cornerCount * 3),
        colors = colors.copyOf(cornerCount * 4),
        indices = indices.copyOf(indexCount),
    )

    /** Whatever [draw] draws around zero stands [at] a place in the end, [turn]ed around y in radians. */
    fun standing(at: Point3, turn: Float = 0f, size: Float = 1f, draw: MeshBuilder.() -> Unit) {
        val first = cornerCount
        draw()
        val along = cos(turn)
        val aside = sin(turn)
        for (corner in first until cornerCount) {
            val place = positions.read(corner)
            positions.write(corner, at + Point3(place.x * along + place.z * aside, place.y, place.z * along - place.x * aside) * size)
            val normal = normals.read(corner)
            normals.write(corner, Point3(normal.x * along + normal.z * aside, normal.y, normal.z * along - normal.x * aside))
        }
    }

    /** Corners counterclockwise, seen from the front. */
    fun quad(a: Point3, b: Point3, c: Point3, d: Point3, color: Color, glow: Float = 0f) {
        val normal = (b - a).cross(c - a).normalized()
        val first = corner(a, normal, color, glow)
        corner(b, normal, color, glow)
        corner(c, normal, color, glow)
        corner(d, normal, color, glow)
        triangle(first, first + 1, first + 2)
        triangle(first, first + 2, first + 3)
    }

    /** A box standing on y = [base].y with [base] in the middle of its bottom. The top can be smaller than the bottom. */
    fun box(
        base: Point3,
        width: Float,
        height: Float,
        depth: Float,
        color: Color,
        topColor: Color = color,
        glow: Float = 0f,
        topShare: Float = 1f,
    ) {
        val bottom = ring(base, width / 2, depth / 2)
        val top = ring(base + Point3(0f, height, 0f), width / 2 * topShare, depth / 2 * topShare)
        for (side in 0 until 4) {
            val next = (side + 1) % 4
            quad(bottom[side], bottom[next], top[next], top[side], color, glow)
        }
        quad(top[0], top[1], top[2], top[3], topColor, glow)
        quad(bottom[3], bottom[2], bottom[1], bottom[0], color, glow)
    }

    /** From [from] to [to], round, with an own radius at each end: a cylinder, a cone or something between. */
    fun tube(
        from: Point3,
        to: Point3,
        fromRadius: Float,
        toRadius: Float,
        color: Color,
        sides: Int = 10,
        glow: Float = 0f,
    ) {
        val axis = (to - from).normalized()
        val across = axis.cross(if (axis.x * axis.x < 0.5f) Point3(1f, 0f, 0f) else Point3.Up).normalized()
        val along = axis.cross(across)
        val rim = List(sides) { side ->
            val angle = side * 2 * PI.toFloat() / sides
            across * cos(angle) + along * sin(angle)
        }
        val first = cornerCount
        rim.forEach { out ->
            corner(from + out * fromRadius, out, color, glow)
            corner(to + out * toRadius, out, color, glow)
        }
        for (side in 0 until sides) {
            val here = first + side * 2
            val next = first + (side + 1) % sides * 2
            triangle(here, next, next + 1)
            triangle(here, next + 1, here + 1)
        }
        if (fromRadius > 0f) cap(from, rim.reversed().map { from + it * fromRadius }, axis * -1f, color, glow)
        if (toRadius > 0f) cap(to, rim.map { to + it * toRadius }, axis, color, glow)
    }

    /**
     * A smooth skin over a grid of points. Seen from the front [at] goes from left to right with the column and upwards
     * with the row. [isClosed]: the last column meets the first one again. [isLeftOut]: there is a hole between this corner and the next column and row.
     * Keywords: skin, grid, surface, smooth, mesh, ground, hole
     */
    fun skin(
        columns: Int,
        rows: Int,
        isClosed: Boolean = false,
        glow: Float = 0f,
        isLeftOut: (column: Int, row: Int) -> Boolean = { _, _ -> false },
        color: (Point3) -> Color,
        at: (column: Int, row: Int) -> Point3,
    ) {
        val points = List(rows) { row -> List(columns) { column -> at(column, row) } }
        val normals = List(rows) { Array(columns) { Point3.Zero } }
        val steps = if (isClosed) columns else columns - 1
        for (row in 0 until rows - 1) for (column in 0 until steps) {
            val next = (column + 1) % columns
            val across = points[row + 1][next] - points[row][column]
            val back = points[row + 1][column] - points[row][next]
            val normal = across.cross(back)
            for ((r, c) in listOf(row to column, row to next, row + 1 to column, row + 1 to next)) normals[r][c] = normals[r][c] + normal
        }
        shareNormals(points.last(), normals.last())
        val first = cornerCount
        for (row in 0 until rows) for (column in 0 until columns) {
            val point = points[row][column]
            corner(point, normals[row][column].normalized(), color(point), glow)
        }
        for (row in 0 until rows - 1) for (column in 0 until steps) {
            if (isLeftOut(column, row)) continue
            val here = first + row * columns + column
            val next = first + row * columns + (column + 1) % columns
            triangle(here, next, next + columns)
            triangle(here, next + columns, here + columns)
        }
    }

    /** Where the last row closes the skin its points meet in pairs, without this there is a seam in the light. */
    private fun shareNormals(row: List<Point3>, normals: Array<Point3>) {
        val own = normals.copyOf()
        row.forEachIndexed { here, point ->
            normals[here] = row.indices.filter { (row[it] - point).length < SAME_PLACE }.fold(Point3.Zero) { sum, there -> sum + own[there] }
        }
    }

    fun ellipsoid(
        center: Point3,
        radius: Point3,
        color: Color,
        rings: Int = 10,
        sides: Int = 14,
        glow: Float = 0f,
    ) {
        val first = cornerCount
        for (ringIndex in 0..rings) {
            val polar = PI.toFloat() * ringIndex / rings
            for (side in 0..sides) {
                val around = 2 * PI.toFloat() * side / sides
                val out = Point3(sin(polar) * cos(around), cos(polar), sin(polar) * sin(around))
                val normal = Point3(out.x / radius.x, out.y / radius.y, out.z / radius.z).normalized()
                corner(center + Point3(out.x * radius.x, out.y * radius.y, out.z * radius.z), normal, color, glow)
            }
        }
        val row = sides + 1
        for (ringIndex in 0 until rings) {
            for (side in 0 until sides) {
                val here = first + ringIndex * row + side
                triangle(here, here + 1, here + row + 1)
                triangle(here, here + row + 1, here + row)
            }
        }
    }

    private fun ring(center: Point3, halfWidth: Float, halfDepth: Float) = listOf(
        center + Point3(-halfWidth, 0f, halfDepth),
        center + Point3(halfWidth, 0f, halfDepth),
        center + Point3(halfWidth, 0f, -halfDepth),
        center + Point3(-halfWidth, 0f, -halfDepth),
    )

    private fun cap(center: Point3, rim: List<Point3>, normal: Point3, color: Color, glow: Float) {
        val middle = corner(center, normal, color, glow)
        rim.forEach { corner(it, normal, color, glow) }
        for (side in rim.indices) triangle(middle, middle + 1 + side, middle + 1 + (side + 1) % rim.size)
    }

    /** For surfaces that know their normals. The number it returns is for [triangle]. */
    fun corner(at: Point3, normal: Point3, color: Color, glow: Float): Int {
        if (cornerCount * 3 == positions.size) growCorners()
        positions.write(cornerCount, at)
        normals.write(cornerCount, normal)
        colors[cornerCount * 4] = color.red.toColorByte()
        colors[cornerCount * 4 + 1] = color.green.toColorByte()
        colors[cornerCount * 4 + 2] = color.blue.toColorByte()
        colors[cornerCount * 4 + 3] = glow.toColorByte()
        return cornerCount++
    }

    /** Counterclockwise, seen from the front. */
    fun triangle(a: Int, b: Int, c: Int) {
        if (indexCount == indices.size) indices = indices.copyOf(indices.size * 2)
        indices[indexCount++] = a
        indices[indexCount++] = b
        indices[indexCount++] = c
    }

    private fun growCorners() {
        positions = positions.copyOf(positions.size * 2)
        normals = normals.copyOf(normals.size * 2)
        colors = colors.copyOf(colors.size * 2)
    }
}

private const val START_CORNERS = 256

/** In meters. */
private const val SAME_PLACE = 0.0005f

private fun FloatArray.read(corner: Int) = Point3(this[corner * 3], this[corner * 3 + 1], this[corner * 3 + 2])

private fun FloatArray.write(corner: Int, point: Point3) {
    this[corner * 3] = point.x
    this[corner * 3 + 1] = point.y
    this[corner * 3 + 2] = point.z
}

internal fun meshShape(build: MeshBuilder.() -> Unit): MeshShape = MeshBuilder().apply(build).build()

private fun Float.toColorByte(): Byte = (coerceIn(0f, 1f) * 255).roundToInt().toByte()

/** The box around the corners as its middle and half its size, with [margin] to every side. */
internal fun MeshShape.bounds(margin: Point3 = Point3.Zero): Pair<Point3, Point3> {
    var low = Point3(positions[0], positions[1], positions[2])
    var high = low
    for (corner in 0 until cornerCount) {
        val x = positions[corner * 3]
        val y = positions[corner * 3 + 1]
        val z = positions[corner * 3 + 2]
        low = Point3(min(low.x, x), min(low.y, y), min(low.z, z))
        high = Point3(max(high.x, x), max(high.y, y), max(high.z, z))
    }
    return (low + high) * 0.5f to (high - low) * 0.5f + margin
}
