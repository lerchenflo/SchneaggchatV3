package org.lerchenflo.schneaggchatv3mp.games.presentation.recap.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.CommonHobbiesUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.RankedRowUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.RecapUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.RecapPageTheme
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.RecapPageThemes
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.recap_hobbies_count
import schneaggchatv3mp.composeapp.generated.resources.recap_hobbies_label
import schneaggchatv3mp.composeapp.generated.resources.recap_hobbies_shared_label
import schneaggchatv3mp.composeapp.generated.resources.recap_hobbies_title

private const val MAX_FRIENDS = 3

/** The friends with the most hobbies in common, then what the user shares with the first of them. */
@Composable
fun RecapCommonHobbiesPage(recap: RecapUi, visible: Boolean) {
    val theme = RecapPageThemes.CommonHobbies
    val friends = recap.commonHobbies.take(MAX_FRIENDS)

    RecapPage(theme = theme, visible = visible) {
        RevealItem(visible, 0) {
            RecapHeadline(text = stringResource(Res.string.recap_hobbies_title), color = theme.accent)
        }
        Spacer(Modifier.height(12.dp))
        RevealItem(visible, 1) {
            RecapBody(
                text = stringResource(Res.string.recap_hobbies_label),
                color = theme.onBackground.copy(alpha = 0.8f),
                fontSize = 18.sp
            )
        }
        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            friends.forEachIndexed { index, friend ->
                RevealItem(visible, index + 2) {
                    RankRow(
                        row = RankedRowUi(rank = index + 1, username = friend.friendName, count = friend.count, isMe = false),
                        valueText = stringResource(Res.string.recap_hobbies_count, formatCount(friend.count)),
                        theme = theme
                    )
                }
            }
        }

        friends.firstOrNull()?.takeIf { it.tagNames.isNotEmpty() }?.let { best ->
            Spacer(Modifier.height(28.dp))
            RevealItem(visible, friends.size + 2) {
                SharedHobbies(friend = best, theme = theme)
            }
        }
    }
}

@Composable
private fun SharedHobbies(friend: CommonHobbiesUi, theme: RecapPageTheme) {
    val language = currentAppLanguage()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RecapEyebrow(text = stringResource(Res.string.recap_hobbies_shared_label, friend.friendName), color = theme.secondary)
        PillFlow(pills = friend.tagNames.map { it.nameFor(language) }, theme = theme)
    }
}
