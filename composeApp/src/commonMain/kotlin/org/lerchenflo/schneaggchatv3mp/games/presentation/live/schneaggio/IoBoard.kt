package org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlin.math.cos
import kotlin.math.sin
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IO_NO_REGION
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoExtra
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMap
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoMatch
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPickup
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoPose
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoRound
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSnail
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoTile
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveAvatar

private const val TRAIL_ALPHA = 0.9f
private const val OUTSIDE_ZONE_ALPHA = 0.3f
private const val BORDER_ALPHA = 0.45f
private const val PROTECTED_ALPHA = 0.55f
private const val TRAIL_WIDTH = 0.7f

private const val SNAIL_SIZE = 1.35f

/** Of the shell, in snail units. */
private const val SHELL_REACH = 0.5f

/** What the picture leaves free is the colored rim of the shell. */
private const val PICTURE_SHARE = 0.8f

/** Only the size the picture is loaded in, it is drawn as big as the shell. */
private val SHELL_PICTURE_SIZE = 40.dp

/** Covers the hairlines between tiles that don't end on a whole pixel. */
private const val TILE_OVERLAP = 0.6f

/** Radius in tiles, bigger than its tile so it is seen while driving fast. */
private const val PICKUP_REACH = 0.8

/** Of the badge around it. */
private const val ICON_SHARE = 0.65f

private val LABEL_MAX_WIDTH = 110.dp

/** The board around the camera of [scene], with [users]' pictures as shells. Draws anew with every frame, without recomposing. */
@Composable
fun IoBoard(
    match: IoMatch,
    scene: IoScene,
    colors: IoColors,
    names: Map<Int, String>,
    users: Map<String, UserIdentity>,
    serverNow: () -> Long,
    modifier: Modifier = Modifier,
) {
    val round = match.round ?: return
    var boardSize by remember { mutableStateOf(Size.Zero) }
    Box(modifier = modifier.fillMaxSize().clipToBounds().onSizeChanged { boardSize = it.toSize() }) {
        BoardCanvas(match, round, scene, colors, names, serverNow)
        round.slots.forEach { slot ->
            if (slot.userId != null) ShellPicture(user = users[slot.userId], slot = slot.slot, scene = scene, boardSize = { boardSize })
        }
    }
}

@Composable
private fun BoardCanvas(
    match: IoMatch,
    round: IoRound,
    scene: IoScene,
    colors: IoColors,
    names: Map<Int, String>,
    serverNow: () -> Long,
) {
    val textMeasurer = rememberTextMeasurer(cacheSize = names.size + round.map.regions.size)
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = colors.label)
    val badgeStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    val symbolPaths = remember { SymbolPaths() }
    val extraIcons = IoExtra.entries.associateWith { rememberVectorPainter(it.icon) }
    Canvas(modifier = Modifier.fillMaxSize()) {
        scene.frame
        val view = BoardView(scene, size)
        drawRect(colors.background)
        drawGround(match, round.map, view, colors)
        drawSymbols(round.map, view, symbolPaths, colors.symbol)
        drawRegionBorders(round.map, view, colors.symbol)
        drawRegionBadges(match, round.map, view, colors, textMeasurer, badgeStyle)
        drawTrails(match, round.map, scene, view, colors)
        drawPickups(match.pickups, round.map, view, extraIcons, colors)
        val middle = Offset(view.x(round.map.center), view.y(round.map.center))
        round.zoneRadiusAt(serverNow())?.let { drawZone(middle, view.length(it), colors.zone) }
        round.nextZoneRadiusAt(serverNow())?.let { drawNextZone(middle, view.length(it), colors.zone) }
        scene.snails.forEach { snail ->
            val pose = scene.shownPose(snail)
            drawSnail(pose, snail, view, colors)
            names[snail.slot]?.let { drawName(textMeasurer, it, labelStyle, pose, view, colors.labelBackground) }
        }
    }
}

/** Lies upright on the shell of its snail and follows it, invisible while the snail is gone. */
@Composable
private fun ShellPicture(user: UserIdentity?, slot: Int, scene: IoScene, boardSize: () -> Size) {
    LiveAvatar(
        user = user,
        size = SHELL_PICTURE_SIZE,
        modifier = Modifier.graphicsLayer {
            scene.frame
            val snail = scene.snails.find { it.slot == slot }
            if (snail == null) {
                alpha = 0f
                return@graphicsLayer
            }
            val pose = scene.shownPose(snail)
            val view = BoardView(scene, boardSize())
            val shell = shellCenter(pose, view)
            translationX = shell.x - size.width / 2
            translationY = shell.y - size.height / 2
            scaleX = view.snailUnit * SHELL_REACH * 2 * PICTURE_SHARE / size.width
            scaleY = scaleX
            alpha = if (snail.isProtected) PROTECTED_ALPHA else 1f
        },
    )
}

