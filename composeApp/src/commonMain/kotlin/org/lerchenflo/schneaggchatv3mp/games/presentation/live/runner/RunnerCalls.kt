package org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import org.lerchenflo.schneaggchatv3mp.games.domain.live.RunnerMode
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.PUSH_POINTS
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.runner.RunnerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.RaceCall
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_runner_close
import schneaggchatv3mp.composeapp.generated.resources.live_runner_pushed
import schneaggchatv3mp.composeapp.generated.resources.live_runner_saved

/** The last thing the own runner did well, or what it got. */
@Composable
internal fun rememberRaceCall(race: RunnerRace, ownUserId: String, mode: RunnerMode): RaceCall? {
    var call by remember(race) { mutableStateOf<RaceCall?>(null) }
    LaunchedEffect(race, ownUserId, mode) {
        val happenings = race.happenings.reader()
        val listen = { happening: RunnerHappening ->
            callFor(happening, ownUserId, mode, number = (call?.number ?: 0) + 1)?.let { call = it }
            Unit
        }
        while (true) withFrameNanos { happenings.readNew(listen) }
    }
    return call
}

private fun callFor(happening: RunnerHappening, ownUserId: String, mode: RunnerMode, number: Int): RaceCall? = when (happening) {
    is RunnerHappening.CloseCall -> RaceCall(number, Res.string.live_runner_close)
    is RunnerHappening.Pickup -> happening.thing.item?.let { RaceCall(number, it.title) }
    is RunnerHappening.Crash -> if (happening.isSaved && happening.userId == ownUserId) RaceCall(number, Res.string.live_runner_saved) else null
    is RunnerHappening.Push -> if (happening.fromId == ownUserId && happening.toId != null && !happening.isBlocked) {
        RaceCall(number, Res.string.live_runner_pushed, points = PUSH_POINTS.takeIf { mode == RunnerMode.POINTS })
    } else {
        null
    }
    else -> null
}
