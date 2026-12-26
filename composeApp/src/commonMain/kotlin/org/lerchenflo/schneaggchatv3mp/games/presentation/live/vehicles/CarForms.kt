package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color

/** Low and wide with a long bonnet and a roof that falls to the rear. */
internal val SportsCar = CarForm(
    length = 4.45f, width = 1.92f, sill = 0.17f,
    wheel = WheelForm(radius = 0.328f, width = 0.26f, spokes = 5, isDoubleSpoke = true, rimShare = 0.725f, rim = Color(0xFF8E949B), caliper = Color(0xFFA8231A)),
    frontAxle = -1.34f, rearAxle = 1.3f, archGap = 0.03f,
    shoulder = Profile(-1.95f to 0.69f, -1.34f to 0.785f, -0.7f to 0.815f, 0.2f to 0.845f, 1.25f to 0.915f, 1.75f to 0.915f, 2.1f to 0.89f),
    deck = Profile(-2.05f to 0.665f, -1.6f to 0.755f, -1f to 0.835f, 1.72f to 0.955f, 2.2f to 0.915f),
    plan = Profile(-1.9f to 0.9f, -1.4f to 0.985f, -0.6f to 0.955f, 0.4f to 0.965f, 1.3f to 1f, 1.9f to 0.93f),
    doorGaps = -0.74f to 0.5f, hasRearDoors = false,
    cabin = CabinForm(
        frontBase = -1.02f, frontTop = -0.02f, rearTop = 0.72f, rearBase = 1.72f,
        roof = Profile(-0.1f to 1.2f, 0.3f to 1.235f, 0.8f to 1.2f),
        baseShare = 0.86f, topShare = 0.6f,
        stations = CabinStations(frontBase = 5, frontTop = 7, rearTop = 9, rearBase = 12, lastWindow = 10),
    ),
    front = EndForm(
        heights = listOf(0.15f, 0.205f, 0.365f, 0.5f, 0.61f, 0.645f), backs = listOf(-0.01f, 0.02f, 0f, 0.045f, 0.1f, 0.17f),
        cornerBack = 0.34f, cornerShare = 0.935f, rise = 0.045f,
    ),
    rear = EndForm(
        heights = listOf(0.2f, 0.39f, 0.55f, 0.71f, 0.825f, 0.9f), backs = listOf(0.13f, 0.02f, 0f, 0.05f, 0.07f, 0.02f),
        cornerBack = 0.24f, cornerShare = 0.9f, rise = 0.01f,
    ),
    grille = GrilleForm.WIDE_MOUTH, hasLightBar = true, hasSideVents = true,
)

/** From the eighties, with a black fabric roof and golden rims. */
internal val OldConvertible = CarForm(
    length = 4.01f, width = 1.64f, sill = 0.2f,
    wheel = WheelForm(radius = 0.31f, width = 0.19f, spokes = 5, rimShare = 0.68f, rim = Color(0xFFD0A02C)),
    frontAxle = -1.201f, rearAxle = 1.201f,
    shoulder = Profile(-2.005f to 0.77f, -1.35f to 0.87f, -0.75f to 0.9f, 0.35f to 0.9f, 1.2f to 0.93f, 2.005f to 0.92f),
    deck = Profile(-2.005f to 0.78f, -1.6f to 0.86f, -1.05f to 0.96f, 1.2f to 0.96f, 1.7f to 0.955f, 2.005f to 0.945f),
    plan = Profile(-2.005f to 0.9f, -1.201f to 0.98f, -0.5f to 0.97f, 0.5f to 0.97f, 1.201f to 1f, 2.005f to 0.92f),
    doorGaps = -0.82f to 0.62f, hasRearDoors = false,
    cabin = CabinForm(
        frontBase = -1.05f, frontTop = -0.35f, rearTop = 1.02f, rearBase = 1.58f,
        roof = Profile(-0.35f to 1.36f, 0.2f to 1.4f, 0.75f to 1.39f, 1.05f to 1.34f),
        baseShare = 0.9f, topShare = 0.77f, roofDrop = 0.045f,
        stations = CabinStations(rearTop = 9, rearBase = 12, lastWindow = 9), hasFabricRoof = true,
    ),
    front = EndForm(
        heights = listOf(0.16f, 0.26f, 0.43f, 0.58f, 0.75f, 0.83f), backs = listOf(0.02f, 0.02f, 0f, 0.03f, 0.07f, 0.12f),
        cornerBack = 0.14f, cornerShare = 0.9f, rise = 0.02f,
    ),
    rear = EndForm(
        heights = listOf(0.2f, 0.31f, 0.49f, 0.68f, 0.86f, 0.93f), backs = listOf(0.08f, 0.02f, 0f, 0.03f, 0.06f, 0.1f),
        cornerBack = 0.16f, cornerShare = 0.91f, lampsFrom = 4,
    ),
    grille = GrilleForm.SLIM, exhausts = 1, hasOldLamps = true, hasPlasticBumpers = true,
)

