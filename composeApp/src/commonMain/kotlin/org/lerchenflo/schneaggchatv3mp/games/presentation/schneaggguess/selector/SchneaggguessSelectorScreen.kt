package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.RegionLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.games_schneaggguess_title
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_continent
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_country
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_district
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_municipality
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_state
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_world
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_no_regions
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_region_list
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_retry

@Composable
fun SchneaggguessSelectorRoot(
    onBackClick: () -> Unit,
    viewModel: SchneaggguessSelectorViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SchneaggguessSelectorScreen(
        state = state,
        onAction = viewModel::onAction,
        onBackClick = onBackClick,
    )
}

@Composable
fun SchneaggguessSelectorScreen(
    state: SchneaggguessSelectorState,
    onAction: (SchneaggguessSelectorAction) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        ActivityTitle(
            title = stringResource(Res.string.games_schneaggguess_title),
            onBackClick = onBackClick,
            actions = {
                if (state.regionsByLevel.isNotEmpty()) {
                    IconButton(onClick = { onAction(SchneaggguessSelectorAction.OnRegionListClick) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = stringResource(Res.string.schneaggguess_region_list),
                        )
                    }
                }
            },
        )

        when {
            state.isLoading || state.mapStyle == null -> CenteredBox { CircularProgressIndicator() }
            state.loadError != null -> LoadError(
                error = state.loadError,
                onRetryClick = { onAction(SchneaggguessSelectorAction.OnRetryClick) },
            )
            state.regionsByLevel.isEmpty() -> CenteredBox {
                Text(stringResource(Res.string.schneaggguess_no_regions))
            }
            else -> SchneaggguessSelectorMap(
                mapStyle = state.mapStyle,
                regionsByLevel = state.regionsByLevel,
                conquestTiers = state.conquestTiers,
                selectedRegion = state.selectedRegion,
                cameraFit = state.cameraFit,
                onAction = onAction,
            )
        }
    }

    if (state.isRegionListOpen) {
        RegionListSheet(
            regionsByLevel = state.regionsByLevel,
            onRegionClick = { onAction(SchneaggguessSelectorAction.OnListRegionClick(it)) },
            onDismiss = { onAction(SchneaggguessSelectorAction.OnRegionListDismiss) },
        )
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        content()
    }
}

@Composable
private fun LoadError(error: UiText, onRetryClick: () -> Unit) {
    CenteredBox {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = error.asString(), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetryClick) {
                Text(stringResource(Res.string.schneaggguess_retry))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RegionListSheet(
    regionsByLevel: Map<RegionLevel, List<SchneaggguessRegion>>,
    onRegionClick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        RegionList(regionsByLevel = regionsByLevel, onRegionClick = onRegionClick)
    }
}

@Composable
private fun RegionList(
    regionsByLevel: Map<RegionLevel, List<SchneaggguessRegion>>,
    onRegionClick: (String) -> Unit,
) {
    val language = currentAppLanguage()
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        regionsByLevel.forEach { (level, regions) ->
            item(key = "level_${level.name}") {
                Text(
                    text = stringResource(level.title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 16.dp, bottom = 4.dp)
                        .semantics { heading() },
                )
            }
            items(regions, key = { it.id }) { region ->
                ListItem(
                    headlineContent = { Text(region.localizedName(language)) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier.clickable { onRegionClick(region.id) },
                )
            }
        }
    }
}

private val RegionLevel.title: StringResource
    get() = when (this) {
        RegionLevel.WORLD -> Res.string.schneaggguess_level_world
        RegionLevel.CONTINENT -> Res.string.schneaggguess_level_continent
        RegionLevel.COUNTRY -> Res.string.schneaggguess_level_country
        RegionLevel.STATE -> Res.string.schneaggguess_level_state
        RegionLevel.DISTRICT -> Res.string.schneaggguess_level_district
        RegionLevel.MUNICIPALITY -> Res.string.schneaggguess_level_municipality
    }
