package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerItem
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_runner_high_jump
import schneaggchatv3mp.composeapp.generated.resources.live_runner_magnet
import schneaggchatv3mp.composeapp.generated.resources.live_runner_shield
import schneaggchatv3mp.composeapp.generated.resources.live_runner_slime
import schneaggchatv3mp.composeapp.generated.resources.live_runner_strong_push
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val RunnerItem.icon: ImageVector
    get() = when (this) {
        RunnerItem.MAGNET -> MagnetIcon
        RunnerItem.SHIELD -> Icons.Default.Shield
        RunnerItem.HIGH_JUMP -> Icons.Default.KeyboardDoubleArrowUp
        RunnerItem.SLIME -> Icons.Default.WaterDrop
        RunnerItem.STRONG_PUSH -> Icons.Default.SportsMma
    }

internal val RunnerItem.title: StringResource
    get() = when (this) {
        RunnerItem.MAGNET -> Res.string.live_runner_magnet
        RunnerItem.SHIELD -> Res.string.live_runner_shield
        RunnerItem.HIGH_JUMP -> Res.string.live_runner_high_jump
        RunnerItem.SLIME -> Res.string.live_runner_slime
        RunnerItem.STRONG_PUSH -> Res.string.live_runner_strong_push
    }

/** A horseshoe with its two tips, the icon set of the app has none. */
private val MagnetIcon: ImageVector by lazy {
    ImageVector.Builder(name = "Magnet", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .path(fill = SolidColor(Color.Black)) {
            moveTo(4f, 9f)
            verticalLineTo(13f)
            arcTo(8f, 8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20f, 13f)
            verticalLineTo(9f)
            horizontalLineTo(15f)
            verticalLineTo(13f)
            arcTo(3f, 3f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9f, 13f)
            verticalLineTo(9f)
            close()
            moveTo(4f, 3f)
            horizontalLineTo(9f)
            verticalLineTo(7f)
            horizontalLineTo(4f)
            close()
            moveTo(15f, 3f)
            horizontalLineTo(20f)
            verticalLineTo(7f)
            horizontalLineTo(15f)
            close()
        }
        .build()
}

private const val COIN_RIM = 10f
private const val SWIRL_STEPS = 28
private const val SWIRL_TURNS = 1.9f

/** The coin of the track: a snail's swirl in a rim. */
internal val SnailCoinIcon: ImageVector by lazy {
    ImageVector.Builder(name = "SnailCoin", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f) {
            moveTo(12f - COIN_RIM, 12f)
            repeat(2) { half ->
                val end = if (half == 0) 12f + COIN_RIM else 12f - COIN_RIM
                arcTo(COIN_RIM, COIN_RIM, 0f, isMoreThanHalf = false, isPositiveArc = true, end, 12f)
            }
            close()
        }
        .path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            repeat(SWIRL_STEPS + 1) { step ->
                val share = step.toFloat() / SWIRL_STEPS
                val angle = share * SWIRL_TURNS * 2 * PI.toFloat()
                val radius = 0.4f + 6f * share
                val x = 12f + radius * cos(angle)
                val y = 12f + radius * sin(angle)
                if (step == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        .build()
}
