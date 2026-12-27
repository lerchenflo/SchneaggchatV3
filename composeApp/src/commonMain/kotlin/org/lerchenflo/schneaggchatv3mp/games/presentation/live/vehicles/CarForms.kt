package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import androidx.compose.ui.graphics.Color

/** From the nineties: round, with a long bonnet and a big wing. */
internal val SportsCar = CarForm(
    length = 4.45f, width = 1.81f, sill = 0.17f,
    wheel = WheelForm(radius = 0.335f, width = 0.25f, spokes = 6, spokeWidth = 1.45f, rimShare = 0.76f, rim = Color(0xFFC3C8CD), caliper = Color(0xFFB0161C)),
    frontAxle = -1.3f, rearAxle = 1.25f, archGap = 0.025f,
    shoulder = Profile(-2.225f to 0.72f, -1.8f to 0.78f, -1.3f to 0.835f, -0.5f to 0.845f, 0.4f to 0.86f, 1.25f to 0.95f, 2.225f to 0.9f),
    deck = Profile(-2.225f to 0.66f, -1.7f to 0.79f, -0.9f to 0.89f, 1.5f to 0.985f, 1.95f to 0.975f, 2.225f to 0.93f),
    plan = Profile(-2.225f to 0.92f, -1.3f to 0.985f, -0.2f to 0.935f, 0.5f to 0.95f, 1.25f to 1f, 2.225f to 0.92f),
    doorGaps = -0.6f to 0.6f, hasRearDoors = false,
    cabin = CabinForm(
        frontBase = -0.9f, frontTop = -0.02f, rearTop = 0.72f, rearBase = 1.72f,
        roof = Profile(-0.02f to 1.225f, 0.33f to 1.262f, 0.75f to 1.235f),
        baseShare = 0.87f, topShare = 0.64f, roofDrop = 0.065f,
        stations = CabinStations(rearTop = 9, rearBase = 12, lastWindow = 11),
    ),
    front = EndForm(
        heights = listOf(0.13f, 0.2f, 0.35f, 0.495f, 0.655f, 0.685f), backs = listOf(0f, 0.03f, 0.01f, 0.03f, 0.17f, 0.21f),
        cornerBack = 0.22f, cornerShare = 0.94f, lampsFrom = 2, lampsUntil = 5,
    ),
    rear = EndForm(
        heights = listOf(0.22f, 0.34f, 0.49f, 0.67f, 0.825f, 0.915f), backs = listOf(0.07f, 0.02f, 0f, 0.03f, 0.05f, 0.09f),
        cornerBack = 0.26f, cornerShare = 0.95f, lampsFrom = 1, lampsUntil = 5,
    ),
    grille = GrilleForm.LOW_MOUTH, spoiler = SpoilerForm.HOOP, exhausts = 1, exhaustRadius = 0.07f,
    hasRoundLamps = true, hasPaintedSkirts = true, hasBrakeDucts = true, hasBonnetScoop = true, hasSoftEnds = true,
)

/** From the eighties, with an open roof and golden rims. */
internal val OldConvertible = CarForm(
    length = 4.01f, width = 1.64f, sill = 0.2f,
    wheel = WheelForm(radius = 0.3f, width = 0.19f, spokes = 5, rimShare = 0.6f, rim = Color(0xFFD0A02C)),
    frontAxle = -1.201f, rearAxle = 1.201f,
    shoulder = Profile(-2.005f to 0.8f, -1.2f to 0.87f, -0.7f to 0.89f, 1.2f to 0.91f, 2.005f to 0.91f),
    deck = Profile(-2.005f to 0.81f, -1.05f to 0.92f, 1.2f to 0.94f, 2.005f to 0.93f),
    plan = Profile(-2.005f to 0.96f, -1.201f to 1f, 1.201f to 1f, 2.005f to 0.97f),
    doorGaps = -0.8f to 0.52f, hasRearDoors = false,
    cabin = CabinForm(
        frontBase = -1f, frontTop = -0.42f, rearTop = 1.02f, rearBase = 1.5f,
        roof = Profile(-0.42f to 1.36f, 0.2f to 1.4f, 1.05f to 1.36f),
        baseShare = 0.92f, topShare = 0.8f, roofDrop = 0.03f,
        stations = CabinStations(rearTop = 9, rearBase = 12, lastWindow = 9), isOpen = true,
    ),
    front = EndForm(
        heights = listOf(0.2f, 0.3f, 0.45f, 0.56f, 0.74f, 0.81f), backs = listOf(0.03f, 0f, 0f, 0.05f, 0.06f, 0.1f),
        cornerBack = 0.07f, cornerShare = 0.97f,
    ),
    rear = EndForm(
        heights = listOf(0.24f, 0.34f, 0.5f, 0.64f, 0.84f, 0.91f), backs = listOf(0.04f, 0f, 0f, 0.05f, 0.05f, 0.06f),
        cornerBack = 0.06f, cornerShare = 0.97f, lampsFrom = 4,
    ),
    grille = GrilleForm.SLIM, spoiler = SpoilerForm.LIP, exhausts = 1, hasOldLamps = true, hasPlasticBumpers = true, hasHardEdges = true,
)