/** From about 2004. */
internal val Estate = CarForm(
    length = 4.479f, width = 1.733f, sill = 0.2f,
    wheel = WheelForm(radius = 0.32f, width = 0.225f, spokes = 5, isDoubleSpoke = true, rimShare = 0.73f),
    frontAxle = -1.311f, rearAxle = 1.311f,
    shoulder = Profile(-2.2395f to 0.83f, -1.311f to 0.91f, -0.75f to 0.94f, 0.4f to 0.95f, 1.311f to 0.98f, 2.2395f to 0.99f),
    deck = Profile(-2.2395f to 0.83f, -1.75f to 0.89f, -1.18f to 0.98f, 1.4f to 1f),
    plan = Profile(-2.2395f to 0.9f, -1.311f to 0.99f, -0.4f to 0.98f, 0.6f to 0.98f, 1.311f to 0.99f, 2.2395f to 0.93f),
    doorGaps = -0.84f to 0.3f,
    cabin = CabinForm(
        frontBase = -1.2f, frontTop = -0.31f, rearTop = 1.83f, rearBase = 2.18f,
        roof = Profile(-0.31f to 1.39f, 0.2f to 1.417f, 1f to 1.415f, 1.7f to 1.4f, 1.95f to 1.35f),
        baseShare = 0.9f, topShare = 0.74f, roofDrop = 0.04f, stations = CabinStations(rearTop = 13, lastWindow = 13),
    ),
    front = EndForm(
        heights = listOf(0.18f, 0.27f, 0.44f, 0.6f, 0.78f, 0.85f), backs = listOf(0.03f, 0.01f, 0f, 0.03f, 0.08f, 0.14f),
        cornerBack = 0.28f, cornerShare = 0.88f, rise = 0.04f,
    ),
    rear = EndForm(
        heights = listOf(0.2f, 0.36f, 0.54f, 0.72f, 0.92f, 0.98f), backs = listOf(0.08f, 0.02f, 0f, 0.03f, 0.06f, 0.09f),
        cornerBack = 0.2f, cornerShare = 0.93f, lampsFrom = 5,
    ),
    grille = GrilleForm.TALL, hasRails = true, hasOldLamps = true,
)

