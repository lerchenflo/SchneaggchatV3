package org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_runner_lives

private const val START_LIVES = 3
private val HEART_SIZE = 38.dp
private const val LOST_HEART_SCALE = 0.7f

@Composable
internal fun Hearts(lives: Int) {
    val description = stringResource(Res.string.live_runner_lives)
    Row {
        repeat(maxOf(START_LIVES, lives)) { index ->
            Heart(isLeft = index < lives, contentDescription = if (index == 0) "$description: $lives" else null)
        }
    }
}

@Composable
private fun Heart(isLeft: Boolean, contentDescription: String?) {
    val size by animateFloatAsState(if (isLeft) 1f else LOST_HEART_SCALE, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMediumLow))
    ArcadeIcon(
        icon = Icons.Default.Favorite,
        contentDescription = contentDescription,
        tint = if (isLeft) HudColors.life else HudColors.lostLife,
        size = HEART_SIZE,
        modifier = Modifier.graphicsLayer {
            scaleX = size
            scaleY = size
        },
    )
}