/** From about 2004. */
internal val Estate = CarForm(
    length = 4.479f, width = 1.733f, sill = 0.2f,
    wheel = WheelForm(radius = 0.32f, width = 0.22f, spokes = 5, rimShare = 0.67f),
    frontAxle = -1.311f, rearAxle = 1.311f,
    shoulder = Profile(-2.2395f to 0.8f, -1.311f to 0.9f, -0.75f to 0.93f, 0.4f to 0.945f, 1.311f to 0.97f, 2.2395f to 0.97f),
    deck = Profile(-2.2395f to 0.81f, -1.75f to 0.89f, -1.12f to 0.98f, 1.4f to 0.99f),
    plan = Profile(-2.2395f to 0.93f, -1.311f to 0.99f, -0.4f to 0.99f, 0.6f to 0.99f, 1.311f to 0.995f, 2.2395f to 0.95f),
    doorGaps = -0.84f to 0.24f,
    cabin = CabinForm(
        frontBase = -1.12f, frontTop = -0.34f, rearTop = 1.8f, rearBase = 2.18f,
        roof = Profile(-0.34f to 1.385f, 0.2f to 1.417f, 1f to 1.415f, 1.8f to 1.39f),
        baseShare = 0.91f, topShare = 0.76f, roofDrop = 0.035f, stations = CabinStations(rearTop = 13, lastWindow = 13),
    ),
    front = EndForm(
        heights = listOf(0.18f, 0.27f, 0.42f, 0.56f, 0.74f, 0.81f), backs = listOf(0.03f, 0.01f, 0f, 0.03f, 0.07f, 0.12f),
        cornerBack = 0.18f, cornerShare = 0.92f, rise = 0.02f,
    ),
    rear = EndForm(
        heights = listOf(0.2f, 0.36f, 0.54f, 0.69f, 0.9f, 0.97f), backs = listOf(0.06f, 0.01f, 0f, 0.03f, 0.05f, 0.07f),
        cornerBack = 0.13f, cornerShare = 0.94f, lampsFrom = 4,
    ),
    grille = GrilleForm.SLIM, hasRails = true, hasOldLamps = true, hasHardEdges = true,
)

/** A box on big wheels. */
internal val OffRoader = CarForm(
    length = 4.55f, width = 1.84f, sill = 0.36f,
    wheel = WheelForm(radius = 0.39f, width = 0.25f, spokes = 8, rimShare = 0.56f, rim = Color(0xFF9BA1A8), isSteel = true),
    frontAxle = -1.4f, rearAxle = 1.4f, archGap = 0.05f,
    shoulder = Profile(-2.27f to 1.06f, -1.4f to 1.1f, 2.27f to 1.14f),
    deck = Profile(-2.27f to 1.08f, -1.1f to 1.14f, 1.5f to 1.16f),
    plan = Profile(-2.27f to 0.98f, -1.4f to 1f, 1.4f to 1f, 2.27f to 0.99f),
    doorGaps = -0.84f to 0.2f,
    cabin = CabinForm(
        frontBase = -1.02f, frontTop = -0.66f, rearTop = 2.16f, rearBase = 2.24f,
        roof = Profile(-0.66f to 1.78f, -0.2f to 1.8f, 2.2f to 1.8f),
        baseShare = 0.94f, topShare = 0.86f, roofDrop = 0.03f, stations = CabinStations(rearTop = 13, lastWindow = 13),
    ),
    front = EndForm(
        heights = listOf(0.4f, 0.48f, 0.6f, 0.74f, 0.96f, 1.06f), backs = listOf(0.03f, 0f, 0f, 0.07f, 0.07f, 0.09f),
        cornerBack = 0.05f, cornerShare = 0.98f,
    ),
    rear = EndForm(
        heights = listOf(0.4f, 0.5f, 0.62f, 0.76f, 1.02f, 1.14f), backs = listOf(0.03f, 0f, 0f, 0.05f, 0.05f, 0.05f),
        cornerBack = 0.04f, cornerShare = 0.98f, lampsFrom = 5,
    ),
    grille = GrilleForm.SLIM, hasRails = true, hasCladding = true, exhausts = 1, hasOldLamps = true, hasPlasticBumpers = true, hasHardEdges = true,
)

