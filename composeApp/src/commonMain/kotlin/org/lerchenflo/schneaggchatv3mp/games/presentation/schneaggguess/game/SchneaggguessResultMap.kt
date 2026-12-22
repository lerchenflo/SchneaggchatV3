package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessPlayedRound
import org.lerchenflo.schneaggchatv3mp.settings.domain.MapStyleSetting
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_pins_all
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_pins_friends

/** A place in the layout that shows the result of some rounds on the map. */
typealias SchneaggguessResultMapSlot = @Composable (rounds: List<SchneaggguessPlayedRound>, modifier: Modifier) -> Unit

/**
 * The result of [rounds] on the [map], in the daily with the other players' guesses and a switch
 * between everyone's and friends' (plan decision 91). Without guesses of others there is no switch.
 */
@Composable
fun SchneaggguessResultMap(
    state: SchneaggguessGameState,
    mapStyle: MapStyleSetting,
    rounds: List<SchneaggguessPlayedRound>,
    map: SchneaggguessMapSlot,
    onPinFilterChange: (SchneaggguessPinFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pins = rounds.flatMap { state.playerPins[it.guess.round].orEmpty() }
    Box(modifier = modifier) {
        map(
            SchneaggguessMapContent(
                mapStyle = mapStyle,
                rounds = rounds,
                playerPins = pins.filter(state.pinFilter::shows),
                isGameOver = state.isGameOver,
            ),
            Modifier.fillMaxSize(),
        )
        if (pins.isNotEmpty()) {
            PinFilterSwitch(
                selected = state.pinFilter,
                onSelect = onPinFilterChange,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PinFilterSwitch(
    selected: SchneaggguessPinFilter,
    onSelect: (SchneaggguessPinFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = SchneaggguessPinFilter.entries
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        options.forEachIndexed { index, filter ->
            SegmentedButton(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                // Never see-through, it lies on the map
                colors = SegmentedButtonDefaults.colors(
                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Text(
                    stringResource(
                        when (filter) {
                            SchneaggguessPinFilter.ALL -> Res.string.schneaggguess_pins_all
                            SchneaggguessPinFilter.FRIENDS -> Res.string.schneaggguess_pins_friends
                        }
                    )
                )
            }
        }
    }
}
