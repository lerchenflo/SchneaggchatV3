package org.lerchenflo.schneaggchatv3mp.settings.presentation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Boy
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.lerchenflo.taptarget.tapTarget
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapAvailability
import org.lerchenflo.schneaggchatv3mp.settings.presentation.privacysetup.PrivacySetupNewChip
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsOption
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.picture.ZoomableProfilePicture
import org.lerchenflo.schneaggchatv3mp.sharedUi.scrollBottomSpace
import org.lerchenflo.schneaggchatv3mp.utilities.format.millisToTimeDateOrYesterday
import org.lerchenflo.schneaggchatv3mp.utilities.ui.SnackbarManager
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.about_me_settings_subtext
import schneaggchatv3mp.composeapp.generated.resources.about_me_title
import schneaggchatv3mp.composeapp.generated.resources.appearance_settings
import schneaggchatv3mp.composeapp.generated.resources.appearance_settings_info
import schneaggchatv3mp.composeapp.generated.resources.build_number
import schneaggchatv3mp.composeapp.generated.resources.developer_setting_info
import schneaggchatv3mp.composeapp.generated.resources.developer_settings
import schneaggchatv3mp.composeapp.generated.resources.misc_setting_info
import schneaggchatv3mp.composeapp.generated.resources.misc_settings
import schneaggchatv3mp.composeapp.generated.resources.notification_settings_info
import schneaggchatv3mp.composeapp.generated.resources.notifications
import schneaggchatv3mp.composeapp.generated.resources.privacy_and_security
import schneaggchatv3mp.composeapp.generated.resources.privacy_and_security_info
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_entry_text
import schneaggchatv3mp.composeapp.generated.resources.privacy_setup_entry_title
import schneaggchatv3mp.composeapp.generated.resources.schneaggmap_settings
import schneaggchatv3mp.composeapp.generated.resources.schneaggmap_settings_info
import schneaggchatv3mp.composeapp.generated.resources.settings
import schneaggchatv3mp.composeapp.generated.resources.settings_recap
import schneaggchatv3mp.composeapp.generated.resources.settings_recap_info
import schneaggchatv3mp.composeapp.generated.resources.steps_until_developer
import schneaggchatv3mp.composeapp.generated.resources.user_settings
import schneaggchatv3mp.composeapp.generated.resources.user_settingsinfo
import schneaggchatv3mp.composeapp.generated.resources.user_since
import schneaggchatv3mp.composeapp.generated.resources.version
import schneaggchatv3mp.composeapp.generated.resources.you_are_now_developer

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier
        .fillMaxWidth(),
    settingsViewmodel: SettingsViewModel,
    sharedSettingsViewmodel: SharedSettingsViewmodel,
    onBackClick: () -> Unit,
    navigateUserSettings: () -> Unit,
    navigateAboutMe: () -> Unit,
    navigatePrivacySetup: () -> Unit,
    navigatePrivacyAndSecurity: () -> Unit,
    navigateNotificationSettings: () -> Unit,
    navigateDevSettings: () -> Unit,
    navigateMiscSettings: () -> Unit,
    navigateAppearanceSettings: () -> Unit,
    navigateSchneaggmapSettings: () -> Unit,
    navigateRecap: () -> Unit
){


    val ownuser = sharedSettingsViewmodel.ownUser
    val isPrivacySetupHighlighted by settingsViewmodel.isPrivacySetupHighlighted.collectAsStateWithLifecycle()


    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .scrollBottomSpace()
    ){
        ActivityTitle(
            title = stringResource(Res.string.settings),
            onBackClick = onBackClick
        )

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        // Section Userinfo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = 8.dp,
                    bottom = 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ){

            ZoomableProfilePicture(
                filepath = ownuser?.profilePictureUrl ?: "",
                modifier = Modifier
                    .size(120.dp)
                    .padding(8.dp)
            )




            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        end = 4.dp
                    ),
                horizontalAlignment = Alignment.Start
            ){

                Text(
                    text = ownuser?.name ?: "Username",
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 10.sp,
                        maxFontSize = 30.sp
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (ownuser != null && ownuser.createdAt != null) {
                    Text(
                        text = stringResource(Res.string.user_since,
                            millisToTimeDateOrYesterday(ownuser.createdAt)
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        // Afterwards the setup is only in Privacy and security
        if (isPrivacySetupHighlighted) {
            PrivacySetupEntryCard(
                onClick = navigatePrivacySetup,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).tapTarget("settings_privacy_setup"),
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)
        }

        SettingsOption(
            icon = Icons.Default.Boy,
            text = stringResource(Res.string.user_settings),
            subtext = stringResource(Res.string.user_settingsinfo),
            onClick = navigateUserSettings,
            modifier = Modifier.tapTarget("settings_user")
        )

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        // Tags on the own profile (user, 2026-12-03: right in the settings, so nobody has to search for it)
        SettingsOption(
            icon = Icons.Default.Interests,
            text = stringResource(Res.string.about_me_title),
            subtext = stringResource(Res.string.about_me_settings_subtext),
            onClick = navigateAboutMe,
            modifier = Modifier.tapTarget("settings_about_me")
        )

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        SettingsOption(
            icon = Icons.Default.Security,
            text = stringResource(Res.string.privacy_and_security),
            subtext = stringResource(Res.string.privacy_and_security_info),
            onClick = navigatePrivacyAndSecurity,
            modifier = Modifier.tapTarget("settings_privacy")
        )

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        SettingsOption(
            icon = Icons.Default.Notifications,
            text = stringResource(Res.string.notifications),
            subtext = stringResource(Res.string.notification_settings_info),
            onClick = navigateNotificationSettings,
            modifier = Modifier.tapTarget("settings_notifications")
        )

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        SettingsOption(
            Icons.Default.Palette,
            stringResource(Res.string.appearance_settings),
            stringResource(Res.string.appearance_settings_info),
            onClick = navigateAppearanceSettings,
            modifier = Modifier.tapTarget("settings_appearance")
        )

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        SettingsOption(
            Icons.Default.Map,
            stringResource(Res.string.schneaggmap_settings),
            stringResource(Res.string.schneaggmap_settings_info),
            onClick = navigateSchneaggmapSettings
        )

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        SettingsOption(
            icon = Icons.Outlined.Hexagon,
            text = stringResource(Res.string.misc_settings),
            subtext = stringResource(Res.string.misc_setting_info),
            onClick = navigateMiscSettings,
            modifier = Modifier.tapTarget("settings_misc")
        )

        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

        //Recap: one more month in the settings after the chat selector button is gone
        val showRecapEntry = remember { RecapAvailability.isSettingsEntryVisible() }
        if (showRecapEntry) {
            SettingsOption(
                icon = Icons.Default.Celebration,
                text = stringResource(Res.string.settings_recap, RecapAvailability.recapYear()),
                subtext = stringResource(Res.string.settings_recap_info),
                onClick = navigateRecap,
                highlighted = true
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)
        }

        //Hidden in demo mode (store screenshots); one tap on the version text below still opens the developer settings
        if(sharedSettingsViewmodel.devSettingsEnabled && !sharedSettingsViewmodel.demoMode){
            SettingsOption(
                Icons.Default.Code,
                stringResource(Res.string.developer_settings),
                stringResource(Res.string.developer_setting_info),
                onClick = navigateDevSettings
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)
        }


        var openDevSettingsCounter by remember { mutableIntStateOf(0) }
        val scope = rememberCoroutineScope()

        Text(
            text = stringResource(Res.string.version, settingsViewmodel.versionName) + " " + stringResource(Res.string.build_number, settingsViewmodel.versionCode),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier
                .padding(
                    top = 16.dp
                )
                .fillMaxWidth()
                .pointerInput(Unit) {// clickable for developer settings
                    // manual pointer handling for non consuming tap
                    awaitEachGesture {
                        // Do NOT require unconsumed → we don't consume either
                        val down = awaitFirstDown(requireUnconsumed = false)

                        val requiredClicks = 8


                        val up = waitForUpOrCancellation()
                        if (up != null) {

                            // Tap detected, but NOT consumed
                            openDevSettingsCounter++

                            when {
                                // Already unlocked: one tap opens the developer settings (the only way in demo mode, where the entry is hidden)
                                sharedSettingsViewmodel.devSettingsEnabled -> {
                                    openDevSettingsCounter = 0
                                    navigateDevSettings()
                                }

                                // Still counting down
                                openDevSettingsCounter < requiredClicks -> {
                                    val stepsRemaining = requiredClicks - openDevSettingsCounter

                                    //Show popup after x clicks
                                    if (stepsRemaining < requiredClicks - 4) {
                                        scope.launch {
                                            SnackbarManager.showMessage(
                                                getString(
                                                    Res.string.steps_until_developer,
                                                    stepsRemaining.toString()
                                                )
                                            )
                                        }
                                    }
                                }

                                // Exactly at the threshold - activate dev mode
                                openDevSettingsCounter == requiredClicks -> {
                                    scope.launch {
                                        SnackbarManager.showMessage(getString(Res.string.you_are_now_developer))
                                    }
                                    sharedSettingsViewmodel.updateDevSettings(true) // save in preferences
                                    openDevSettingsCounter = 0
                                    navigateDevSettings()
                                }

                                // Overshot the threshold (shouldn't normally happen, but just in case)
                                else -> {
                                    openDevSettingsCounter = 0
                                }
                            }
                        }
                    }
                }
        )
    }
}

/** Large card at the top of the settings (D5), until the user finished the setup with its newest cards. */
@Composable
private fun PrivacySetupEntryCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp),
        ) {
            Icon(imageVector = Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(Res.string.privacy_setup_entry_title), style = MaterialTheme.typography.titleMedium)
                Text(text = stringResource(Res.string.privacy_setup_entry_text), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.width(8.dp))
            PrivacySetupNewChip()
        }
    }
}