internal val OffRoader = CarForm(
    length = 4.65f, width = 1.94f, sill = 0.31f,
    wheel = WheelForm(radius = 0.39f, width = 0.26f, spokes = 5, isDoubleSpoke = true, rimShare = 0.68f, rim = Color(0xFF9BA1A8)),
    frontAxle = -1.4f, rearAxle = 1.4f, archGap = 0.05f,
    shoulder = Profile(-2f to 0.99f, -1.4f to 1.08f, -0.8f to 1.09f, 0.5f to 1.11f, 1.4f to 1.15f, 2.2f to 1.15f),
    deck = Profile(-2.15f to 1f, -1.7f to 1.085f, -1.16f to 1.14f, 1.5f to 1.15f),
    plan = Profile(-2f to 0.95f, -1.4f to 1f, -0.4f to 0.98f, 0.6f to 0.98f, 1.4f to 1f, 2f to 0.96f),
    doorGaps = -0.84f to 0.29f,
    cabin = CabinForm(
        frontBase = -1.18f, frontTop = -0.44f, rearTop = 1.88f, rearBase = 2.16f,
        roof = Profile(-0.5f to 1.65f, 0.2f to 1.705f, 1.2f to 1.695f, 2f to 1.63f),
        baseShare = 0.92f, topShare = 0.74f, stations = CabinStations(rearTop = 13, lastWindow = 13),
    ),
    front = EndForm(
        heights = listOf(0.3f, 0.4f, 0.56f, 0.76f, 0.91f, 0.99f), backs = listOf(0.05f, 0.01f, 0f, 0.02f, 0.05f, 0.11f),
        cornerBack = 0.3f, cornerShare = 0.9f, rise = 0.02f,
    ),
    rear = EndForm(
        heights = listOf(0.34f, 0.52f, 0.7f, 0.86f, 1.05f, 1.13f), backs = listOf(0.1f, 0.01f, 0f, 0.05f, 0.08f, 0.1f),
        cornerBack = 0.24f, cornerShare = 0.92f, lampsFrom = 4,
    ),
    grille = GrilleForm.TALL, hasRails = true, hasCladding = true,
)

/** With a cover over its bed. */
internal val Pickup = CarForm(
    length = 4.95f, width = 1.92f, sill = 0.34f,
    wheel = WheelForm(radius = 0.39f, width = 0.27f, spokes = 6, rimShare = 0.66f, rim = Color(0xFF7E848B)),
    frontAxle = -1.56f, rearAxle = 1.5f, archGap = 0.055f,
    shoulder = Profile(-2.2f to 1.02f, -1.56f to 1.1f, -0.9f to 1.1f, 0.5f to 1.12f, 1.2f to 1.17f, 2.4f to 1.16f),
    deck = Profile(-2.3f to 1.03f, -1.8f to 1.12f, -1.28f to 1.16f, 0.9f to 1.15f, 1.2f to 1.18f, 2.4f to 1.17f),
    plan = Profile(-2.2f to 0.95f, -1.56f to 1f, -0.4f to 0.98f, 0.6f to 0.98f, 1.5f to 1f, 2.3f to 0.98f),
    doorGaps = -0.98f to 0.0f,
    cabin = CabinForm(
        frontBase = -1.3f, frontTop = -0.56f, rearTop = 0.72f, rearBase = 0.92f,
        roof = Profile(-0.6f to 1.68f, 0f to 1.735f, 0.8f to 1.7f),
        baseShare = 0.92f, topShare = 0.74f, stations = CabinStations(rearTop = 9, rearBase = 10, lastWindow = 9),
    ),
    front = EndForm(
        heights = listOf(0.33f, 0.43f, 0.6f, 0.79f, 0.94f, 1.03f), backs = listOf(0.05f, 0.01f, 0f, 0.02f, 0.05f, 0.1f),
        cornerBack = 0.3f, cornerShare = 0.9f, rise = 0.01f,
    ),
    rear = EndForm(
        heights = listOf(0.4f, 0.55f, 0.72f, 0.86f, 1.06f, 1.16f), backs = listOf(0.06f, 0f, 0.01f, 0.05f, 0.05f, 0.05f),
        cornerBack = 0.08f, cornerShare = 0.96f, lampsFrom = 5,
    ),
    grille = GrilleForm.TALL, hasCladding = true,
)

