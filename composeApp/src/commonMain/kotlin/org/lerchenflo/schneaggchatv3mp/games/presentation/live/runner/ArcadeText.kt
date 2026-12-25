package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.WorldColors

/** Of the size of the letters. Half of it lies below them. */
private const val TEXT_EDGE_SHARE = 0.24f
private const val ICON_EDGE_SHARE = 0.12f

/** Thick letters with a dark edge: readable on every part of the world without a surface behind them. */
@Composable
internal fun ArcadeText(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = WorldColors.number) {
    val thick = style.copy(fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
    val edge = with(LocalDensity.current) { Stroke(width = style.fontSize.toPx() * TEXT_EDGE_SHARE, join = StrokeJoin.Round) }
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Text(text = text, style = thick.copy(drawStyle = edge), color = WorldColors.numberEdge, modifier = Modifier.clearAndSetSemantics {})
        // Without a style of its own, Android goes on with the edge's
        Text(text = text, style = thick.copy(drawStyle = Fill), color = color)
    }
}

/** The same for an icon that is filled everywhere. */
@Composable
internal fun ArcadeIcon(icon: ImageVector, contentDescription: String?, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = WorldColors.numberEdge, modifier = Modifier.size(size))
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.padding(size * ICON_EDGE_SHARE).size(size))
    }
}

@Preview
@Composable
private fun ArcadePartsPreview() {
    SchneaggchatTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ArcadeText(text = "1204", style = MaterialTheme.typography.displaySmall)
            Row { repeat(3) { ArcadeIcon(icon = Icons.Default.Favorite, contentDescription = null, tint = WorldColors.life, size = 32.dp) } }
        }
    }
}
