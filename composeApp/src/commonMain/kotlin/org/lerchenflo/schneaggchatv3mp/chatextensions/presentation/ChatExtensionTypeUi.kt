package org.lerchenflo.schneaggchatv3mp.chatextensions.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.ui.graphics.vector.ImageVector
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionType
import org.lerchenflo.schneaggchatv3mp.utilities.ui.UiText
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.group_extension_type_gift_list
import schneaggchatv3mp.composeapp.generated.resources.group_extension_type_quotes
import schneaggchatv3mp.composeapp.generated.resources.group_extension_type_route_planner
import schneaggchatv3mp.composeapp.generated.resources.group_extension_type_shared_text
import schneaggchatv3mp.composeapp.generated.resources.group_extension_type_split

fun ChatExtensionType.toUiText(): UiText = when (this) {
    ChatExtensionType.SHARED_TEXT -> UiText.StringResourceText(Res.string.group_extension_type_shared_text)
    ChatExtensionType.SPLIT -> UiText.StringResourceText(Res.string.group_extension_type_split)
    ChatExtensionType.QUOTES -> UiText.StringResourceText(Res.string.group_extension_type_quotes)
    ChatExtensionType.ROUTE_PLANNER -> UiText.StringResourceText(Res.string.group_extension_type_route_planner)
    ChatExtensionType.GIFT_LIST -> UiText.StringResourceText(Res.string.group_extension_type_gift_list)
}

fun ChatExtensionType.icon(): ImageVector = when (this) {
    ChatExtensionType.SHARED_TEXT -> Icons.Default.TextFields
    ChatExtensionType.SPLIT -> Icons.Default.Money
    ChatExtensionType.QUOTES -> Icons.Default.FormatQuote
    ChatExtensionType.ROUTE_PLANNER -> Icons.Default.Route
    ChatExtensionType.GIFT_LIST -> Icons.Default.CardGiftcard
}
