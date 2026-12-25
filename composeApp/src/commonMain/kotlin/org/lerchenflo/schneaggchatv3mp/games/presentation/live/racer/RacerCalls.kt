package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.RaceCall
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_boost_ready
import schneaggchatv3mp.composeapp.generated.resources.live_racer_crash
import schneaggchatv3mp.composeapp.generated.resources.live_racer_finished
import schneaggchatv3mp.composeapp.generated.resources.live_racer_rammed
import schneaggchatv3mp.composeapp.generated.resources.live_racer_rammed_you
import schneaggchatv3mp.composeapp.generated.resources.live_runner_close

/** The last word for what the own driver did or what was done to it. The phone vibrates with it. */
@Composable
internal fun rememberRacerCall(race: RacerRace, ownUserId: String): RaceCall? {
    val haptic = LocalHapticFeedback.current
    var call by remember(race) { mutableStateOf<RaceCall?>(null) }
    LaunchedEffect(race, ownUserId, haptic) {
        val happenings = race.happenings.reader()
        val react = { happening: RacerHappening ->
            wordFor(happening, ownUserId)?.let { call = RaceCall(number = (call?.number ?: 0) + 1, text = it) }
            vibrationFor(happening, ownUserId)?.let(haptic::performHapticFeedback)
            Unit
        }
        while (true) withFrameNanos { happenings.readNew(react) }
    }
    return call
}

private fun wordFor(happening: RacerHappening, ownUserId: String): StringResource? = when (happening) {
    is RacerHappening.CloseCall -> Res.string.live_runner_close
    is RacerHappening.Out -> Res.string.live_racer_crash.takeIf { happening.userId == ownUserId }
    is RacerHappening.Finished -> Res.string.live_racer_finished.takeIf { happening.userId == ownUserId }
    is RacerHappening.Ram -> when (ownUserId) {
        happening.toId -> Res.string.live_racer_rammed_you
        happening.fromId -> Res.string.live_racer_rammed
        else -> null
    }
    RacerHappening.BoostReady -> Res.string.live_racer_boost_ready
    is RacerHappening.Boost, is RacerHappening.Hit, is RacerHappening.LightHorn -> null
}

private fun vibrationFor(happening: RacerHappening, ownUserId: String): HapticFeedbackType? = when (happening) {
    is RacerHappening.Hit -> HapticFeedbackType.LongPress.takeIf { happening.userId == ownUserId && happening.kind != HitKind.RAIL }
        ?: HapticFeedbackType.SegmentTick.takeIf { happening.userId == ownUserId }
    is RacerHappening.Ram -> HapticFeedbackType.LongPress.takeIf { ownUserId == happening.fromId || ownUserId == happening.toId }
    is RacerHappening.CloseCall -> HapticFeedbackType.SegmentTick
    RacerHappening.BoostReady -> HapticFeedbackType.Confirm
    is RacerHappening.Boost, is RacerHappening.Finished, is RacerHappening.LightHorn, is RacerHappening.Out -> null
}