/** From tile units to pixels, and which tiles are in view. */
private class BoardView(scene: IoScene, private val size: Size) {
    val tile = (size.minDimension / scene.viewTiles).toFloat()
    private val left = scene.cameraX - size.width / 2 / tile
    private val top = scene.cameraY - size.height / 2 / tile

    /** Snails are drawn a little bigger than their tile, only their middle counts for the rules. */
    val snailUnit = tile * SNAIL_SIZE

    fun x(tiles: Double): Float = ((tiles - left) * tile).toFloat()
    fun y(tiles: Double): Float = ((tiles - top) * tile).toFloat()
    fun length(tiles: Double): Float = (tiles * tile).toFloat()

    fun columns(map: IoMap): IntRange = visible(left, size.width, map.size)
    fun rows(map: IoMap): IntRange = visible(top, size.height, map.size)

    private fun visible(start: Double, length: Float, count: Int): IntRange =
        start.toInt().coerceAtLeast(0)..(start + length / tile).toInt().coerceAtMost(count - 1)
}

/** Calls [draw] for every row's stretches of tiles with the same [value], so a big area is a few rectangles. */
internal inline fun <T> forEachStretch(
    rows: IntProgression,
    columns: IntProgression,
    value: (column: Int, row: Int) -> T,
    draw: (value: T, row: Int, startColumn: Int, endColumn: Int) -> Unit,
) {
    for (row in rows) {
        var column = columns.first
        while (column <= columns.last) {
            val start = column
            val stretchValue = value(column, row)
            while (column <= columns.last && value(column, row) == stretchValue) column += columns.step
            draw(stretchValue, row, start, column)
        }
    }
}

private fun DrawScope.drawGround(match: IoMatch, map: IoMap, view: BoardView, colors: IoColors) {
    val land = match.land
    forEachStretch(
        rows = view.rows(map),
        columns = view.columns(map),
        value = { column, row -> colors.ground(map.tiles[row * map.size + column], owner = land[row * map.size + column]) },
    ) { color, row, start, end ->
        drawRect(
            color = color,
            topLeft = Offset(view.x(start.toDouble()), view.y(row.toDouble())),
            size = Size((end - start) * view.tile + TILE_OVERLAP, view.tile + TILE_OVERLAP),
        )
    }
}

