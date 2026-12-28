package org.lerchenflo.schneaggchatv3mp.games.presentation.live

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.games.domain.live.BOT_COUNT_SETTING
import org.lerchenflo.schneaggchatv3mp.games.domain.live.isContractOn
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveLobby
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveSettingKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveSettingSpec
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveVisibility
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RacerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.switchedContract
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock.title
import org.lerchenflo.schneaggchatv3mp.sharedUi.pickers.ValueSlider
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_no
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_all_games
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_games
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_games_description
import schneaggchatv3mp.composeapp.generated.resources.live_tarock_games_without
import schneaggchatv3mp.composeapp.generated.resources.live_visibility_title
import schneaggchatv3mp.composeapp.generated.resources.live_yes

/** Their values say nothing without the title beside them, such as "Automatic". */
private val SETTINGS_NOT_IN_SUMMARY = setOf(
    "teamCount", "teamAssignment", "zone", "respawn", "mapSize", "firstRoundTrumpOnly",
    "undercovers", "mrWhites", "mrWhiteTip", "clueSeconds", "voteSeconds",
)

private val MAX_ANSWER_TIME = 2.seconds

/** The own values of a lobby in one line, e.g. "Everyone, German, Rounds 3, 60 s". A bare number says nothing without its title. */
@Composable
internal fun settingsSummary(state: LiveGamesState, lobby: LiveLobby): String {
    val (contractSpecs, specs) = state.lobbyGame?.settings.orEmpty().partition { it.switchedContract != null }
    val values = specs.filter { it.key !in SETTINGS_NOT_IN_SUMMARY && lobby.isNeeded(it.key) }.mapNotNull { spec ->
        val value = lobby.settings[spec.key].orEmpty()
        when (spec.kind) {
            LiveSettingKind.CHOICE -> {
                val label = settingOptionLabel(spec.key, value, state.regions)
                if (label.toIntOrNull() == null) label else "${settingTitle(spec.key)} $label"
            }
            LiveSettingKind.BOOL -> if (value.toBoolean()) settingTitle(spec.key) else null
        }
    }
    return (listOf(stringResource(lobby.visibility.label)) + values + listOfNotNull(gamesSwitchedOff(contractSpecs, lobby))).joinToString()
}

/**
 * "Without Zwiccolo, Bettler", null when everything can be played.
 * Keywords: games, switched, off, lobby, summary, tarock
 */
@Composable
private fun gamesSwitchedOff(contractSpecs: List<LiveSettingSpec>, lobby: LiveLobby): String? {
    val names = contractSpecs.filterNot { it.isContractOn(lobby.settings) }.mapNotNull { it.switchedContract?.title }
    return if (names.isEmpty()) null else stringResource(Res.string.live_tarock_games_without, names.joinToString())
}

/** False for a setting that changes nothing together with the other ones. */
private fun LiveLobby.isNeeded(setting: String): Boolean = when (setting) {
    "teamCount", "teamAssignment" -> settings["mode"] != "SOLO"
    "mrWhiteTip" -> settings["mrWhites"] != "0"
    "minBid", "seats" -> settings["variant"] == "STEIGERN"
    "noTrump" -> settings["variant"] != "STEIGERN"
    "seconds" -> settings["mode"] == RunnerMode.POINTS.name
    KILOMETERS_SETTING -> settings["mode"] == RacerMode.FINISH.name
    "firstRoundTrumpOnly" -> settings["variant"] != "STEIGERN" && settings["noTrump"].toBoolean()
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
    val (contractSpecs, specs) = state.lobbyGame?.settings.orEmpty().filter { lobby.isNeeded(it.key) }.partition { it.switchedContract != null }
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
                HostSetting(spec = spec, value = lobby.settings[spec.key].orEmpty(), regions = state.regions, freeSeats = state.freeSeats, onAction = onAction)
            }
            if (contractSpecs.isNotEmpty()) {
                TarockGamesRow(specs = contractSpecs, lobby = lobby, onChange = { spec, isOn -> onAction(LiveGamesAction.OnSettingChange(spec, isOn.toString())) })
            }
        } else {
            ValueRow(title = stringResource(Res.string.live_visibility_title), value = stringResource(lobby.visibility.label))
            specs.forEach { spec ->
                ValueRow(title = settingTitle(spec.key), value = settingValue(spec, lobby.settings[spec.key].orEmpty(), state.regions))
            }
            if (contractSpecs.isNotEmpty()) {
                ValueRow(title = stringResource(Res.string.live_tarock_games), value = gamesSwitchedOff(contractSpecs, lobby) ?: stringResource(Res.string.live_tarock_all_games))
            }
        }
    }
}

