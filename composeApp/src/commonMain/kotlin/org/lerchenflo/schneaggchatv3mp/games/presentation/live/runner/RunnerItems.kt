package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