/** A plain box for parcels, closed behind the driver. Not longer than the others need it to be: every car is hit with the same size. */
internal val BigVan = CarForm(
    length = 4.95f, width = 1.98f, sill = 0.27f,
    wheel = WheelForm(radius = 0.34f, width = 0.22f, spokes = 10, rimShare = 0.6f, rim = Color(0xFF9DA2A8), isSteel = true),
    frontAxle = -1.56f, rearAxle = 1.42f, archGap = 0.05f,
    shoulder = Profile(-2.2f to 1f, -1.56f to 1.13f, -0.9f to 1.17f, 2.4f to 1.18f),
    deck = Profile(-2.3f to 1f, -1.9f to 1.16f, 2.3f to 1.18f),
    plan = Profile(-2.2f to 0.95f, -1.56f to 1f, 1.42f to 1f, 2.3f to 0.99f),
    doorGaps = -0.98f to -0.28f,
    cabin = CabinForm(
        frontBase = -1.86f, frontTop = -1.16f, rearTop = 2.38f, rearBase = 2.44f,
        roof = Profile(-1.2f to 2.12f, -0.7f to 2.26f, 2.4f to 2.26f),
        baseShare = 0.965f, topShare = 0.875f, roofDrop = 0.05f, stations = CabinStations(frontBase = 1, frontTop = 4, rearTop = 13, lastWindow = 8), isClosedBehind = true,
    ),
    front = EndForm(
        heights = listOf(0.26f, 0.36f, 0.5f, 0.7f, 0.91f, 0.98f), backs = listOf(0.02f, 0f, 0f, 0.05f, 0.08f, 0.13f),
        cornerBack = 0.2f, cornerShare = 0.93f, rise = 0.01f,
    ),
    rear = EndForm(
        heights = listOf(0.3f, 0.42f, 0.54f, 0.72f, 1.12f, 1.2f), backs = listOf(0f, 0f, 0.02f, 0.03f, 0.03f, 0.03f),
        cornerBack = 0.05f, cornerShare = 0.97f, lampsFrom = 5,
    ),
    grille = GrilleForm.SLIM, exhausts = 1, hasOldLamps = true, hasPlasticBumpers = true,
)

internal val Van = CarForm(
    length = 5.6f, width = 2.02f, sill = 0.28f,
    wheel = WheelForm(radius = 0.35f, width = 0.23f, spokes = 8, rimShare = 0.62f),
    frontAxle = -1.85f, rearAxle = 1.65f, archGap = 0.05f,
    shoulder = Profile(-2.5f to 1.02f, -1.9f to 1.15f, -1.2f to 1.2f, 2.8f to 1.22f),
    deck = Profile(-2.6f to 1.06f, -2.3f to 1.2f, 2.6f to 1.22f),
    plan = Profile(-2.5f to 0.93f, -1.85f to 1f, 1.65f to 1f, 2.6f to 0.99f),
    doorGaps = -1.12f to -0.62f, hasRearDoors = false,
    cabin = CabinForm(
        frontBase = -2.3f, frontTop = -1.5f, rearTop = 2.7f, rearBase = 2.77f,
        roof = Profile(-1.5f to 2.18f, -0.8f to 2.28f, 2.8f to 2.26f),
        baseShare = 0.95f, topShare = 0.875f, roofDrop = 0.07f, stations = CabinStations(frontBase = 1, frontTop = 4, rearTop = 13, lastWindow = 8), isClosedBehind = true,
    ),
    front = EndForm(
        heights = listOf(0.27f, 0.38f, 0.56f, 0.76f, 0.97f, 1.06f), backs = listOf(0.05f, 0.01f, 0f, 0.03f, 0.09f, 0.15f),
        cornerBack = 0.3f, cornerShare = 0.9f, rise = 0.03f,
    ),
    rear = EndForm(
        heights = listOf(0.3f, 0.42f, 0.56f, 0.72f, 1.1f, 1.22f), backs = listOf(0f, 0f, 0.02f, 0.02f, 0.02f, 0.02f),
        cornerBack = 0.05f, cornerShare = 0.97f, lampsFrom = 5,
    ),
    grille = GrilleForm.SLIM, hasCladding = true, exhausts = 1,
)

