package org.lerchenflo.schneaggchatv3mp.sharedUi.buttons

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme

/**
 * Big full-width pill button for the main action of a step (Continue, Create account).
 * Greyed out while [enabled] is false. While [isLoading] it keeps its colour, shows a spinner and
 * ignores taps, so a slow request can't be sent twice.
 */
@Composable
fun ProminentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    Button(
        onClick = { if (!isLoading) onClick() },
        enabled = enabled,
        shape = CircleShape,
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = LocalContentColor.current,
                strokeWidth = 2.dp,
                modifier = Modifier.size(24.dp)
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Preview
@Composable
private fun ProminentButtonPreview() {
    SchneaggchatTheme {
        ProminentButton(
            text = "Continue",
            onClick = {},
            modifier = Modifier.fillMaxWidth()
        )
    }
}
