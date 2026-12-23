package org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.SaltFarm
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_salt_area_bath
import schneaggchatv3mp.composeapp.generated.resources.live_salt_area_cheese
import schneaggchatv3mp.composeapp.generated.resources.live_salt_area_cows
import schneaggchatv3mp.composeapp.generated.resources.live_salt_area_gnomes
import schneaggchatv3mp.composeapp.generated.resources.live_salt_area_ironing
import schneaggchatv3mp.composeapp.generated.resources.live_salt_area_post
import schneaggchatv3mp.composeapp.generated.resources.live_salt_area_sheep
import schneaggchatv3mp.composeapp.generated.resources.live_salt_area_socks
import schneaggchatv3mp.composeapp.generated.resources.live_salt_area_yard

// The floor of the farm: every area has its own color, pattern, furniture and name

// As a share of a tile
private const val WALL_DEPTH = 0.25f
private const val NAME_HEIGHT = 0.6f

/** Below the sign of the station. */
private const val NAME_DROP = 0.65f

private const val AREA_TINT = 0.45f
private const val PATTERN_STRENGTH = 0.09f
private const val NAME_STRENGTH = 0.7f

private enum class FloorPattern { STRAW, TILES, PLANKS, GRASS }

private fun patternOf(area: Int): FloorPattern = when (area) {
    1 -> FloorPattern.STRAW
    3, 6 -> FloorPattern.GRASS
    4, 5, 7 -> FloorPattern.PLANKS
    else -> FloorPattern.TILES
}

private fun ColorScheme.tintOf(area: Int): Color = when (area) {
    1, 4 -> secondaryContainer
    2, 5, 6 -> tertiaryContainer
    3, 7, 8 -> primaryContainer
    else -> surfaceContainerLow
}

internal fun ColorScheme.saltFloor(area: Int): Color = lerp(surfaceContainerLow, tintOf(area), AREA_TINT)

internal fun saltAreaTitle(area: Int): StringResource = when (area) {
    1 -> Res.string.live_salt_area_cows
    2 -> Res.string.live_salt_area_cheese
    3 -> Res.string.live_salt_area_sheep
    4 -> Res.string.live_salt_area_ironing
    5 -> Res.string.live_salt_area_socks
    6 -> Res.string.live_salt_area_gnomes
    7 -> Res.string.live_salt_area_post
    8 -> Res.string.live_salt_area_bath
    else -> Res.string.live_salt_area_yard
}

internal fun DrawScope.drawSaltFarm(farm: SaltFarm, tile: Float, colors: ColorScheme) {
    farm.areas.forEach { (number, area) -> drawFloorTile(farm.columnOf(number), farm.rowOf(number), tile, area, colors) }
    val walls = farm.walls.map { Offset(farm.columnOf(it) * tile, farm.rowOf(it) * tile) }
    // A hair bigger, else the floor shines through between them
    val wall = Size(tile + 1f, tile + 1f)
    // They stand up a little: their front is darker
    walls.forEach { drawRect(colors.outline, it + Offset(0f, tile * WALL_DEPTH), wall) }
    walls.forEach { drawRect(colors.outlineVariant, it, wall) }
    farm.furniture.forEach { piece ->
        val area = farm.areaAround(piece)
        piece.forEach { drawFurniture(Offset(farm.columnOf(it) * tile, farm.rowOf(it) * tile), tile, area, colors) }
    }
}

/** [names]: area to its name, written below its station and never over a wall. */
internal fun DrawScope.drawAreaNames(farm: SaltFarm, names: Map<Int, String>, tile: Float, textMeasurer: TextMeasurer, colors: ColorScheme) {
    val tilesOfAreas = farm.areas.entries.groupBy({ it.value }, { it.key })
    farm.middles.forEach { (area, middle) ->
        val columns = tilesOfAreas[area].orEmpty().filter { farm.rowOf(it) == farm.rowOf(middle) + 1 }.map(farm::columnOf)
        if (columns.isEmpty()) return@forEach
        val style = TextStyle(color = lerp(colors.saltFloor(area), colors.onSurface, NAME_STRENGTH), fontSize = (tile * NAME_HEIGHT).toSp())
        val text = textMeasurer.measure(names[area].orEmpty(), style, maxLines = 1)
        val left = columns.min() * tile
        val right = (columns.max() + 1) * tile - text.size.width
        val centered = (farm.columnOf(middle) + 0.5f) * tile - text.size.width / 2
        drawText(text, topLeft = Offset(centered.coerceIn(left, maxOf(left, right)), (farm.rowOf(middle) + 0.5f + NAME_DROP) * tile))
    }
}

