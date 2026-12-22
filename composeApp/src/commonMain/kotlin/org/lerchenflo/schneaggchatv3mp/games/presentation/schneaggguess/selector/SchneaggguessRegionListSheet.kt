package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import kotlinx.coroutines.launch
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.RegionLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_continent
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_country
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_district
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_municipality
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_town
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_state
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_level_world
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_no_region_found
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_region_search

/** Every region by level, also the World and the small ones that are hard to tap on the map. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchneaggguessRegionListSheet(
    regionsByLevel: Map<RegionLevel, List<SchneaggguessRegion>>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onRegionClick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val language = currentAppLanguage()
    val shownRegions = remember(regionsByLevel, searchQuery, language) {
        regionsByLevel.matchingName(searchQuery, language)
    }

    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        // The results end above the keyboard; always full height, or the sheet would jump with every letter
        Column(modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text(stringResource(Res.string.schneaggguess_region_search)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                // Half open, the keyboard would cover all results
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) scope.launch { sheetState.expand() } },
            )
            if (shownRegions.isEmpty()) {
                Text(
                    text = stringResource(Res.string.schneaggguess_no_region_found),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                RegionList(regionsByLevel = shownRegions, language = language, onRegionClick = onRegionClick)
            }
        }
    }
}

@Composable
private fun RegionList(
    regionsByLevel: Map<RegionLevel, List<SchneaggguessRegion>>,
    language: LanguageSetting,
    onRegionClick: (String) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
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
                    onClick = { onRegionClick(region.id) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                ) {
                    Text(region.localizedName(language))
                }
            }
        }
    }
}

private fun Map<RegionLevel, List<SchneaggguessRegion>>.matchingName(
    query: String,
    language: LanguageSetting,
): Map<RegionLevel, List<SchneaggguessRegion>> {
    val trimmedQuery = query.trim()
    if (trimmedQuery.isEmpty()) return this
    return mapValues { (_, regions) ->
        regions.filter { it.localizedName(language).contains(trimmedQuery, ignoreCase = true) }
    }.filterValues { it.isNotEmpty() }
}

private val RegionLevel.title: StringResource
    get() = when (this) {
        RegionLevel.WORLD -> Res.string.schneaggguess_level_world
        RegionLevel.CONTINENT -> Res.string.schneaggguess_level_continent
        RegionLevel.COUNTRY -> Res.string.schneaggguess_level_country
        RegionLevel.STATE -> Res.string.schneaggguess_level_state
        RegionLevel.DISTRICT -> Res.string.schneaggguess_level_district
        RegionLevel.MUNICIPALITY -> Res.string.schneaggguess_level_municipality
        RegionLevel.TOWN -> Res.string.schneaggguess_level_town
    }
