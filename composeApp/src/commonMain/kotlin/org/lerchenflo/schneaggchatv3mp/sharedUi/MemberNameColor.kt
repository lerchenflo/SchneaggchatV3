package org.lerchenflo.schneaggchatv3mp.sharedUi

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.lerchenflo.schneaggchatv3mp.app.theme.readableOn

/**
 * The color a group member's name is shown in, from the ARGB value in `GroupMember.color`.
 * 0 means no color is set (e.g. a former member) and shows red, the same as the sender name in the chat.
 */
fun memberNameColor(color: Int): Color =
    if (color == 0) Color.Red else Color(color.toLong() and 0xFFFFFFFFL)

/**
 * [memberNameColor] for a name written on the bubble of another member's message: mixed with the
 * text color as far as needed to be readable there.
 */
@Composable
fun readableMemberNameColor(color: Int): Color {
    val colors = MaterialTheme.colorScheme
    return remember(color, colors) {
        val bubble = colors.surfaceVariant.compositeOver(colors.surface)
        memberNameColor(color).readableOn(bubble, textColor = colors.onSurface)
    }
}
