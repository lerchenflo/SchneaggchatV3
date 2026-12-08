package org.lerchenflo.schneaggchatv3mp.settings.presentation.appearancesettings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.app.navigation.TOP_LEVEL_DESTINATIONS
import org.lerchenflo.schneaggchatv3mp.app.navigation.route
import org.lerchenflo.schneaggchatv3mp.settings.domain.DEFAULT_NAVIGATION_BAR
import org.lerchenflo.schneaggchatv3mp.settings.domain.NavigationBarEntry
import org.lerchenflo.schneaggchatv3mp.settings.domain.NavigationBarScreen
import org.lerchenflo.schneaggchatv3mp.settings.domain.canHide
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsOption
import org.lerchenflo.schneaggchatv3mp.sharedUi.buttons.ReorderHandle
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.cancel
import schneaggchatv3mp.composeapp.generated.resources.navigation_bar
import schneaggchatv3mp.composeapp.generated.resources.navigation_bar_info
import schneaggchatv3mp.composeapp.generated.resources.navigation_bar_start_screen
import schneaggchatv3mp.composeapp.generated.resources.restore_defaults
import schneaggchatv3mp.composeapp.generated.resources.route_reorder
import schneaggchatv3mp.composeapp.generated.resources.save
import sh.calvin.reorderable.ReorderableColumn

/** Settings row for the bottom navigation: shows the visible screens in order, a tap opens the editor. */
@Composable
fun NavigationBarSetting(
    navigationBar: List<NavigationBarEntry>,
    onSave: (List<NavigationBarEntry>) -> Unit,
    onRestoreDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    SettingsOption(
        icon = Icons.Default.SwapHoriz,
        text = stringResource(Res.string.navigation_bar),
        subtext = navigationBar
            .filter { it.visible }
            .mapNotNull { TOP_LEVEL_DESTINATIONS[it.screen.route]?.title }
            .map { stringResource(it) }
            .joinToString(", "),
        onClick = { showDialog = true },
        modifier = modifier
    )

    if (showDialog) {
        NavigationBarDialog(
            navigationBar = navigationBar,
            onSave = onSave,
            onRestoreDefaults = onRestoreDefaults,
            onDismiss = { showDialog = false }
        )
    }
}

/**
 * Sorts the screens and switches them on and off. Like the quick reactions, edits only touch a draft
 * until save, and restoring the defaults clears the stored bar instead of writing a copy of it, so the
 * user keeps following the defaults of later versions.
 */
@Composable
private fun NavigationBarDialog(
    navigationBar: List<NavigationBarEntry>,
    onSave: (List<NavigationBarEntry>) -> Unit,
    onRestoreDefaults: () -> Unit,
    onDismiss: () -> Unit,
) {
    val draft = remember { navigationBar.toMutableStateList() }
    var restoreDefaults by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(Res.string.navigation_bar)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(Res.string.navigation_bar_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.size(12.dp))

                NavigationBarList(draft = draft, onEdited = { restoreDefaults = false })

                TextButton(
                    onClick = {
                        draft.clear()
                        draft.addAll(DEFAULT_NAVIGATION_BAR)
                        restoreDefaults = true
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(text = stringResource(Res.string.restore_defaults))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (restoreDefaults) onRestoreDefaults() else onSave(draft.toList())
                    onDismiss()
                }
            ) {
                Text(text = stringResource(Res.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.cancel))
            }
        }
    )
}

@Composable
private fun NavigationBarList(
    draft: SnapshotStateList<NavigationBarEntry>,
    onEdited: () -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current

    // A copy of the list, see QuickReactionsSetting: ReorderableColumn keys its drag state on it
    ReorderableColumn(
        list = draft.toList(),
        onMove = { hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) },
        onSettle = { from, to ->
            draft.add(to, draft.removeAt(from))
            onEdited()
        },
    ) { index, entry, _ ->
        ReorderableItem(modifier = Modifier.fillMaxWidth()) {
            NavigationBarRow(
                entry = entry,
                canHide = draft.canHide(entry.screen),
                onVisibleChange = { visible ->
                    draft[index] = entry.copy(visible = visible)
                    onEdited()
                },
                dragHandle = { ReorderHandle(contentDescription = stringResource(Res.string.route_reorder)) }
            )
        }
    }
}

@Composable
private fun NavigationBarRow(
    entry: NavigationBarEntry,
    canHide: Boolean,
    onVisibleChange: (Boolean) -> Unit,
    dragHandle: @Composable () -> Unit,
) {
    val destination = TOP_LEVEL_DESTINATIONS[entry.screen.route] ?: return
    val title = stringResource(destination.title)
    val isStartScreen = entry.screen == NavigationBarScreen.CHATS

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (entry.visible) destination.selectedIcon else destination.unselectedIcon,
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (isStartScreen) {
                Text(
                    text = stringResource(Res.string.navigation_bar_start_screen),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!isStartScreen) {
            Switch(
                checked = entry.visible,
                onCheckedChange = onVisibleChange,
                enabled = !entry.visible || canHide,
                modifier = Modifier.semantics { contentDescription = title }
            )
        }

        dragHandle()
    }
}
