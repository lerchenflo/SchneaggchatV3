package org.lerchenflo.schneaggchatv3mp.sharedUi.core

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Small heading above a group of list rows. [sticky]: draws the screen background behind it, so
 * rows scrolling under a sticky header don't show through.
 */
@Composable
fun ListSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    sticky: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .then(if (sticky) Modifier.background(MaterialTheme.colorScheme.background) else Modifier)
            .padding(top = 12.dp, bottom = 4.dp, start = 6.dp)
    )
}
