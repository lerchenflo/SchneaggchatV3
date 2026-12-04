package org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme


@Composable
fun SettingsSwitch(
    modifier : Modifier = Modifier
        .fillMaxWidth()
        .padding(
            start = 16.dp,
            end = 16.dp,
            top = 20.dp,
            bottom = 20.dp
        ),
    titletext: String,
    infotext: String?,
    switchchecked: Boolean,
    onSwitchChange : (Boolean) -> Unit,
    icon: ImageVector?,
    enabled: Boolean = true,
    /** Long titles (German / Italian) wrap to a second line, longer ones end in "…". */
    titleMaxLines: Int = 2,
    ){
    val contentAlpha = if (enabled) 1f else 0.38f

    //Quer umme a row
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically

    ){
        icon?.let {
            Icon(
                contentDescription = titletext,
                modifier = Modifier.size(35.dp),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f * contentAlpha),
                imageVector = icon
            )

            Spacer(modifier = Modifier.width(24.dp))
        }



        //In da row an titel und drunta a info
        Column(
            modifier = Modifier
                .weight(1f)
        ) {
            Text(
                text = titletext,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
                color = LocalContentColor.current.copy(alpha = contentAlpha)
            )

            infotext?.let {
                Text(
                    text = infotext,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalContentColor.current.copy(alpha = 0.65f * contentAlpha)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Switch(
            checked = switchchecked,
            enabled = enabled,
            onCheckedChange = {
                onSwitchChange(it)
            }

        )
    }
}

@Preview(
    showBackground = true
)
@Composable
private fun SettingsSwitchPreview(

){
    SchneaggchatTheme {
        SettingsSwitch(
            titletext = "Use markdown",
            infotext = "Blabla es wird din gerät w3ru2p3rnbpfis7dhfciubfpasubiusdbzvouszbevuowszrbvoueszrbfguepzrbgvoaeuzrbg0e8zrghaueozrbgtöta und es crasht oft",
            switchchecked = false,
            onSwitchChange = {},
            icon = Icons.Default.Delete
        )
    }

}