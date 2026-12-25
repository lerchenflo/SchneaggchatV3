package org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo

import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.engine.SchneaggRodeoEngine

/** With the current numbers of [engine]. */
internal fun SchneaggRodeoState.withRunOf(engine: SchneaggRodeoEngine): SchneaggRodeoState = copy(
    score = engine.score,
    // Whole seconds are all the HUD shows; finer steps would only recompose it every frame
    runTimeMillis = engine.runTimeSeconds.toLong() * 1000L,
    snailsCaught = engine.snailsCaught,
    superJumpCharges = engine.superJumpCharges,
    superJumpAllowed = engine.superJumpAllowed,
    luckyCharms = engine.luckyCharms,
    isOnFoot = engine.isOnFoot,
    canCatchHorse = engine.canCatchHorse,
    ride = engine.rideKind,
    rocketReady = engine.rocketReady,
    carriageReady = engine.carriageReady,
    vehicleSpeedKmh = engine.vehicleSpeedKmh,
    announcement = engine.announcement,
    mapTitle = engine.mapTitle,
    isEnding = engine.isEnding,
    horseRestless = engine.horseRestless,
)
