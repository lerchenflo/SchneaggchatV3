package org.lerchenflo.schneaggchatv3mp.settings.presentation.appearancesettings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.lerchenflo.taptarget.tapTarget
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.lerchenflo.schneaggchatv3mp.settings.domain.LanguageSetting
import org.lerchenflo.schneaggchatv3mp.settings.domain.ThemeSetting
import org.lerchenflo.schneaggchatv3mp.settings.presentation.SharedSettingsViewmodel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.LanguageSelector
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsDivider
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsOption
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.SettingsSwitch
import org.lerchenflo.schneaggchatv3mp.settings.presentation.uiElements.ThemeSelector
import org.lerchenflo.schneaggchatv3mp.sharedUi.core.ActivityTitle
import org.lerchenflo.schneaggchatv3mp.sharedUi.scrollBottomSpace
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.appearance_group_chat
import schneaggchatv3mp.composeapp.generated.resources.appearance_group_general
import schneaggchatv3mp.composeapp.generated.resources.appearance_settings
import schneaggchatv3mp.composeapp.generated.resources.highlight_todays_message_timestamp
import schneaggchatv3mp.composeapp.generated.resources.highlight_todays_message_timestamp_info
import schneaggchatv3mp.composeapp.generated.resources.language
import schneaggchatv3mp.composeapp.generated.resources.language_sel_desc
import schneaggchatv3mp.composeapp.generated.resources.markdownInfo
import schneaggchatv3mp.composeapp.generated.resources.markdown_24px
import schneaggchatv3mp.composeapp.generated.resources.quick_snap
import schneaggchatv3mp.composeapp.generated.resources.quick_snap_info
import schneaggchatv3mp.composeapp.generated.resources.theme
import schneaggchatv3mp.composeapp.generated.resources.theme_sel_desc
import schneaggchatv3mp.composeapp.generated.resources.useMarkdown

@Composable
fun AppearanceSettings(
    modifier: Modifier = Modifier
        .fillMaxWidth(),
    appearanceSettingsViewModel: AppearanceSettingsViewModel,
    sharedSettingsViewmodel: SharedSettingsViewmodel,
    onBackClick : () -> Unit
) {
    Column {
        ActivityTitle(
            title = stringResource(Res.string.appearance_settings),
            onBackClick = onBackClick,
            backButtonModifier = Modifier.tapTarget("appearance_settings_back_button")
        )
        HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)


        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .scrollBottomSpace()
        ) {

            SettingsDivider(
                title = stringResource(Res.string.appearance_group_general),
                showTopDivider = false
            )

            var themeSelDialog by remember { mutableStateOf(false) }
            var previousTheme by remember { mutableStateOf(ThemeSetting.SYSTEM) }
            // Theme selector
            SettingsOption(
                Icons.Default.Palette,
                stringResource(Res.string.theme),
                stringResource(Res.string.theme_sel_desc),
                onClick = {
                    previousTheme = appearanceSettingsViewModel.selectedTheme
                    themeSelDialog = true
                }
            )
            if (themeSelDialog) {
                ThemeSelector(
                    onDismiss = {
                        themeSelDialog = false
                        appearanceSettingsViewModel.saveThemeSetting(previousTheme)
                    },
                    onConfirm = {
                        previousTheme = it
                        themeSelDialog = false
                    },
                    selectedTheme = appearanceSettingsViewModel.selectedTheme,
                    onThemeSelected = { appearanceSettingsViewModel.saveThemeSetting(it) }
                )
            }

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            var languageSelDialog by remember { mutableStateOf(false) }
            var previousLanguage by remember { mutableStateOf(LanguageSetting.SYSTEM) }
            // Language selector
            SettingsOption(
                Icons.Default.Language,
                stringResource(Res.string.language),
                stringResource(Res.string.language_sel_desc),
                onClick = {
                    previousLanguage = appearanceSettingsViewModel.selectedLanguage
                    languageSelDialog = true
                },
                modifier = Modifier.tapTarget("appearance_settings_language")
            )
            if (languageSelDialog) {
                LanguageSelector(
                    onDismiss = {
                        languageSelDialog = false
                        appearanceSettingsViewModel.saveLanguageSetting(previousLanguage)
                    },
                    onConfirm = {
                        previousLanguage = it
                        languageSelDialog = false
                    },
                    selectedLanguage = appearanceSettingsViewModel.selectedLanguage,
                    onLanguageSelected = { appearanceSettingsViewModel.saveLanguageSetting(it) }
                )
            }

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            // Order of the bottom navigation and which screens are in it
            NavigationBarSetting(
                navigationBar = appearanceSettingsViewModel.navigationBar,
                onSave = { appearanceSettingsViewModel.saveNavigationBar(it) },
                onRestoreDefaults = { appearanceSettingsViewModel.restoreDefaultNavigationBar() }
            )

            SettingsDivider(
                title = stringResource(Res.string.appearance_group_chat)
            )

            // Markdown Formatting
            SettingsSwitch(
                titletext = stringResource(Res.string.useMarkdown),
                infotext = stringResource(Res.string.markdownInfo),
                switchchecked = appearanceSettingsViewModel.markdownEnabeled,
                onSwitchChange = { appearanceSettingsViewModel.updateMarkdownSwitch(it) },
                icon = vectorResource(Res.drawable.markdown_24px) //Gibts uf da icons no ned aber uf da website scho
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            // Highlight Today's Message Timestamp
            SettingsSwitch(
                titletext = stringResource(Res.string.highlight_todays_message_timestamp),
                infotext = stringResource(Res.string.highlight_todays_message_timestamp_info),
                switchchecked = appearanceSettingsViewModel.highlightTodaysMessageTimestamp,
                onSwitchChange = { appearanceSettingsViewModel.updateHighlightTodaysMessageTimestamp(it) },
                icon = Icons.Default.Schedule
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            // Extra camera button in the chats, its photo can only be viewed once
            SettingsSwitch(
                titletext = stringResource(Res.string.quick_snap),
                infotext = stringResource(Res.string.quick_snap_info),
                switchchecked = appearanceSettingsViewModel.quickSnap,
                onSwitchChange = { appearanceSettingsViewModel.updateQuickSnap(it) },
                icon = Icons.Default.PhotoCamera
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)

            // Quick reactions offered on a long press of a message
            QuickReactionsSetting(
                reactions = appearanceSettingsViewModel.quickReactions,
                onSave = { appearanceSettingsViewModel.saveQuickReactions(it) },
                onRestoreDefaults = { appearanceSettingsViewModel.restoreDefaultQuickReactions() }
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, DividerDefaults.color)


        }
    }




}