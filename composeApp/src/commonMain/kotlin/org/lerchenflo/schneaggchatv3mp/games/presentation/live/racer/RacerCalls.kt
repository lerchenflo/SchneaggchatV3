package org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import org.jetbrains.compose.resources.StringResource
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.HitKind
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerHappening
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.RacerRace
import org.lerchenflo.schneaggchatv3mp.games.domain.live.racer.Trick
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.RaceCall
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.Vibration
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.hud.rememberVibrator
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.live_racer_backflip
import schneaggchatv3mp.composeapp.generated.resources.live_racer_boost_ready
import schneaggchatv3mp.composeapp.generated.resources.live_racer_caught
import schneaggchatv3mp.composeapp.generated.resources.live_racer_crash
import schneaggchatv3mp.composeapp.generated.resources.live_racer_fell
import schneaggchatv3mp.composeapp.generated.resources.live_racer_finished
import schneaggchatv3mp.composeapp.generated.resources.live_racer_front_flip
import schneaggchatv3mp.composeapp.generated.resources.live_racer_rammed
import schneaggchatv3mp.composeapp.generated.resources.live_racer_rammed_you
import schneaggchatv3mp.composeapp.generated.resources.live_racer_spin
import schneaggchatv3mp.composeapp.generated.resources.live_racer_steer_against
import schneaggchatv3mp.composeapp.generated.resources.live_runner_close

/** The last word for what the own driver did or what was done to it. The phone vibrates with it. */
@Composable
internal fun rememberRacerCall(race: RacerRace, ownUserId: String): RaceCall? {
    val vibrator = rememberVibrator()
    var call by remember(race) { mutableStateOf<RaceCall?>(null) }
    LaunchedEffect(race, ownUserId, vibrator) {
        val happenings = race.happenings.reader()
        val react = { happening: RacerHappening ->
            wordFor(happening, ownUserId)?.let { call = RaceCall(number = (call?.number ?: 0) + 1, text = it, isMinor = happening is RacerHappening.CloseCall) }
            vibrationFor(happening, ownUserId)?.let(vibrator::play)
            Unit
        }
        while (true) withFrameNanos { happenings.readNew(react) }
    }
    return call
}

private fun wordFor(happening: RacerHappening, ownUserId: String): StringResource? = when (happening) {
    is RacerHappening.CloseCall -> Res.string.live_runner_close
    is RacerHappening.Out -> (if (happening.isCaught) Res.string.live_racer_caught else Res.string.live_racer_crash).takeIf { happening.userId == ownUserId }
    is RacerHappening.Fell -> Res.string.live_racer_fell.takeIf { happening.userId == ownUserId }
    is RacerHappening.Finished -> Res.string.live_racer_finished.takeIf { happening.userId == ownUserId }
    is RacerHappening.Ram -> if (!happening.isReal) null else when (ownUserId) {
        happening.toId -> if (happening.startsSlide) Res.string.live_racer_steer_against else Res.string.live_racer_rammed_you
        happening.fromId -> Res.string.live_racer_rammed
        else -> null
    }
    RacerHappening.BoostReady -> Res.string.live_racer_boost_ready
    is RacerHappening.TrickDone -> when (happening.trick) {
        Trick.NONE -> null
        Trick.BACKFLIP -> Res.string.live_racer_backflip
        Trick.FRONT_FLIP -> Res.string.live_racer_front_flip
        Trick.SPIN_RIGHT, Trick.SPIN_LEFT -> Res.string.live_racer_spin
    }
    is RacerHappening.Boost, is RacerHappening.Hit, is RacerHappening.LightHorn -> null
}

private fun vibrationFor(happening: RacerHappening, ownUserId: String): Vibration? = when (happening) {
    is RacerHappening.Hit -> happening.vibration.takeIf { happening.userId == ownUserId }
    is RacerHappening.Ram -> Vibration.PUSH.takeIf { happening.isReal && (ownUserId == happening.fromId || ownUserId == happening.toId) }
    is RacerHappening.CloseCall -> Vibration.TICK
    is RacerHappening.Fell -> Vibration.CRASH.takeIf { happening.userId == ownUserId }
    RacerHappening.BoostReady, is RacerHappening.TrickDone -> Vibration.CONFIRM
    is RacerHappening.Boost, is RacerHappening.Finished, is RacerHappening.LightHorn, is RacerHappening.Out -> null
}

private val RacerHappening.Hit.vibration: Vibration
    get() = when (kind) {
        HitKind.HEAD_ON, HitKind.REAR, HitKind.TREE -> Vibration.SCRAPE.towards(Vibration.CRASH, strength.toFloat())
        HitKind.SCRAPE, HitKind.RAIL, HitKind.LOG, HitKind.HAY -> Vibration.SCRAPE
    }
