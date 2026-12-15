package org.lerchenflo.schneaggchatv3mp.sharedUi.map

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The user marker: the picture with a pill under it that shows the name and the status. With a
 * [locationText] the pill gets a third row: [locationPin] and that text.
 */
fun mergeProfilePictureWithStatusText(
    profilePicture: ImageBitmap,
    username: String,
    statusText: String,
    locationText: String?,
    locationPin: Painter,
    backgroundColor: Color,
    nameColor: Color,
    statusColor: Color,
    textMeasurer: TextMeasurer,
    density: Density,
    pictureSize: Dp = 40.dp,
    heading: Double?,
    speed: Double?,
    headingIndicatorColor: Color,
): ImageBitmap {
    val showHeading = heading != null && speed != null && speed != 0.0

    val nameStyle = TextStyle(
        color = nameColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    val statusStyle = TextStyle(color = statusColor, fontSize = 10.sp, textAlign = TextAlign.Center)

    val nameLayout = textMeasurer.measure(text = AnnotatedString(username), style = nameStyle)
    val statusLayout = textMeasurer.measure(text = AnnotatedString(statusText), style = statusStyle)
    val locationLayout = locationText?.let {
        textMeasurer.measure(text = AnnotatedString(it), style = statusStyle.copy(color = nameColor))
    }

    val pictureSizePx = with(density) { pictureSize.toPx() }.roundToInt()
    val horizontalPaddingPx = with(density) { 6.dp.toPx() }
    val verticalPaddingPx = with(density) { 3.dp.toPx() }
    val lineSpacingPx = with(density) { 1.dp.toPx() }
    val spacingPx = with(density) { 4.dp.toPx() }
    val cornerRadiusPx = with(density) { 6.dp.toPx() }

    val pinSizePx = with(density) { 10.dp.toPx() }
    val pinGapPx = with(density) { 2.dp.toPx() }
    val locationRowWidth = locationLayout?.let { pinSizePx + pinGapPx + it.size.width } ?: 0f
    val locationRowHeight = locationLayout?.let { lineSpacingPx + it.size.height } ?: 0f

    val textBlockWidth = maxOf(nameLayout.size.width.toFloat(), statusLayout.size.width.toFloat(), locationRowWidth)
    val textBlockHeight = nameLayout.size.height + lineSpacingPx + statusLayout.size.height + locationRowHeight

    val pillWidth = textBlockWidth + horizontalPaddingPx * 2
    val pillHeight = textBlockHeight + verticalPaddingPx * 2

    // Extra room around the picture so a rotated heading arrow can poke out past its edge
    // in any direction without getting clipped.
    val headingMarginPx = if (showHeading) pictureSizePx * 0.35f else 0f

    val pictureAreaWidth = pictureSizePx + headingMarginPx * 2
    val totalWidth = maxOf(pictureAreaWidth, pillWidth)
    val totalHeight = pictureSizePx + headingMarginPx * 2 + spacingPx + pillHeight

    val result = ImageBitmap(
        width = totalWidth.roundToInt(),
        height = totalHeight.roundToInt(),
        config = ImageBitmapConfig.Argb8888,
        hasAlpha = true,
    )

    CanvasDrawScope().draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(result),
        size = Size(totalWidth, totalHeight),
    ) {
        val pictureLeft = ((totalWidth - pictureSizePx) / 2f).roundToInt()
        val pictureTop = headingMarginPx.roundToInt()

        if (showHeading) {
            val pictureCenter = Offset(
                pictureLeft + pictureSizePx / 2f,
                pictureTop + pictureSizePx / 2f,
            )
            val arrowHalfWidth = pictureSizePx * 0.16f
            val arrowTipY = pictureTop - headingMarginPx * 0.9f
            val arrowBaseY = pictureTop + pictureSizePx * 0.18f

            // Compass heading (0 = up/North) maps directly onto rotate()'s clockwise degrees.
            rotate(degrees = heading.toFloat(), pivot = pictureCenter) {
                val arrowPath = Path().apply {
                    moveTo(pictureCenter.x, arrowTipY)
                    lineTo(pictureCenter.x - arrowHalfWidth, arrowBaseY)
                    lineTo(pictureCenter.x, arrowBaseY - pictureSizePx * 0.08f)
                    lineTo(pictureCenter.x + arrowHalfWidth, arrowBaseY)
                    close()
                }
                drawPath(path = arrowPath, color = headingIndicatorColor)
            }
        }

        drawImage(
            image = profilePicture,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(profilePicture.width, profilePicture.height),
            dstOffset = IntOffset(pictureLeft, pictureTop),
            dstSize = IntSize(pictureSizePx, pictureSizePx),
        )

        val pillLeft = (totalWidth - pillWidth) / 2f
        val pillTop = pictureTop + pictureSizePx + spacingPx
        drawRoundRect(
            color = backgroundColor,
            topLeft = Offset(pillLeft, pillTop),
            size = Size(pillWidth, pillHeight),
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
        )

        val nameTop = pillTop + verticalPaddingPx
        drawText(
            textLayoutResult = nameLayout,
            topLeft = Offset(pillLeft + (pillWidth - nameLayout.size.width) / 2f, nameTop),
        )

        val statusTop = nameTop + nameLayout.size.height + lineSpacingPx
        drawText(
            textLayoutResult = statusLayout,
            topLeft = Offset(pillLeft + (pillWidth - statusLayout.size.width) / 2f, statusTop),
        )

        if (locationLayout != null) {
            val rowLeft = pillLeft + (pillWidth - locationRowWidth) / 2f
            val rowTop = statusTop + statusLayout.size.height + lineSpacingPx
            translate(rowLeft, rowTop + (locationLayout.size.height - pinSizePx) / 2f) {
                with(locationPin) { draw(Size(pinSizePx, pinSizePx), colorFilter = ColorFilter.tint(nameColor)) }
            }
            drawText(
                textLayoutResult = locationLayout,
                topLeft = Offset(rowLeft + pinSizePx + pinGapPx, rowTop),
            )
        }
    }

    return result
}

