package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import kotlin.math.hypot
import kotlin.time.Duration.Companion.milliseconds

private val READ_INTERVAL = 80.milliseconds
private const val COMES_MILLIS = 140
private const val GOES_MILLIS = 500
private const val GLOW_ALPHA = 0.45f

/** From the middle of the picture to its corner: only behind this share it glows, the road stays free. */
private const val FREE_SHARE = 0.62f

/** The edge of the picture shines while the car of [followedId] uses its boost. */
@Composable
internal fun BoostGlow(race: RacerRace, followedId: String?, modifier: Modifier = Modifier) {
    val isBoosting by produceState(initialValue = false, race, followedId) {
        while (true) {
            value = followedId?.let(race::find)?.let { it.isDriving && it.isBoosting(race.now) } == true
            delay(READ_INTERVAL)
        }
    }
    val strength by animateFloatAsState(targetValue = if (isBoosting) 1f else 0f, animationSpec = tween(if (isBoosting) COMES_MILLIS else GOES_MILLIS))
    val glow = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        if (strength == 0f) return@Canvas
        val colors = arrayOf(FREE_SHARE to Color.Transparent, 1f to glow.copy(alpha = GLOW_ALPHA * strength))
        drawRect(Brush.radialGradient(*colors, center = center, radius = hypot(size.width, size.height) / 2))
    }
}
