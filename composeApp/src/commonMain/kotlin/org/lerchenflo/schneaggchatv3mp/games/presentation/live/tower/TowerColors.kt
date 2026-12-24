package org.lerchenflo.schneaggchatv3mp.games.presentation.live.tower

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import org.lerchenflo.schneaggchatv3mp.games.domain.live.IoSlot
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio.rememberIoColors

/** One color for each builder, for their blocks and their bar. */
internal class TowerColors(private val ground: Color, private val builders: Map<String, Color>) {
    /** [userId] null: the ground. */
    fun of(userId: String?): Color = builders[userId] ?: ground
}

/** The own player always has the theme's primary hue, as in Schneagg.io. */
@Composable
internal fun rememberTowerColors(order: List<String>, ownUserId: String): TowerColors {
    val slots = remember(order) {
        order.mapIndexed { index, userId -> IoSlot(slot = index, userId = userId, bot = false, standIn = false, team = index) }
    }
    val colors = rememberIoColors(slots = slots, ownTeam = order.indexOf(ownUserId).takeIf { it >= 0 })
    val ground = MaterialTheme.colorScheme.outline
    return remember(colors, order, ground) {
        TowerColors(ground = ground, builders = order.withIndex().associate { (index, userId) -> userId to colors.snail(index) })
    }
}
