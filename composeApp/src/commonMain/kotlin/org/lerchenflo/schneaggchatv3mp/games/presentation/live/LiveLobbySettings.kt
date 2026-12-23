package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveSettingKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveSettingSpec
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveVisibility
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_no
import schneaggchatv3mp.composeapp.generated.resources.live_visibility_title
import schneaggchatv3mp.composeapp.generated.resources.live_yes

/** Their values say nothing without the title beside them, such as "Automatic". */
private val SETTINGS_NOT_IN_SUMMARY = setOf(
    "teamCount", "teamAssignment", "zone", "respawn", "mapSize",
    "undercovers", "mrWhites", "mrWhiteTip", "clueSeconds", "voteSeconds",
)

/** The own values of a lobby in one line, e.g. "Everyone, German, Rounds 3, 60 s". A bare number says nothing without its title. */
@Composable
internal fun settingsSummary(state: LiveGamesState, lobby: LiveLobby): String {
    val values = state.lobbyGame?.settings.orEmpty().filter { it.key !in SETTINGS_NOT_IN_SUMMARY }.mapNotNull { spec ->
        val value = lobby.settings[spec.key].orEmpty()
        when (spec.kind) {
            LiveSettingKind.CHOICE -> {
                val label = settingOptionLabel(spec.key, value, state.regions)
                if (label.toIntOrNull() == null) label else "${settingTitle(spec.key)} $label"
            }
            LiveSettingKind.BOOL -> if (value.toBoolean()) settingTitle(spec.key) else null
        }
    }
    return (listOf(stringResource(lobby.visibility.label)) + values).joinToString()
}

/** False for a setting that changes nothing together with the other ones. */
private fun LiveLobby.isNeeded(setting: String): Boolean = when (setting) {
    "teamCount", "teamAssignment" -> settings["mode"] != "SOLO"
    "mrWhiteTip" -> settings["mrWhites"] != "0"
    else -> true
}

/** Who may join, and every setting the server's catalog has for the game. Only the host changes them. */
@Composable
internal fun LiveSettings(
    state: LiveGamesState,
    lobby: LiveLobby,
    onAction: (LiveGamesAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val specs = state.lobbyGame?.settings.orEmpty().filter { lobby.isNeeded(it.key) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (state.isHost) {
            ChoiceRow(
                title = stringResource(Res.string.live_visibility_title),
                options = LiveVisibility.entries,
                selected = lobby.visibility,
                label = { stringResource(it.label) },
                onSelect = { onAction(LiveGamesAction.OnVisibilityChange(it)) },
            )
            specs.forEach { spec ->
                HostSetting(spec = spec, value = lobby.settings[spec.key].orEmpty(), regions = state.regions, onAction = onAction)
            }
        } else {
            ValueRow(title = stringResource(Res.string.live_visibility_title), value = stringResource(lobby.visibility.label))
            specs.forEach { spec ->
                ValueRow(title = settingTitle(spec.key), value = settingValue(spec, lobby.settings[spec.key].orEmpty(), state.regions))
            }
        }
    }
}

@Composable
private fun HostSetting(
    spec: LiveSettingSpec,
    value: String,
    regions: List<SchneaggguessRegion>,
    onAction: (LiveGamesAction) -> Unit,
) {
    val title = settingTitle(spec.key)
    when {
        spec.key == REGION_SETTING -> ValueRow(
            title = title,
            value = settingValue(spec, value, regions),
            onClick = { onAction(LiveGamesAction.OnSheetOpen(LiveSheet.REGION)) },
        )
        spec.kind == LiveSettingKind.BOOL -> SwitchRow(
            title = title,
            description = settingDescription(spec.key),
            isChecked = value.toBoolean(),
            onCheckedChange = { onAction(LiveGamesAction.OnSettingChange(spec, it.toString())) },
        )
        // One option is no choice
        spec.options.size > 1 -> ChoiceRow(
            title = title,
            options = spec.options,
            selected = value,
            label = { settingOptionLabel(spec.key, it, regions) },
            onSelect = { onAction(LiveGamesAction.OnSettingChange(spec, it)) },
        )
    }
}

@Composable
private fun settingValue(spec: LiveSettingSpec, value: String, regions: List<SchneaggguessRegion>): String = when (spec.kind) {
    LiveSettingKind.BOOL -> stringResource(if (value.toBoolean()) Res.string.live_yes else Res.string.live_no)
    LiveSettingKind.CHOICE -> settingOptionLabel(spec.key, value, regions)
}

@Composable
private fun <T> ChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { if (option != selected) onSelect(option) },
                    label = { Text(label(option)) },
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, description: String?, isChecked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = isChecked, onCheckedChange = onCheckedChange)
    }
}

/** With [onClick] it opens a list to choose from. */
@Composable
private fun ValueRow(title: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick).heightIn(min = 48.dp) else Modifier),
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview
@Composable
private fun LiveSettingsPreview() {
    val state = previewLobbyState()
    SchneaggchatTheme { state.lobby?.let { LiveSettings(state = state, lobby = it, onAction = {}) } }
}
