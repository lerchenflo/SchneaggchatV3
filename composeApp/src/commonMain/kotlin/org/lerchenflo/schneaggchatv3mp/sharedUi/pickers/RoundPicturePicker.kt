package org.lerchenflo.schneaggchatv3mp.sharedUi.pickers

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.choose_a_picture
import schneaggchatv3mp.composeapp.generated.resources.icon_nutzer
import schneaggchatv3mp.composeapp.generated.resources.profile_picture
import schneaggchatv3mp.composeapp.generated.resources.profile_picture_add_photo

/**
 * Big round picture (or a placeholder with an add badge) and "Choose a picture" below it, for a
 * profile or group picture step. Picture, badge and text are one tap area.
 */
@Composable
fun RoundPicturePicker(
    picture: ByteArray?,
    onPickClick: () -> Unit,
    modifier: Modifier = Modifier,
    errorText: String? = null
) {
    val pictureBitmap = remember(picture) { picture?.decodeToImageBitmap() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        // One tap area: a new iOS user needed several tries on the picture alone (user, 2026-12-05)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .clip(MaterialTheme.shapes.large)
                .clickable(role = Role.Button, onClick = onPickClick)
                .padding(8.dp)
        ) {
            Box(modifier = Modifier.size(168.dp)) {
                Image(
                    painter = if (pictureBitmap != null) BitmapPainter(pictureBitmap) else painterResource(Res.drawable.icon_nutzer),
                    contentDescription = stringResource(Res.string.profile_picture),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )

                if (picture == null) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = stringResource(Res.string.profile_picture_add_photo),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(10.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Text(
                text = stringResource(Res.string.choose_a_picture),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (errorText != null) {
            Text(
                text = errorText,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
