package org.lerchenflo.schneaggchatv3mp.hobbies.presentation.myhobbies

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.app.theme.SchneaggchatTheme
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.Hobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyLevel
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyLimits
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.HobbyNames
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.OwnHobbies
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.ProfileHobby
import org.lerchenflo.schneaggchatv3mp.hobbies.domain.UserHobby
import org.lerchenflo.schneaggchatv3mp.sharedUi.badges.label
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_add
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_add_note
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_empty
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_limit_reached
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_star
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_star_limit
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_title
import schneaggchatv3mp.composeapp.generated.resources.my_hobbies_unstar
import schneaggchatv3mp.composeapp.generated.resources.remove

@Composable
fun MyHobbiesRoot(
    viewModel: MyHobbiesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MyHobbiesScreen(state = state, onAction = viewModel::onAction)
}

@Composable
fun MyHobbiesScreen(
    state: MyHobbiesState,
    onAction: (MyHobbiesAction) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ActivityTitle(
            title = stringResource(Res.string.my_hobbies_title),
            onBackClick = { onAction(MyHobbiesAction.OnBackClick) },
        )
        HorizontalDivider()

        when {
            state.isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            else -> LazyColumn(modifier = Modifier.weight(1f)) {
                item {
                    AddHobbyButton(canAddMore = state.canAddMore, onClick = { onAction(MyHobbiesAction.OnAddClick) })
                }
                if (state.rows.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(Res.string.my_hobbies_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(24.dp)
                        )
                    }
                }
                items(state.rows, key = { it.hobby.id }) { row ->
                    MyHobbyRow(row = row, canStarMore = state.canStarMore, onAction = onAction)
                    HorizontalDivider()
                }
            }
        }
    }

    MyHobbiesDialogs(state = state, onAction = onAction)
}

@Composable
private fun AddHobbyButton(canAddMore: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(16.dp)
    ) {
        Button(onClick = onClick, enabled = canAddMore) {
            Icon(imageVector = Icons.Default.Add, contentDescription = null)
            Text(text = stringResource(Res.string.my_hobbies_add), modifier = Modifier.padding(start = 8.dp))
        }
        if (!canAddMore) {
            Text(
                text = stringResource(Res.string.my_hobbies_limit_reached, HobbyLimits.MAX_HOBBIES),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** One own hobby: star, name, level (tap to change), note (tap to edit) and remove. */
@Composable
private fun MyHobbyRow(
    row: ProfileHobby,
    canStarMore: Boolean,
    onAction: (MyHobbiesAction) -> Unit,
) {
    val hobbyId = row.hobby.id
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 8.dp)
    ) {
        StarButton(
            favourite = row.favourite,
            enabled = row.favourite || canStarMore,
            onClick = { onAction(MyHobbiesAction.OnFavouriteToggle(hobbyId)) }
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = row.hobby.names.nameFor(currentAppLanguage()),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AssistChip(
                onClick = { onAction(MyHobbiesAction.OnLevelClick(hobbyId)) },
                label = { Text(text = row.level.label()) },
            )
            Text(
                text = row.note ?: stringResource(Res.string.my_hobbies_add_note),
                style = MaterialTheme.typography.bodySmall,
                color = if (row.note == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().clickable { onAction(MyHobbiesAction.OnNoteClick(hobbyId)) }.padding(vertical = 4.dp)
            )
        }

        IconButton(onClick = { onAction(MyHobbiesAction.OnRemoveClick(hobbyId)) }) {
            Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(Res.string.remove))
        }
    }
}

/** Star toggle; a hobby can't be starred once [HobbyLimits.MAX_FAVOURITES] are. */
@Composable
internal fun StarButton(favourite: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val description = when {
        favourite -> stringResource(Res.string.my_hobbies_unstar)
        enabled -> stringResource(Res.string.my_hobbies_star)
        else -> stringResource(Res.string.my_hobbies_star_limit, HobbyLimits.MAX_FAVOURITES)
    }
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = if (favourite) Icons.Default.Star else Icons.Default.StarBorder,
            contentDescription = description,
            tint = if (favourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MyHobbiesScreenPreview() {
    fun hobby(id: String, name: String) =
        Hobby(id = id, parentId = "sport", names = HobbyNames(name, null, null, null), forHobbies = null, forEvents = null)
    val motorcycling = UserHobby("motorcycling", HobbyLevel.BEGINNER, note = "only supermoto", favourite = true)
    val skiing = UserHobby("skiing", HobbyLevel.PRO, note = null, favourite = false)
    SchneaggchatTheme {
        MyHobbiesScreen(
            state = MyHobbiesState(
                ownHobbies = OwnHobbies(listOf(motorcycling, skiing)),
                rows = listOf(
                    ProfileHobby(hobby("motorcycling", "Motorcycling"), motorcycling.level, motorcycling.note, favourite = true, sharedWithViewer = false),
                    ProfileHobby(hobby("skiing", "Skiing"), skiing.level, skiing.note, favourite = false, sharedWithViewer = false),
                ),
                isLoading = false,
            ),
            onAction = {},
        )
    }
}