/** Short and tall, for parcels in narrow streets. */
internal val CityVan = CarForm(
    length = 2.65f, width = 1.6f, sill = 0.24f,
    wheel = WheelForm(radius = 0.27f, width = 0.18f, spokes = 6, rimShare = 0.64f),
    frontAxle = -0.84f, rearAxle = 0.84f, archGap = 0.03f,
    shoulder = Profile(-1.2f to 0.86f, -0.84f to 0.95f, 1.3f to 1f),
    deck = Profile(-1.25f to 0.88f, -1.06f to 0.97f, 1.3f to 1f),
    plan = Profile(-1.2f to 0.94f, -0.84f to 1f, 0.84f to 1f, 1.25f to 0.99f),
    doorGaps = -0.36f to -0.06f, hasRearDoors = false,
    cabin = CabinForm(
        frontBase = -1.08f, frontTop = -0.64f, rearTop = 1.25f, rearBase = 1.28f,
        roof = Profile(-0.7f to 1.84f, -0.3f to 1.9f, 1.3f to 1.88f),
        baseShare = 0.95f, topShare = 0.885f, stations = CabinStations(frontBase = 1, frontTop = 4, rearTop = 13, lastWindow = 8), isClosedBehind = true,
    ),
    front = EndForm(
        heights = listOf(0.23f, 0.31f, 0.45f, 0.6f, 0.77f, 0.87f), backs = listOf(0.03f, 0.01f, 0f, 0.02f, 0.05f, 0.09f),
        cornerBack = 0.14f, cornerShare = 0.92f, rise = 0.02f,
    ),
    rear = EndForm(
        heights = listOf(0.25f, 0.35f, 0.48f, 0.6f, 0.9f, 1f), backs = listOf(0f, 0f, 0.01f, 0.01f, 0.01f, 0.01f),
        cornerBack = 0.04f, cornerShare = 0.97f, lampsFrom = 5,
    ),
    grille = GrilleForm.SLIM, exhausts = 1,
)

/** For the traffic. */
internal val SmallCar = CarForm(
    length = 3.95f, width = 1.75f, sill = 0.21f,
    wheel = WheelForm(radius = 0.31f, width = 0.2f, spokes = 8, rimShare = 0.68f),
    frontAxle = -1.24f, rearAxle = 1.24f,
    shoulder = Profile(-1.75f to 0.85f, -1.24f to 0.95f, -0.7f to 0.97f, 0.5f to 1f, 1.24f to 1.04f, 1.9f to 1.04f),
    deck = Profile(-1.85f to 0.86f, -1.4f to 0.97f, -1.1f to 1.02f, 1.5f to 1.04f),
    plan = Profile(-1.75f to 0.93f, -1.24f to 0.99f, 0f to 0.975f, 1.24f to 1f, 1.8f to 0.94f),
    doorGaps = -0.77f to 0.25f,
    cabin = CabinForm(
        frontBase = -1.14f, frontTop = -0.4f, rearTop = 1.5f, rearBase = 1.86f,
        roof = Profile(-0.5f to 1.47f, 0.1f to 1.525f, 0.9f to 1.51f, 1.6f to 1.43f),
        baseShare = 0.9f, topShare = 0.72f,
    ),
    front = EndForm(
        heights = listOf(0.2f, 0.28f, 0.44f, 0.63f, 0.8f, 0.865f), backs = listOf(0.02f, 0.01f, 0f, 0.03f, 0.08f, 0.14f),
        cornerBack = 0.3f, cornerShare = 0.87f, rise = 0.04f,
    ),
    rear = EndForm(
        heights = listOf(0.26f, 0.4f, 0.6f, 0.78f, 0.98f, 1.04f), backs = listOf(0.08f, 0.01f, 0f, 0.05f, 0.09f, 0.11f),
        cornerBack = 0.24f, cornerShare = 0.9f, lampsFrom = 4,
    ),
    grille = GrilleForm.SLIM, exhausts = 1,
)
