package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.app.theme.readableOn
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.ConquestTier
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.RegionLevel
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.RegionTreeRow
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SCHNEAGGGUESS_DAILY_REGION_ID
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegion
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRegionOverview
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.matchingName
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.pathTo
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.toTreeRows
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_no_region_found
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_region_hide_smaller
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_region_search
import schneaggchatv3mp.composeapp.generated.resources.schneaggguess_region_show_smaller

private val INDENT_PER_LEVEL = 16.dp

/** Picks a region in a sheet, for the settings of an online game. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchneaggguessRegionListSheet(
    regionsByLevel: Map<RegionLevel, List<SchneaggguessRegion>>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onRegionClick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val scope = rememberCoroutineScope()
    val regions = remember(regionsByLevel) { regionsByLevel.values.flatten() }
    var expandedIds by rememberExpandedRegionIds(regions)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        SchneaggguessRegionList(
            regions = regions,
            overviews = null,
            expandedIds = expandedIds,
            onExpandedIdsChange = { expandedIds = it },
            searchQuery = searchQuery,
            onSearchQueryChange = onSearchQueryChange,
            onRegionClick = onRegionClick,
            // A sheet is its own window, the app's keyboard padding doesn't reach it
            modifier = Modifier.imePadding(),
            // Half open, the keyboard would cover all results
            searchModifier = Modifier.onFocusChanged { if (it.isFocused) scope.launch { sheetState.expand() } },
        )
    }
}

/** The opened regions of a list. At first everything down to Vorarlberg with its districts is open. */
@Composable
fun rememberExpandedRegionIds(regions: List<SchneaggguessRegion>): MutableState<Set<String>> = rememberSaveable {
    mutableStateOf(regions.pathTo(SCHNEAGGGUESS_DAILY_REGION_ID).map { it.id }.toSet())
}

/** Every region, each inside the bigger one it belongs to, with a search on top. [overviews]: null hides the own places. */
@Composable
fun SchneaggguessRegionList(
    regions: List<SchneaggguessRegion>,
    overviews: Map<String, SchneaggguessRegionOverview>?,
    expandedIds: Set<String>,
    onExpandedIdsChange: (Set<String>) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onRegionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    searchModifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(stringResource(Res.string.schneaggguess_region_search)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = searchModifier.fillMaxWidth(),
        )
        if (searchQuery.isBlank()) {
            RegionTree(regions, overviews, expandedIds, onExpandedIdsChange, onRegionClick)
        } else {
            FoundRegions(regions, overviews, searchQuery, onRegionClick)
        }
    }
}

@Composable
private fun RegionTree(
    regions: List<SchneaggguessRegion>,
    overviews: Map<String, SchneaggguessRegionOverview>?,
    expandedIds: Set<String>,
    onExpandedIdsChange: (Set<String>) -> Unit,
    onRegionClick: (String) -> Unit,
) {
    val language = currentAppLanguage()
    val rows = remember(regions, expandedIds, language) { regions.toTreeRows(expandedIds, language) }
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(rows, key = { it.region.id }) { row ->
            RegionRow(
                name = row.region.localizedName(language),
                ownPlace = overviews?.let { { OwnPlace(it[row.region.id]) } },
                onClick = { onRegionClick(row.region.id) },
                modifier = Modifier.animateItem().padding(start = INDENT_PER_LEVEL * row.depth),
            ) {
                if (row.hasSmallerRegions) {
                    ExpandButton(row = row, onClick = { onExpandedIdsChange(if (row.isExpanded) expandedIds - row.region.id else expandedIds + row.region.id) })
                }
            }
        }
    }
}

