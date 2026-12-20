package org.lerchenflo.schneaggchatv3mp.sharedUi.picture

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lerchenflo.schneaggchatv3mp.sharedUi.mouseWheelScrollsSideways

private val PictureSpacing = 2.dp

/**
 * [maxPictures] of [filepaths] next to each other, the others by scrolling sideways. "+2" on each side
 * counts who is hidden there. The width stays bounded and the same while scrolling, so it never pushes
 * away the text next to it.
 * [withoutPicture]: people who only count, they have no picture to show (anonymous voters); always
 * part of the count on the right.
 */
@Composable
fun LimitedProfilePictures(
    filepaths: List<String>,
    textColor: Color,
    modifier: Modifier = Modifier,
    withoutPicture: Int = 0,
    maxPictures: Int = 3,
    pictureSize: Dp = 24.dp,
    listState: LazyListState = rememberLazyListState(),
) {
    val shownCount = filepaths.size.coerceAtMost(maxPictures)
    val hiddenCount = filepaths.size - shownCount
    val scrolledPast by remember(listState) { derivedStateOf { listState.scrolledPastCount() } }
    val hiddenLeft = scrolledPast.coerceAtMost(hiddenCount)

    Row(
        horizontalArrangement = Arrangement.spacedBy(PictureSpacing),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        HiddenCount(count = hiddenLeft, maxCount = hiddenCount, color = textColor)

        if (shownCount > 0) {
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(PictureSpacing),
                flingBehavior = rememberSnapFlingBehavior(listState), // Never stops on half a picture
                userScrollEnabled = hiddenCount > 0,
                modifier = Modifier
                    // Fixed size: a message bubble may ask for the width before it lays out
                    .size(width = pictureSize * shownCount + PictureSpacing * (shownCount - 1), height = pictureSize)
                    .mouseWheelScrollsSideways(listState, step = pictureSize + PictureSpacing, passOnAtEnd = true)
            ) {
                items(filepaths) { filepath ->
                    ProfilePictureView(
                        filepath = filepath,
                        modifier = Modifier.size(pictureSize)
                    )
                }
            }
        }

        HiddenCount(
            count = hiddenCount - hiddenLeft + withoutPicture,
            maxCount = hiddenCount + withoutPicture,
            color = textColor
        )
    }
}

/** How many items are out of view at the start; one that is more than half out counts. */
private fun LazyListState.scrolledPastCount(): Int {
    val firstItemSize = layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: return firstVisibleItemIndex
    return if (firstVisibleItemScrollOffset > firstItemSize / 2) firstVisibleItemIndex + 1 else firstVisibleItemIndex
}

/** "+[count]", empty for 0. Always as wide as "+[maxCount]", so nothing moves while the count changes. */
@Composable
private fun HiddenCount(count: Int, maxCount: Int, color: Color) {
    if (maxCount <= 0) return

    Box(contentAlignment = Alignment.Center) {
        Text(
            text = "+$maxCount",
            fontSize = 12.sp,
            maxLines = 1,
            modifier = Modifier.alpha(0f).clearAndSetSemantics { }
        )
        if (count > 0) {
            Text(
                text = "+$count",
                fontSize = 12.sp,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LimitedProfilePicturesPreview() {
    MaterialTheme {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val textColor = MaterialTheme.colorScheme.onSurface
            LimitedProfilePictures(filepaths = List(2) { "" }, textColor = textColor)
            LimitedProfilePictures(filepaths = List(6) { "" }, textColor = textColor)
            // Scrolled: +1 on the left, +2 on the right
            LimitedProfilePictures(filepaths = List(6) { "" }, textColor = textColor, listState = rememberLazyListState(1))
            LimitedProfilePictures(filepaths = List(15) { "" }, textColor = textColor, listState = rememberLazyListState(12))
            LimitedProfilePictures(filepaths = emptyList(), withoutPicture = 4, textColor = textColor)
        }
    }
}
