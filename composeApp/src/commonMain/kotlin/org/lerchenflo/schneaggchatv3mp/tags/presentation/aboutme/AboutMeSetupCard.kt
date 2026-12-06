package org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage

/**
 * The privacy setup's tags card (D9 in `plans/PRIVACY_SETUP_PLAN.md`): the own tags and "Add tag",
 * which opens the same picker and dialogs as the About me screen. Handed to the setup by the app's
 * navigation, so the settings feature doesn't depend on this one.
 */
@Composable
fun AboutMeSetupCardRoot(viewModel: AboutMeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AboutMeSetupCard(state = state, onAction = viewModel::onAction)
}

@Composable
private fun AboutMeSetupCard(state: AboutMeState, onAction: (AboutMeAction) -> Unit) {
    val tagNames = state.sections.flatMap { section -> section.tags.map { it.tag.names.nameFor(currentAppLanguage()) } }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (tagNames.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tagNames.forEach { name -> OwnTagPill(name = name) }
            }
        }
        AddTagButton(canAddMore = state.canAddMore, onClick = { onAction(AboutMeAction.OnAddClick) })
    }

    AboutMeOverlays(state = state, onAction = onAction)
}

@Composable
private fun OwnTagPill(name: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