@Composable
private fun FoundRegions(
    regions: List<SchneaggguessRegion>,
    overviews: Map<String, SchneaggguessRegionOverview>?,
    searchQuery: String,
    onRegionClick: (String) -> Unit,
) {
    val language = currentAppLanguage()
    val found = remember(regions, searchQuery, language) { regions.matchingName(searchQuery, language) }
    if (found.isEmpty()) {
        Text(
            text = stringResource(Res.string.schneaggguess_no_region_found),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 24.dp),
        )
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(found, key = { it.id }) { region ->
            RegionRow(
                name = region.localizedName(language),
                ownPlace = overviews?.let { { OwnPlace(it[region.id]) } },
                onClick = { onRegionClick(region.id) },
                // Tells a town from the municipality with the same name
                place = regions.pathTo(region.id).dropLast(1).joinToString(" › ") { it.localizedName(language) },
            )
        }
    }
}

@Composable
private fun RegionRow(
    name: String,
    ownPlace: (@Composable () -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    place: String = "",
    trailing: @Composable () -> Unit = {},
) {
    ListItem(
        onClick = onClick,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
        leadingContent = ownPlace,
        supportingContent = place.takeIf { it.isNotEmpty() }?.let { { Text(it) } },
        trailingContent = trailing,
        modifier = modifier,
    ) {
        Text(name)
    }
}

/** "#1" in the color the region has on the map, only the dot without a game there. */
@Composable
private fun OwnPlace(overview: SchneaggguessRegionOverview?) {
    val rank = overview?.myRank
    // The same width for both, so the names stand below each other
    Box(modifier = Modifier.widthIn(min = 32.dp), contentAlignment = Alignment.Center) {
        if (rank == null) {
            ConquestTierDot(ConquestTier.NOT_PLAYED)
        } else {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.titleMedium,
                color = conquestTierColors().getValue(overview.conquestTier)
                    .readableOn(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.onBackground),
            )
        }
    }
}

@Composable
private fun ExpandButton(row: RegionTreeRow, onClick: () -> Unit) {
    val rotation by animateFloatAsState(if (row.isExpanded) 180f else 0f)
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Default.ExpandMore,
            contentDescription = stringResource(
                if (row.isExpanded) Res.string.schneaggguess_region_hide_smaller else Res.string.schneaggguess_region_show_smaller
            ),
            modifier = Modifier.rotate(rotation),
        )
    }
}

@Preview
@Composable
private fun SchneaggguessRegionListPreview() {
    fun region(id: String, parentId: String?, level: RegionLevel, name: String) =
        SchneaggguessRegion(id = id, parentId = parentId, level = level, names = mapOf("en" to name), outline = null, diagonalMeters = 0)
    fun overview(id: String, rank: Int) = SchneaggguessRegionOverview(
        regionId = id, myBestScore = 20_000, myBestTimeMillis = null, myRank = rank, playerCount = 12, kingUserId = null, kingScore = null,
    )
    val regions = listOf(
        region("world", null, RegionLevel.WORLD, "World"),
        region("asia", "world", RegionLevel.CONTINENT, "Asia"),
        region("europe", "world", RegionLevel.CONTINENT, "Europe"),
        region("AT", "europe", RegionLevel.COUNTRY, "Austria"),
        region("CH", "europe", RegionLevel.COUNTRY, "Switzerland"),
        region(SCHNEAGGGUESS_DAILY_REGION_ID, "AT", RegionLevel.STATE, "Vorarlberg"),
        region("AT-802", SCHNEAGGGUESS_DAILY_REGION_ID, RegionLevel.DISTRICT, "Bregenz"),
    )
    SchneaggchatTheme {
        SchneaggguessRegionList(
            regions = regions,
            overviews = mapOf(
                "AT" to overview("AT", rank = 1),
                SCHNEAGGGUESS_DAILY_REGION_ID to overview(SCHNEAGGGUESS_DAILY_REGION_ID, rank = 5),
            ),
            expandedIds = setOf("world", "europe", "AT", SCHNEAGGGUESS_DAILY_REGION_ID),
            onExpandedIdsChange = {},
            searchQuery = "",
            onSearchQueryChange = {},
            onRegionClick = {},
        )
    }
}
