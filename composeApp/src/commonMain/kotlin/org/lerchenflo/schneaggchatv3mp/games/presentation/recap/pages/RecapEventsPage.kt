package org.lerchenflo.schneaggchatv3mp.games.presentation.recap.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.EventsRecapUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.RecapUi
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.RecapPageThemes
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.currentAppLanguage
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.recap_events_biggest
import schneaggchatv3mp.composeapp.generated.resources.recap_events_biggest_label
import schneaggchatv3mp.composeapp.generated.resources.recap_events_buddy_label
import schneaggchatv3mp.composeapp.generated.resources.recap_events_category_label
import schneaggchatv3mp.composeapp.generated.resources.recap_events_created
import schneaggchatv3mp.composeapp.generated.resources.recap_events_guests_label
import schneaggchatv3mp.composeapp.generated.resources.recap_events_incomplete_note
import schneaggchatv3mp.composeapp.generated.resources.recap_events_joined
import schneaggchatv3mp.composeapp.generated.resources.recap_events_label
import schneaggchatv3mp.composeapp.generated.resources.recap_events_title
import schneaggchatv3mp.composeapp.generated.resources.recap_text_count

/** Until December 2026 the server deleted an ended event together with its chat, so this recap misses most of them. */
private const val INCOMPLETE_EVENTS_YEAR = 2026

/** Events of this year: how many the user created and joined, then one card per highlight that has data. */
@Composable
fun RecapEventsPage(recap: RecapUi, visible: Boolean) {
    val theme = RecapPageThemes.Events
    val events = recap.events
    val highlights = eventHighlights(events)

    RecapPage(theme = theme, visible = visible) {
        RevealItem(visible, 0) {
            RecapHeadline(text = stringResource(Res.string.recap_events_title), color = theme.accent)
        }
        Spacer(Modifier.height(24.dp))
        RecapBigNumber(target = events.totalThisYear, running = visible, color = theme.onBackground)
        RevealItem(visible, 1) {
            RecapBody(
                text = stringResource(Res.string.recap_events_label),
                color = theme.onBackground.copy(alpha = 0.8f),
                fontSize = 20.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        RevealItem(visible, 2) {
            PillFlow(
                pills = listOf(
                    stringResource(Res.string.recap_events_created, formatCount(events.createdThisYear), formatCount(events.createdAllTime)),
                    stringResource(Res.string.recap_events_joined, formatCount(events.joinedThisYear), formatCount(events.joinedAllTime)),
                ),
                theme = theme
            )
        }

        Column(
            modifier = Modifier.padding(top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            highlights.forEachIndexed { index, highlight ->
                RevealItem(visible, index + 3) {
                    RecapLabeledCard(label = highlight.label, text = highlight.text, theme = theme)
                }
            }
        }

        if (recap.year == INCOMPLETE_EVENTS_YEAR) {
            Spacer(Modifier.height(20.dp))
            RevealItem(visible, highlights.size + 3) {
                RecapBody(
                    text = stringResource(Res.string.recap_events_incomplete_note),
                    color = theme.onBackground.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
            }
        }
    }
}

private data class EventHighlight(val label: String, val text: String)

@Composable
private fun eventHighlights(events: EventsRecapUi): List<EventHighlight> = buildList {
    events.biggestEvent?.let { event ->
        add(
            EventHighlight(
                label = stringResource(Res.string.recap_events_biggest_label),
                text = stringResource(Res.string.recap_events_biggest, event.title, formatCount(event.goingCount), event.dateFormatted)
            )
        )
    }
    events.topBuddy?.let { buddy ->
        add(
            EventHighlight(
                label = stringResource(Res.string.recap_events_buddy_label),
                text = stringResource(Res.string.recap_text_count, buddy.name, formatCount(buddy.count))
            )
        )
    }
    events.favouriteCategory?.let { category ->
        add(
            EventHighlight(
                label = stringResource(Res.string.recap_events_category_label),
                text = stringResource(Res.string.recap_text_count, category.names.nameFor(currentAppLanguage()), formatCount(category.count))
            )
        )
    }
    if (events.guestsThisYear > 0) {
        add(
            EventHighlight(
                label = stringResource(Res.string.recap_events_guests_label),
                text = formatCount(events.guestsThisYear)
            )
        )
    }
}