private fun SaltFarm.columnOf(tile: Int) = tile % map.columns

private fun SaltFarm.rowOf(tile: Int) = tile / map.columns

private fun DrawScope.drawFloorTile(column: Int, row: Int, tile: Float, area: Int, colors: ColorScheme) {
    val floor = colors.saltFloor(area)
    val mark = lerp(floor, colors.onSurface, PATTERN_STRENGTH)
    val corner = Offset(column * tile, row * tile)
    val thin = tile * 0.05f
    fun line(fromX: Float, fromY: Float, toX: Float, toY: Float) =
        drawLine(mark, corner + Offset(fromX, fromY) * tile, corner + Offset(toX, toY) * tile, thin)
    drawRect(floor, corner, Size(tile + 1f, tile + 1f))
    when (patternOf(area)) {
        FloorPattern.TILES -> if ((column + row) % 2 == 0) drawRect(mark, corner, Size(tile, tile))
        FloorPattern.PLANKS -> {
            line(0f, 0.5f, 1f, 0.5f)
            line(0f, 1f, 1f, 1f)
            // The joints of every second row are somewhere else
            val joint = if (row % 2 == 0) 0.2f else 0.7f
            if (column % 3 == 0) line(joint, 0f, joint, 0.5f) else if (column % 3 == 1) line(joint, 0.5f, joint, 1f)
        }
        FloorPattern.STRAW -> {
            line(0.15f, 0.3f, 0.45f, 0.2f)
            line(0.55f, 0.8f, 0.8f, 0.6f)
            if ((column + row) % 2 == 0) line(0.2f, 0.65f, 0.35f, 0.85f)
        }
        FloorPattern.GRASS -> if ((column * 7 + row * 5) % 3 != 0) {
            line(0.4f, 0.7f, 0.3f, 0.45f)
            line(0.5f, 0.7f, 0.5f, 0.35f)
            line(0.6f, 0.7f, 0.7f, 0.45f)
        }
    }
}

/** Hay in the cowshed, bushes on the grass, shelves on the planks and crates on the tiles. */
private fun DrawScope.drawFurniture(corner: Offset, tile: Float, area: Int, colors: ColorScheme) {
    val top = lerp(colors.surfaceContainerHighest, colors.tintOf(area), 0.5f)
    val mark = lerp(top, colors.onSurface, 0.35f)
    val whole = Size(tile, tile)
    val thin = tile * 0.07f
    fun line(fromX: Float, fromY: Float, toX: Float, toY: Float) =
        drawLine(mark, corner + Offset(fromX, fromY) * tile, corner + Offset(toX, toY) * tile, thin)
    if (patternOf(area) == FloorPattern.GRASS) {
        drawCircle(colors.outline, tile * 0.52f, corner + Offset(0.5f, 0.62f) * tile)
        drawCircle(lerp(colors.primary, colors.surfaceContainerHighest, 0.4f), tile * 0.52f, corner + Offset(0.5f, 0.45f) * tile)
        return
    }
    drawRoundRect(colors.outline, corner + Offset(0f, tile * WALL_DEPTH), whole, CornerRadius(tile * 0.12f))
    drawRoundRect(top, corner, whole, CornerRadius(tile * 0.12f))
    when (patternOf(area)) {
        FloorPattern.STRAW -> {
            line(0f, 0.3f, 1f, 0.3f)
            line(0f, 0.7f, 1f, 0.7f)
        }
        FloorPattern.PLANKS -> {
            line(0f, 0.5f, 1f, 0.5f)
            line(0.3f, 0.1f, 0.3f, 0.5f)
            line(0.65f, 0.55f, 0.65f, 0.95f)
        }
        else -> {
            line(0.1f, 0.1f, 0.9f, 0.9f)
            line(0.9f, 0.1f, 0.1f, 0.9f)
        }
    }
}