private fun DrawScope.drawCenteredImage(image: ImageBitmap, center: Offset, size: Float) {
    drawImage(
        image = image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset((center.x - size / 2f).roundToInt(), (center.y - size / 2f).roundToInt()),
        dstSize = IntSize(size.roundToInt(), size.roundToInt()),
    )
}

/**
 * [glyph] (a plain symbol, no background) in [tint] with an [outlineColor] rim of [outlineWidth],
 * drawn at [glyphScale] of a square bitmap of [size], so it reads on any map.
 */
fun outlinedGlyphMarkerIcon(
    glyph: Painter,
    tint: Color,
    outlineColor: Color,
    density: Density,
    size: Dp,
    glyphScale: Float = 0.8f,
    outlineWidth: Dp = 1.5.dp,
): ImageBitmap {
    val sizePx = with(density) { size.toPx() }.roundToInt().coerceAtLeast(1)
    val outlinePx = with(density) { outlineWidth.toPx() }
    val glyphSizePx = sizePx * glyphScale
    val glyphSize = Size(glyphSizePx, glyphSizePx)
    val inset = (sizePx - glyphSizePx) / 2f

    val result = ImageBitmap(
        width = sizePx,
        height = sizePx,
        config = ImageBitmapConfig.Argb8888,
        hasAlpha = true,
    )

    CanvasDrawScope().draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(result),
        size = Size(sizePx.toFloat(), sizePx.toFloat()),
    ) {
        // The rim: the glyph in the outline color, shifted in 8 directions around the center
        for (step in 0 until 8) {
            val angle = step * PI / 4
            translate(inset + (cos(angle) * outlinePx).toFloat(), inset + (sin(angle) * outlinePx).toFloat()) {
                with(glyph) { draw(glyphSize, colorFilter = ColorFilter.tint(outlineColor)) }
            }
        }
        translate(inset, inset) {
            with(glyph) { draw(glyphSize, colorFilter = ColorFilter.tint(tint)) }
        }
    }

    return result
}

/**
 * Draws [icon] scaled into a square bitmap of [size], so a map marker can use the bitmap directly
 * instead of a Painter that maplibre would first have to render.
 */
fun scaleMarkerIcon(icon: ImageBitmap, density: Density, size: Dp): ImageBitmap {
    val sizePx = with(density) { size.toPx() }.roundToInt().coerceAtLeast(1)

    val result = ImageBitmap(
        width = sizePx,
        height = sizePx,
        config = ImageBitmapConfig.Argb8888,
        hasAlpha = true,
    )

    CanvasDrawScope().draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(result),
        size = Size(sizePx.toFloat(), sizePx.toFloat()),
    ) {
        drawCenteredImage(icon, center, sizePx.toFloat())
    }

    return result
}

/**
 * Composites [profilePictures] into a ring around a translucent [backgroundColor] disc, with a
 * [beerIcon] between each adjacent pair of avatars - a "Hock" (group hangout) marker for several
 * users merged into one point on the map. [avatarSize] is the diameter of each avatar; the ring
 * radius and beer size scale off of it.
 */