/** One line of slime from the edge of the land to the snail. */
private fun DrawScope.drawTrails(match: IoMatch, map: IoMap, scene: IoScene, view: BoardView, colors: IoColors) {
    match.trails.forEach { (slot, tiles) ->
        if (tiles.isEmpty()) return@forEach
        val line = Path()
        tiles.forEachIndexed { position, index ->
            val x = view.x(index % map.size + 0.5)
            val y = view.y(index / map.size + 0.5)
            if (position == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        scene.snails.find { it.slot == slot }?.let(scene::shownPose)?.let { line.lineTo(view.x(it.x), view.y(it.y)) }
        drawPath(
            path = line,
            color = colors.snail(slot).copy(alpha = TRAIL_ALPHA),
            style = Stroke(view.tile * TRAIL_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** Outlines around (0, 0), kept as long as the zoom stays: the same path again is much cheaper to draw than a new one. */
private class SymbolPaths {
    private var tile = 0f
    var mountain = Path()
        private set
    var roof = Path()
        private set

    fun resize(newTile: Float) {
        if (newTile == tile) return
        tile = newTile
        mountain = trianglePath(Offset.Zero, tile * 0.38f)
        roof = trianglePath(Offset(0f, -tile * 0.18f), tile * 0.24f)
    }
}

/** What stands on a tile, so the ground is told apart by more than its color. */
private fun DrawScope.drawSymbols(map: IoMap, view: BoardView, paths: SymbolPaths, color: Color) {
    paths.resize(view.tile)
    val trees = mutableListOf<Offset>()
    val waveEnds = mutableListOf<Offset>()
    for (row in view.rows(map)) {
        for (column in view.columns(map)) {
            val center = Offset(view.x(column + 0.5), view.y(row + 0.5))
            when (map.tiles[row * map.size + column]) {
                IoTile.MOUNTAIN -> translate(center.x, center.y) { drawPath(paths.mountain, color) }
                IoTile.FOREST -> if ((row + column) % 2 == 0) trees += center
                IoTile.HOUSE -> drawHouse(center, view.tile, paths.roof, color)
                IoTile.LANDMARK -> drawCircle(color, view.tile * 0.3f, center, style = Stroke(view.tile * 0.1f))
                IoTile.WATER -> if ((row + column) % 2 == 0) {
                    waveEnds += center - Offset(view.tile * 0.3f, 0f)
                    waveEnds += center + Offset(view.tile * 0.3f, 0f)
                }
                IoTile.HILL -> if ((row + column) % 3 == 0) drawHill(center, view.tile, color.copy(alpha = 0.4f))
                IoTile.VOID, IoTile.GRASS, IoTile.FIELD -> Unit
            }
        }
    }
    drawPoints(trees, PointMode.Points, color.copy(alpha = 0.35f), strokeWidth = view.tile * 0.52f, cap = StrokeCap.Round)
    drawPoints(waveEnds, PointMode.Lines, color.copy(alpha = 0.5f), strokeWidth = view.tile * 0.08f, cap = StrokeCap.Round)
}

private fun trianglePath(center: Offset, reach: Float) = Path().apply {
    moveTo(center.x, center.y - reach)
    lineTo(center.x + reach, center.y + reach)
    lineTo(center.x - reach, center.y + reach)
    close()
}

private fun DrawScope.drawHouse(center: Offset, tile: Float, roof: Path, color: Color) {
    translate(center.x, center.y) { drawPath(roof, color) }
    drawRect(color.copy(alpha = 0.7f), Offset(center.x - tile * 0.17f, center.y + tile * 0.06f), Size(tile * 0.34f, tile * 0.26f))
}

private fun DrawScope.drawHill(center: Offset, tile: Float, color: Color) {
    drawArc(
        color = color,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = center - Offset(tile * 0.32f, tile * 0.16f),
        size = Size(tile * 0.64f, tile * 0.5f),
        style = Stroke(tile * 0.08f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawRegionBorders(map: IoMap, view: BoardView, color: Color) {
    val lineEnds = mutableListOf<Offset>()
    for (row in view.rows(map)) {
        for (column in view.columns(map)) {
            val index = row * map.size + column
            val region = map.regionIds[index]
            if (region == IO_NO_REGION) continue
            val corner = Offset(view.x(column + 1.0), view.y(row + 1.0))
            if (column + 1 < map.size && map.regionIds[index + 1] != region) {
                lineEnds += corner - Offset(0f, view.tile)
                lineEnds += corner
            }
            if (row + 1 < map.size && map.regionIds[index + map.size] != region) {
                lineEnds += corner - Offset(view.tile, 0f)
                lineEnds += corner
            }
        }
    }
    drawPoints(lineEnds, PointMode.Lines, color.copy(alpha = BORDER_ALPHA), strokeWidth = 1.5.dp.toPx())
}

/** What an area pays, in the color of the team that gets it. */
private fun DrawScope.drawRegionBadges(
    match: IoMatch,
    map: IoMap,
    view: BoardView,
    colors: IoColors,
    measurer: TextMeasurer,
    style: TextStyle,
) {
    map.regions.filter { it.points > 0 }.forEach { region ->
        val owner = match.regionOwners[region.id]
        val center = Offset(view.x(region.centerX), view.y(region.centerY))
        val radius = 15.dp.toPx()
        val background = owner?.let(colors::team) ?: colors.labelBackground
        val text = measurer.measure("+${region.points}", style)
        drawCircle(background, radius, center)
        drawCircle(colors.symbol, radius, center, style = Stroke(1.dp.toPx()))
        drawText(
            textLayoutResult = text,
            color = if (owner == null) colors.label else colors.labelBackground,
            topLeft = center - Offset(text.size.width / 2f, text.size.height / 2f),
        )
    }
}

private fun DrawScope.drawPickups(
    pickups: List<IoPickup>,
    map: IoMap,
    view: BoardView,
    icons: Map<IoExtra, Painter>,
    colors: IoColors,
) {
    val radius = view.length(PICKUP_REACH)
    pickups.forEach { pickup ->
        val center = Offset(view.x(pickup.tileIndex % map.size + 0.5), view.y(pickup.tileIndex / map.size + 0.5))
        drawCircle(colors.extra, radius, center)
        drawCircle(colors.onExtra, radius, center, style = Stroke(2.dp.toPx()))
        translate(center.x - radius * ICON_SHARE, center.y - radius * ICON_SHARE) {
            icons.getValue(pickup.extra).run { draw(Size(radius, radius) * (ICON_SHARE * 2), colorFilter = ColorFilter.tint(colors.onExtra)) }
        }
    }
}

/** Where the zone stops next, so there is time to move. */
internal fun DrawScope.drawNextZone(center: Offset, radius: Float, color: Color) {
    val dash = 6.dp.toPx()
    drawCircle(color, radius, center, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))))
}

/** Red outside of the safe circle, with its edge as a line. */
private fun DrawScope.drawZone(center: Offset, radius: Float, color: Color) {
    val outside = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(Rect(Offset.Zero, size))
        addOval(Rect(center, radius))
    }
    drawPath(outside, color.copy(alpha = OUTSIDE_ZONE_ALPHA))
    drawCircle(color, radius, center, style = Stroke(3.dp.toPx()))
}

/** The shell sits a little behind the middle of the snail. */
private fun shellCenter(pose: IoPose, view: BoardView): Offset {
    val behind = view.snailUnit * 0.12
    return Offset(view.x(pose.x) - (cos(pose.angle) * behind).toFloat(), view.y(pose.y) - (sin(pose.angle) * behind).toFloat())
}

/** Seen from above: foot, two feelers, and the shell with its spiral. */
private fun DrawScope.drawSnail(pose: IoPose, snail: IoSnail, view: BoardView, colors: IoColors) {
    val unit = view.snailUnit
    val center = Offset(view.x(pose.x), view.y(pose.y))
    val alpha = if (snail.isProtected) PROTECTED_ALPHA else 1f
    val color = colors.snail(snail.slot)
    val body = lerp(color, colors.labelBackground, 0.4f).copy(alpha = alpha)
    val outline = lerp(color, colors.label, 0.6f).copy(alpha = alpha)
    rotateRad(pose.angle.toFloat(), pivot = center) {
        if (snail.isBoosted) drawSpeedLines(center, unit, color)
        drawRoundRect(body, center - Offset(unit * 0.75f, unit * 0.3f), Size(unit * 1.6f, unit * 0.6f), CornerRadius(unit * 0.3f))
        listOf(-0.2f, 0.2f).forEach { side ->
            val tip = center + Offset(unit * 1.15f, unit * side * 1.4f)
            drawLine(body, center + Offset(unit * 0.7f, unit * side), tip, strokeWidth = unit * 0.1f, cap = StrokeCap.Round)
            drawCircle(outline, unit * 0.09f, tip)
        }
    }
    val shell = shellCenter(pose, view)
    val spiral = Offset(unit * 0.25f, unit * 0.25f)
    drawCircle(color.copy(alpha = alpha), unit * SHELL_REACH, shell)
    drawArc(
        color = outline,
        startAngle = 0f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = shell - spiral,
        size = Size(spiral.x * 2, spiral.y * 2),
        style = Stroke(unit * 0.08f, cap = StrokeCap.Round),
    )
    drawCircle(outline, unit * SHELL_REACH, shell, style = Stroke(unit * 0.06f))
    if (snail.isProtected) drawCircle(color, unit, center, style = Stroke(unit * 0.08f))
}

/** Behind a snail that looks to the right. */
private fun DrawScope.drawSpeedLines(center: Offset, unit: Float, color: Color) {
    listOf(-0.4f, 0f, 0.4f).forEach { side ->
        val start = center + Offset(-unit * (if (side == 0f) 1.1f else 0.8f), unit * side)
        drawLine(color, start, start - Offset(unit * 0.7f, 0f), strokeWidth = unit * 0.12f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawName(
    measurer: TextMeasurer,
    name: String,
    style: TextStyle,
    pose: IoPose,
    view: BoardView,
    background: Color,
) {
    val text: TextLayoutResult = measurer.measure(
        text = name,
        style = style,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
        constraints = Constraints(maxWidth = LABEL_MAX_WIDTH.roundToPx()),
    )
    val padding = 4.dp.toPx()
    val topLeft = Offset(view.x(pose.x) - text.size.width / 2f, view.y(pose.y) - view.snailUnit * 1.2f - text.size.height)
    drawRoundRect(
        color = background.copy(alpha = 0.75f),
        topLeft = topLeft - Offset(padding, 0f),
        size = Size(text.size.width + padding * 2, text.size.height.toFloat()),
        cornerRadius = CornerRadius(padding),
    )
    drawText(text, topLeft = topLeft)
}