@Composable
private fun HostSetting(
    spec: LiveSettingSpec,
    value: String,
    regions: List<SchneaggguessRegion>,
    freeSeats: Int,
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
        spec.key == BOT_COUNT_SETTING -> SliderRow(
            title = title,
            description = settingDescription(spec.key),
            max = minOf(freeSeats, spec.options.lastIndex),
            selected = value.toIntOrNull() ?: 0,
            onSelect = { onAction(LiveGamesAction.OnSettingChange(spec, it.toString())) },
        )
        spec.isNumberRange -> NumberRow(
            title = title,
            options = spec.options,
            selected = value,
            onSelect = { onAction(LiveGamesAction.OnSettingChange(spec, it)) },
        )
        // One option is no choice
        spec.options.size > 1 -> ChoiceRow(
            title = title,
            description = settingDescription(spec.key),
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
    description: String? = null,
) {
    Column {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        if (description != null) {
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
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

/**
 * Every game of Tarock the host can switch off, close together because there are so many.
 * Keywords: tarock, games, chips, host, lobby, settings
 */
@Composable
private fun TarockGamesRow(specs: List<LiveSettingSpec>, lobby: LiveLobby, onChange: (LiveSettingSpec, Boolean) -> Unit) {
    Column {
        Text(text = stringResource(Res.string.live_tarock_games), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = stringResource(Res.string.live_tarock_games_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            specs.forEach { spec ->
                val isOn = spec.isContractOn(lobby.settings)
                FilterChip(selected = isOn, onClick = { onChange(spec, !isOn) }, label = { Text(spec.switchedContract?.title.orEmpty()) })
            }
        }
    }
}

/** What the user has just chosen, until the server's [selected] is the same. It may also refuse the choice. */
@Composable
private fun <T : Any> rememberPendingChoice(selected: T): MutableState<T?> {
    val pending = remember { mutableStateOf<T?>(null) }
    LaunchedEffect(pending.value, selected) {
        if (pending.value != selected) delay(MAX_ANSWER_TIME)
        pending.value = null
    }
    return pending
}

/** From 0 to [max]. Only where the finger lets go is sent. */
@Composable
private fun SliderRow(title: String, description: String?, max: Int, selected: Int, onSelect: (Int) -> Unit) {
    var dragged by remember { mutableStateOf<Int?>(null) }
    var pending by rememberPendingChoice(selected)
    val shown = (dragged ?: pending ?: selected).coerceAtMost(max)
    Column {
        ValueRow(title = title, value = shown.toString())
        if (description != null) {
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Without a free seat there is nothing to choose
        if (max > 0) {
            ValueSlider(
                value = shown.toFloat(),
                onValueChange = { dragged = it.roundToInt() },
                valueRange = 0f..max.toFloat(),
                steps = max - 1,
                colors = quietSliderColors(),
                onValueChangeFinished = {
                    dragged?.let {
                        pending = it
                        onSelect(it)
                    }
                    dragged = null
                },
            )
        }
    }
}

/** The empty part looks empty in every theme, and up to 49 steps need no dots. */
@Composable
private fun quietSliderColors() = SliderDefaults.colors(
    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    activeTickColor = Color.Transparent,
    inactiveTickColor = Color.Transparent,
)

/** One step down or up through [options]. While the answers to quick taps still come in, the last tapped number stays. */
@Composable
private fun NumberRow(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    var tapped by rememberPendingChoice(selected)
    val shown = tapped ?: selected
    val index = options.indexOf(shown)
    fun showOption(newIndex: Int) {
        tapped = options[newIndex]
        onSelect(options[newIndex])
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        IconButton(onClick = { showOption(index - 1) }, enabled = index > 0) {
            Icon(imageVector = Icons.Default.Remove, contentDescription = "$title -")
        }
        Text(
            text = shown,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 56.dp),
        )
        IconButton(onClick = { showOption(index + 1) }, enabled = index < options.lastIndex) {
            Icon(imageVector = Icons.Default.Add, contentDescription = "$title +")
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
private fun NumberRowPreview() {
    SchneaggchatTheme { NumberRow(title = "Play to", options = (500..2000 step 50).map { it.toString() }, selected = "1000", onSelect = {}) }
}

@Preview
@Composable
private fun SliderRowPreview() {
    SchneaggchatTheme { SliderRow(title = "Bots", description = "Take the free seats", max = 7, selected = 3, onSelect = {}) }
}

@Preview
@Composable
private fun LiveSettingsPreview() {
    val state = previewLobbyState()
    SchneaggchatTheme { state.lobby?.let { LiveSettings(state = state, lobby = it, onAction = {}) } }
}
