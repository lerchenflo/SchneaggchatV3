package org.lerchenflo.schneaggchatv3mp.feedback.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackSection
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackStatus
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackTab
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackTag
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackTagFilter
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackType
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.about_me_title
import schneaggchatv3mp.composeapp.generated.resources.feedback_premium
import schneaggchatv3mp.composeapp.generated.resources.feedback_sort_discussed
import schneaggchatv3mp.composeapp.generated.resources.feedback_sort_new
import schneaggchatv3mp.composeapp.generated.resources.feedback_sort_top
import schneaggchatv3mp.composeapp.generated.resources.feedback_sort_updated
import schneaggchatv3mp.composeapp.generated.resources.feedback_status_confirmed
import schneaggchatv3mp.composeapp.generated.resources.feedback_status_fixed
import schneaggchatv3mp.composeapp.generated.resources.feedback_status_implemented
import schneaggchatv3mp.composeapp.generated.resources.feedback_status_open
import schneaggchatv3mp.composeapp.generated.resources.feedback_status_planned
import schneaggchatv3mp.composeapp.generated.resources.feedback_status_requested
import schneaggchatv3mp.composeapp.generated.resources.feedback_tab_bugs
import schneaggchatv3mp.composeapp.generated.resources.feedback_tab_features
import schneaggchatv3mp.composeapp.generated.resources.feedback_tab_implemented
import schneaggchatv3mp.composeapp.generated.resources.feedback_tab_requests
import schneaggchatv3mp.composeapp.generated.resources.feedback_tag_chat
import schneaggchatv3mp.composeapp.generated.resources.feedback_tag_events
import schneaggchatv3mp.composeapp.generated.resources.feedback_tag_games
import schneaggchatv3mp.composeapp.generated.resources.feedback_tag_groups
import schneaggchatv3mp.composeapp.generated.resources.feedback_tag_map
import schneaggchatv3mp.composeapp.generated.resources.feedback_tag_notifications
import schneaggchatv3mp.composeapp.generated.resources.feedback_tag_other
import schneaggchatv3mp.composeapp.generated.resources.feedback_tag_performance
import schneaggchatv3mp.composeapp.generated.resources.feedback_tag_settings
import schneaggchatv3mp.composeapp.generated.resources.feedback_tag_ui

fun FeedbackType.labelRes(): StringResource = when (this) {
    FeedbackType.FEATURE -> Res.string.feedback_tab_features
    FeedbackType.BUG -> Res.string.feedback_tab_bugs
}

fun FeedbackSection.labelRes(): StringResource = when (this) {
    FeedbackSection.REQUESTS -> Res.string.feedback_tab_requests
    FeedbackSection.BUGS -> Res.string.feedback_tab_bugs
    FeedbackSection.IMPLEMENTED -> Res.string.feedback_tab_implemented
}

fun FeedbackTab.labelRes(): StringResource = when (this) {
    FeedbackTab.REQUESTS -> Res.string.feedback_tab_requests
    FeedbackTab.BUGS -> Res.string.feedback_tab_bugs
    FeedbackTab.IMPLEMENTED -> Res.string.feedback_tab_implemented
    // Same word as the tag that decides the tab
    FeedbackTab.GAMES -> Res.string.feedback_tag_games
}

fun FeedbackSort.labelRes(): StringResource = when (this) {
    FeedbackSort.TOP -> Res.string.feedback_sort_top
    FeedbackSort.NEW -> Res.string.feedback_sort_new
    FeedbackSort.UPDATED -> Res.string.feedback_sort_updated
    FeedbackSort.DISCUSSED -> Res.string.feedback_sort_discussed
}

fun FeedbackStatus.labelRes(): StringResource = when (this) {
    FeedbackStatus.REQUESTED -> Res.string.feedback_status_requested
    FeedbackStatus.PLANNED -> Res.string.feedback_status_planned
    FeedbackStatus.IMPLEMENTED -> Res.string.feedback_status_implemented
    FeedbackStatus.OPEN -> Res.string.feedback_status_open
    FeedbackStatus.CONFIRMED -> Res.string.feedback_status_confirmed
    FeedbackStatus.FIXED -> Res.string.feedback_status_fixed
}

fun FeedbackTagFilter.labelRes(): StringResource = when (this) {
    FeedbackTagFilter.Premium -> Res.string.feedback_premium
    is FeedbackTagFilter.Tag -> tag.labelRes()
}

fun FeedbackTag.labelRes(): StringResource = when (this) {
    FeedbackTag.CHAT -> Res.string.feedback_tag_chat
    FeedbackTag.GROUPS -> Res.string.feedback_tag_groups
    FeedbackTag.EVENTS -> Res.string.feedback_tag_events
    FeedbackTag.MAP -> Res.string.feedback_tag_map
    FeedbackTag.GAMES -> Res.string.feedback_tag_games
    FeedbackTag.SETTINGS -> Res.string.feedback_tag_settings
    FeedbackTag.UI -> Res.string.feedback_tag_ui
    FeedbackTag.NOTIFICATIONS -> Res.string.feedback_tag_notifications
    FeedbackTag.PERFORMANCE -> Res.string.feedback_tag_performance
    FeedbackTag.ABOUT_ME -> Res.string.about_me_title
    FeedbackTag.OTHER -> Res.string.feedback_tag_other
}

/** Container + content color pair, both taken from the theme. */
data class FeedbackColors(val container: Color, val content: Color)

/** Tags are plain metadata, so they stay neutral and leave color to the status. */
@Composable
fun FeedbackTag.colors(): FeedbackColors = with(MaterialTheme.colorScheme) {
    FeedbackColors(surfaceContainerHighest, onSurfaceVariant)
}

/**
 * Done (implemented / fixed) and in-progress entries get a soft container tone, requested / open
 * stay neutral. The pill text names the status, so color is never the only signal.
 */
@Composable
fun FeedbackStatus.colors(): FeedbackColors = with(MaterialTheme.colorScheme) {
    when (this@colors) {
        FeedbackStatus.IMPLEMENTED, FeedbackStatus.FIXED -> FeedbackColors(tertiaryContainer, onTertiaryContainer)
        FeedbackStatus.PLANNED, FeedbackStatus.CONFIRMED -> FeedbackColors(secondaryContainer, onSecondaryContainer)
        FeedbackStatus.REQUESTED, FeedbackStatus.OPEN -> FeedbackColors(surfaceVariant, onSurfaceVariant)
    }
}