/** With a cover over its bed. */
internal val Pickup = CarForm(
    length = 4.95f, width = 1.82f, sill = 0.38f,
    wheel = WheelForm(radius = 0.38f, width = 0.25f, spokes = 8, rimShare = 0.56f, rim = Color(0xFFB9BEC3), isSteel = true),
    frontAxle = -1.56f, rearAxle = 1.45f, archGap = 0.055f,
    shoulder = Profile(-2.47f to 1.02f, -1.56f to 1.06f, 2.47f to 1.1f),
    deck = Profile(-2.47f to 1.04f, -1.25f to 1.1f, 2.47f to 1.12f),
    plan = Profile(-2.47f to 0.98f, -1.56f to 1f, 1.45f to 1f, 2.47f to 0.99f),
    doorGaps = -0.98f to -0.02f,
    cabin = CabinForm(
        frontBase = -1.16f, frontTop = -0.74f, rearTop = 0.78f, rearBase = 0.88f,
        roof = Profile(-0.74f to 1.68f, -0.3f to 1.7f, 0.8f to 1.69f),
        baseShare = 0.94f, topShare = 0.85f, roofDrop = 0.03f, stations = CabinStations(rearTop = 9, rearBase = 10, lastWindow = 9),
    ),
    front = EndForm(
        heights = listOf(0.4f, 0.48f, 0.6f, 0.73f, 0.94f, 1.03f), backs = listOf(0.03f, 0f, 0f, 0.07f, 0.07f, 0.1f),
        cornerBack = 0.05f, cornerShare = 0.98f,
    ),
    rear = EndForm(
        heights = listOf(0.42f, 0.52f, 0.64f, 0.76f, 1.02f, 1.1f), backs = listOf(0.03f, 0f, 0f, 0.05f, 0.05f, 0.05f),
        cornerBack = 0.04f, cornerShare = 0.98f, lampsFrom = 5,
    ),
    grille = GrilleForm.SLIM, hasCladding = true, exhausts = 1, hasOldLamps = true, hasPlasticBumpers = true, hasHardEdges = true,
)

/** A plain box for parcels, long and high and closed behind the driver. */
internal val BigVan = CarForm(
    length = 5.998f, width = 2.05f, sill = 0.3f,
    wheel = WheelForm(radius = 0.341f, width = 0.215f, spokes = 10, rimShare = 0.61f, isSteel = true),
    frontAxle = -2.051f, rearAxle = 1.984f, archGap = 0.045f,
    shoulder = Profile(-2.999f to 1.1f, -2.55f to 1.21f, -2.051f to 1.33f, -1.55f to 1.4f, -0.8f to 1.46f, 0f to 1.48f, 1.984f to 1.5f, 2.999f to 1.48f),
    deck = Profile(-2.999f to 1.13f, -2.55f to 1.24f, -2.051f to 1.35f, -1.75f to 1.37f, -1.25f to 1.4f, 0f to 1.42f, 1.984f to 1.43f, 2.999f to 1.42f),
    plan = Profile(-2.999f to 0.88f, -2.55f to 0.94f, -2.051f to 0.97f, -1f to 0.99f, 0.8f to 1f, 1.984f to 1f, 2.6f to 0.99f, 2.999f to 0.98f),
    doorGaps = -1.65f to -0.55f,
    cabin = CabinForm(
        frontBase = -1.98f, frontTop = -0.72f, rearTop = 2.9f, rearBase = 2.999f,
        roof = Profile(-0.72f to 2.68f, -0.2f to 2.764f, 2.5f to 2.764f, 2.96f to 2.73f),
        baseShare = 0.965f, topShare = 0.885f, roofDrop = 0.04f, stations = CabinStations(frontBase = 4, frontTop = 7, rearTop = 13, lastWindow = 8), screenTop = -1.3f to 2.02f, isClosedBehind = true,
    ),
    front = EndForm(
        heights = listOf(0.24f, 0.34f, 0.55f, 0.76f, 1.05f, 1.12f), backs = listOf(0.03f, 0.01f, 0f, 0.02f, 0.08f, 0.16f),
        cornerBack = 0.16f, cornerShare = 0.94f, lampsFrom = 4,
    ),
    rear = EndForm(
        heights = listOf(0.25f, 0.38f, 0.58f, 0.83f, 1.38f, 1.48f), backs = listOf(0.04f, 0.02f, 0f, 0.01f, 0.03f, 0.04f),
        cornerBack = 0.06f, cornerShare = 0.97f, lampsFrom = 5,
    ),
    grille = GrilleForm.TALL, hasCladding = true, exhausts = 1, hasOldLamps = true, hasPlasticBumpers = true,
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
