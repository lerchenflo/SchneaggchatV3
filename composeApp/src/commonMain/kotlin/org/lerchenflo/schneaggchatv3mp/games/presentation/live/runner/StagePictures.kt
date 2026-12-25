package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentity
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.isComputer
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.world.WorldColors
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StagePicture
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.toStagePicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.drawPlaceholderPicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.map.rememberPlayerPictures
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.rememberProfilePicturePlaceholder

/** On a snail or above a car, never large. */
private val PICTURE_SIZE = 64.dp

/** For the 3D world, by user id; a robot for the computer players. */
@Composable
internal fun rememberStagePictures(users: Map<String, UserIdentity>): Map<String, StagePicture> {
    val density = LocalDensity.current
    val placeholderPainter = rememberProfilePicturePlaceholder()
    val placeholder = remember(placeholderPainter, density) { drawPlaceholderPicture(density, placeholderPainter) }
    val storedPictures = remember(users) { users.filterValues { !it.isComputer }.mapValues { it.value.profilePictureUrl } }
    val icons = rememberPlayerPictures(storedPictures = storedPictures, placeholder = placeholder, size = PICTURE_SIZE)
    val playerPictures = remember(icons) { icons.mapValues { it.value.bitmap.toStagePicture(WorldColors.pictureBackground) } }
    val robot = rememberRobotPicture()
    val robotPicture = remember(robot) { robot.toStagePicture(WorldColors.pictureBackground) }
    return remember(users, playerPictures, robotPicture) {
        playerPictures + users.filterValues { it.isComputer }.mapValues { robotPicture }
    }
}

@Composable
private fun rememberRobotPicture(): ImageBitmap {
    val density = LocalDensity.current
    val painter = rememberVectorPainter(Icons.Default.SmartToy)
    val background = MaterialTheme.colorScheme.primaryContainer
    val color = MaterialTheme.colorScheme.onPrimaryContainer
    return remember(density, painter, background, color) {
        drawPlaceholderPicture(density) {
            drawRect(background)
            with(painter) { draw(size, colorFilter = ColorFilter.tint(color)) }
        }
    }
}
