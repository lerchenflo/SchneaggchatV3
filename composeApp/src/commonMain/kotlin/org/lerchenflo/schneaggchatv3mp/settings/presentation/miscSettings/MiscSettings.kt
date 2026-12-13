package org.lerchenflo.schneaggchatv3mp.settings.presentation.miscSettings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ThumbsUpDown
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import io.github.lerchenflo.taptarget.tapTarget
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.mp.KoinPlatform
import org.lerchenflo.schneaggchatv3mp.APPSTORE_TESTER_URI
import org.lerchenflo.schneaggchatv3mp.PLAYSTORE_TESTER_URI
import org.lerchenflo.schneaggchatv3mp.app.logging.formatAllLogs
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.ConfirmationDialog
import org.lerchenflo.schneaggchatv3mp.settings.presentation.SharedSettingsViewmodel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsDivider
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsOption
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsSwitch
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.scrollBottomSpace
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.device.ShareUtils
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.app_broken
import schneaggchatv3mp.composeapp.generated.resources.app_broken_are_you_sure
import schneaggchatv3mp.composeapp.generated.resources.app_broken_desc
import schneaggchatv3mp.composeapp.generated.resources.become_beta_tester
import schneaggchatv3mp.composeapp.generated.resources.become_beta_tester_desc
import schneaggchatv3mp.composeapp.generated.resources.feedback_info
import schneaggchatv3mp.composeapp.generated.resources.feedback_title
import schneaggchatv3mp.composeapp.generated.resources.misc_group_data_reset
import schneaggchatv3mp.composeapp.generated.resources.misc_group_diagnostics
import schneaggchatv3mp.composeapp.generated.resources.misc_group_feedback
import schneaggchatv3mp.composeapp.generated.resources.misc_group_media
import schneaggchatv3mp.composeapp.generated.resources.misc_settings
import schneaggchatv3mp.composeapp.generated.resources.misc_settings_logs
import schneaggchatv3mp.composeapp.generated.resources.misc_settings_reset_tour
import schneaggchatv3mp.composeapp.generated.resources.misc_settings_reset_tour_desc
import schneaggchatv3mp.composeapp.generated.resources.save_received_images_to_gallery
import schneaggchatv3mp.composeapp.generated.resources.save_received_images_to_gallery_info
import schneaggchatv3mp.composeapp.generated.resources.show_logs

@Composable
fun MiscSettings(
    modifier: Modifier = Modifier
        .fillMaxWidth(),
    miscSettingsViewModel: MiscSettingsViewModel,
    sharedSettingsViewmodel: SharedSettingsViewmodel,
    onBackClick : () -> Unit,
    navigateFeedback: () -> Unit
) {

    val currentAppVersion = koinInject<AppVersion>()

    Column {

        ActivityTitle(
            title = stringResource(Res.string.misc_settings),
            onBackClick = onBackClick
        )

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)


        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .scrollBottomSpace()
        ) {

            // Received images only go to a phone gallery (ReceivedImageGallerySaver skips Desktop)
            val showMediaGroup = currentAppVersion.isMobile()
            if (showMediaGroup) {
                SettingsDivider(
                    title = stringResource(Res.string.misc_group_media),
                    showTopDivider = false
                )

                SettingsSwitch(
                    titletext = stringResource(Res.string.save_received_images_to_gallery),
                    infotext = stringResource(Res.string.save_received_images_to_gallery_info),
                    switchchecked = miscSettingsViewModel.saveReceivedImagesToGallery,
                    onSwitchChange = { miscSettingsViewModel.updateSaveReceivedImagesToGallery(it) },
                    icon = Icons.Outlined.PhotoLibrary,
                    titleMaxLines = 2
                )
            }

            SettingsDivider(
                title = stringResource(Res.string.misc_group_feedback),
                showTopDivider = showMediaGroup
            )

            SettingsOption(
                icon = Icons.Outlined.ThumbsUpDown,
                text = stringResource(Res.string.feedback_title),
                subtext = stringResource(Res.string.feedback_info),
                onClick = navigateFeedback
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            val localUriHandler = LocalUriHandler.current

            SettingsOption(
                icon = Icons.Default.Science,
                text = stringResource(Res.string.become_beta_tester),
                subtext = stringResource(Res.string.become_beta_tester_desc),
                onClick = { localUriHandler.openUri(if (currentAppVersion.isAndroid() ) PLAYSTORE_TESTER_URI else APPSTORE_TESTER_URI) }
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            SettingsDivider(
                title = stringResource(Res.string.misc_group_diagnostics)
            )

            var showLogsDialog by remember { mutableStateOf(false) }
            SettingsOption(
                icon = Icons.AutoMirrored.Filled.List,
                text = stringResource(Res.string.misc_settings_logs),
                subtext = stringResource(Res.string.show_logs),
                onClick = {
                    showLogsDialog = true
                }
            )
            if (showLogsDialog) {
                LogsDialog(
                    logs = miscSettingsViewModel.logs,
                    onDismiss = {
                        showLogsDialog = false
                    },
                    onClearLogs = {
                        miscSettingsViewModel.onClearLogs()
                    },
                    onCopyAllLogs = { filteredLogs ->
                        val formattedLogs = formatAllLogs(filteredLogs)
                        val shareUtils = KoinPlatform.getKoin().get<ShareUtils>()
                        shareUtils.copyToClipboard(formattedLogs)
                    }
                )
            }

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            var showResetTourDialog by rememberSaveable { mutableStateOf(false) }
            SettingsOption(
                icon = Icons.Default.Replay,
                text = stringResource(Res.string.misc_settings_reset_tour),
                subtext = stringResource(Res.string.misc_settings_reset_tour_desc),
                onClick = { showResetTourDialog = true },
                modifier = Modifier.tapTarget("settings_misc_reset_tour")
            )
            if (showResetTourDialog) {
                ConfirmationDialog(
                    message = stringResource(Res.string.misc_settings_reset_tour),
                    onConfirm = {
                        miscSettingsViewModel.resetOnboardingTour()
                        showResetTourDialog = false
                    },
                    onDismiss = {
                        showResetTourDialog = false
                    }
                )
            }

            SettingsDivider(
                title = stringResource(Res.string.misc_group_data_reset)
            )

            var showAppBrokenDialog by rememberSaveable { mutableStateOf(false) }

            SettingsOption(
                Icons.Default.Delete,
                stringResource(Res.string.app_broken),
                stringResource(Res.string.app_broken_desc),
                onClick = { showAppBrokenDialog = true },
                modifier = Modifier.tapTarget("settings_misc_app_broken")
            )
            // app kaputt dialog
            if (showAppBrokenDialog) {
                ConfirmationDialog(
                    message = stringResource(Res.string.app_broken_are_you_sure),
                    onConfirm = {
                        miscSettingsViewModel.resetLocalData()
                        showAppBrokenDialog = false
                    },
                    onDismiss = {
                        showAppBrokenDialog = false
                    }
                )
            }

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)


        }
    }

}