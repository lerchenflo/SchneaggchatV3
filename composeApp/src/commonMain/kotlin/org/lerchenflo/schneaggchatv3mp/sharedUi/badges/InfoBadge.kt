package org.lerchenflo.schneaggchatv3mp.sharedUi.badges

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Fixed badge colors (user, 2026-11-24: GitHub-like colored badges with the hard-coded colors of the
 * games recap, `RecapPalette`). Each with the text color that reads best on it; every pair has at
 * least 4.5:1 text contrast (WCAG AA), and every color stands out from the app background in light
 * and dark mode by at least 1.6:1. Lemon, Gold, Lilac and Aqua of the recap failed that on the
 * light background and are left out.
 */
enum class BadgeColor(val container: Color, val content: Color) {
    GREEN(Color(0xFF1DB954), BadgeInk),
    PINK(Color(0xFFFF007F), BadgeInk),
    AMBER(Color(0xFFFFB300), BadgeInk),
    VIOLET(Color(0xFFD63CFF), BadgeInk),
    BLUE(Color(0xFF0A1ED3), Color(0xFFFFFFFF)),
    ORANGE(Color(0xFFFF9E00), BadgeInk),
    CORAL(Color(0xFFFF5C5C), BadgeInk),
    SKY(Color(0xFF35C4FF), BadgeInk),
}

private val BadgeInk = Color(0xFF121212)

/**
 * Two-part pill: icon and [label] on the neutral left part, [value] on the colored right part;
 * an empty [value] leaves only the left part (e.g. a tag without a level: "Kaffee").
 * [trailingIcon] sits after the label (e.g. "has a note"). Without [onClick] the pill is not
 * clickable. The pill is drawn small; Compose still gives a clickable one the minimum touch
 * target (48 dp).
 */
@Composable
fun InfoBadge(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: BadgeColor,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null,
    trailingIconDescription: String? = null,
) {
    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clip(MaterialTheme.shapes.small)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = trailingIconDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        if (value.isNotEmpty()) Box(
            modifier = Modifier
                .fillMaxHeight()
                .background(valueColor.container)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = valueColor.content
            )
        }
    }
}