fun mergeClusterAvatarsIcon(
    profilePictures: List<ImageBitmap>,
    beerIcon: ImageBitmap,
    backgroundColor: Color,
    density: Density,
    textMeasurer: TextMeasurer,
    countBackgroundColor: Color,
    countTextColor: Color,
    avatarSize: Dp = 24.dp,
): ImageBitmap {
    val avatarSizePx = with(density) { avatarSize.toPx() }
    val borderWidthPx = with(density) { 2.dp.toPx() }
    val smallBeerSizePx = avatarSizePx * 0.45f
    val ringRadiusPx = avatarSizePx * 1.05f
    val smallBeerRadiusPx = avatarSizePx * 0.7f

    val canvasRadiusPx = ringRadiusPx + avatarSizePx / 2f + borderWidthPx
    val canvasSizePx = canvasRadiusPx * 2f

    val result = ImageBitmap(
        width = canvasSizePx.roundToInt().coerceAtLeast(1),
        height = canvasSizePx.roundToInt().coerceAtLeast(1),
        config = ImageBitmapConfig.Argb8888,
        hasAlpha = true,
    )

    val count = profilePictures.size
    val countText = count.toString()
    val countStyle = TextStyle(
        color = countTextColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    val countLayout = textMeasurer.measure(
        text = AnnotatedString(countText),
        style = countStyle,
    )

    CanvasDrawScope().draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(result),
        size = Size(canvasSizePx, canvasSizePx),
    ) {
        val center = Offset(canvasRadiusPx, canvasRadiusPx)

        //Translucent disc, like a table seen from above.
        drawCircle(color = backgroundColor, radius = canvasRadiusPx, center = center)

        if (count > 0) {
            val angleStep = (2 * PI / count).toFloat()
            profilePictures.forEachIndexed { index, avatar ->
                val angle = index * angleStep

                //Avatar on the outer ring.
                val avatarCenter = Offset(
                    center.x + ringRadiusPx * cos(angle),
                    center.y + ringRadiusPx * sin(angle),
                )
                drawCenteredImage(avatar, avatarCenter, avatarSizePx)

                //Beer drawn on top of the avatar, pulled towards the center so it faces inward -
                //as if each person is holding it out towards the middle of the table.
                val beerCenter = Offset(
                    center.x + smallBeerRadiusPx * cos(angle),
                    center.y + smallBeerRadiusPx * sin(angle),
                )
                drawCenteredImage(beerIcon, beerCenter, smallBeerSizePx)
            }

            // Draw count badge in the center of the circle disc
            val badgePaddingPx = with(density) { 3.dp.toPx() }
            val textMaxDim = maxOf(countLayout.size.width, countLayout.size.height).toFloat()
            val badgeRadiusPx = maxOf(textMaxDim / 2f + badgePaddingPx, with(density) { 10.dp.toPx() })

            drawCircle(
                color = countBackgroundColor,
                radius = badgeRadiusPx,
                center = center,
            )

            drawText(
                textLayoutResult = countLayout,
                topLeft = Offset(
                    center.x - countLayout.size.width / 2f,
                    center.y - countLayout.size.height / 2f,
                ),
            )
        }
    }

    return result
}

/**
 * Draws [icon] on a [backgroundColor] disc of [discSize], the look of [mergeLocationTypeIcons] for
 * one icon. The icon keeps its size and sits in the middle.
 */
fun addMarkerBackground(icon: ImageBitmap, backgroundColor: Color, density: Density, discSize: Dp): ImageBitmap {
    val discSizePx = with(density) { discSize.toPx() }.roundToInt().coerceAtLeast(1)

    val result = ImageBitmap(
        width = discSizePx,
        height = discSizePx,
        config = ImageBitmapConfig.Argb8888,
        hasAlpha = true,
    )

    CanvasDrawScope().draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(result),
        size = Size(discSizePx.toFloat(), discSizePx.toFloat()),
    ) {
        drawCircle(color = backgroundColor, radius = size.minDimension / 2f, center = center)
        drawCenteredImage(icon, center, icon.width.toFloat())
    }

    return result
}

/**
 * Composites [icons] into a ring around a translucent [backgroundColor] disc - a single marker
 * for a map entry that matches 2+ location types, so it renders as one combined icon instead of
 * one full-size icon per type stacked on the same coordinate. [iconSize] is the diameter of each
 * icon; the ring radius scales off of it.
 */
fun mergeLocationTypeIcons(
    icons: List<ImageBitmap>,
    backgroundColor: Color,
    density: Density,
    iconSize: Dp = 22.dp,
): ImageBitmap {
    val iconSizePx = with(density) { iconSize.toPx() }
    val borderWidthPx = with(density) { 2.dp.toPx() }
    val ringRadiusPx = iconSizePx * 0.6f

    val canvasRadiusPx = ringRadiusPx + iconSizePx / 2f + borderWidthPx
    val canvasSizePx = canvasRadiusPx * 2f

    val result = ImageBitmap(
        width = canvasSizePx.roundToInt().coerceAtLeast(1),
        height = canvasSizePx.roundToInt().coerceAtLeast(1),
        config = ImageBitmapConfig.Argb8888,
        hasAlpha = true,
    )

    val count = icons.size

    CanvasDrawScope().draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(result),
        size = Size(canvasSizePx, canvasSizePx),
    ) {
        val center = Offset(canvasRadiusPx, canvasRadiusPx)

        drawCircle(color = backgroundColor, radius = canvasRadiusPx, center = center)

        if (count > 0) {
            val angleStep = (2 * PI / count).toFloat()
            icons.forEachIndexed { index, icon ->
                val angle = index * angleStep
                val iconCenter = Offset(
                    center.x + ringRadiusPx * cos(angle),
                    center.y + ringRadiusPx * sin(angle),
                )
                drawCenteredImage(icon, iconCenter, iconSizePx)
            }
        }
    }

    return result
}
