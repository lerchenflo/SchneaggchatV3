package org.lerchenflo.schneaggchatv3mp.sharedUi.picture

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The first [maxPictures] of [filepaths] next to each other, everyone else as "+12". The width stays
 * bounded however many people there are, so it never pushes away the text next to it.
 * [withoutPicture]: people who only count, they have no picture to show (anonymous voters).
 */
@Composable
fun LimitedProfilePictures(
    filepaths: List<String>,
    textColor: Color,
    modifier: Modifier = Modifier,
    withoutPicture: Int = 0,
    maxPictures: Int = 3,
    pictureSize: Dp = 24.dp,
) {
    val shown = filepaths.take(maxPictures)
    val moreCount = filepaths.size - shown.size + withoutPicture

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        shown.forEach { filepath ->
            ProfilePictureView(
                filepath = filepath,
                modifier = Modifier.size(pictureSize)
            )
        }

        if (moreCount > 0) {
            Text(
                text = "+$moreCount",
                fontSize = 12.sp,
                color = textColor,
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
            LimitedProfilePictures(filepaths = List(2) { "" }, textColor = MaterialTheme.colorScheme.onSurface)
            LimitedProfilePictures(filepaths = List(15) { "" }, textColor = MaterialTheme.colorScheme.onSurface)
            LimitedProfilePictures(filepaths = emptyList(), withoutPicture = 4, textColor = MaterialTheme.colorScheme.onSurface)
        }
    }
}
