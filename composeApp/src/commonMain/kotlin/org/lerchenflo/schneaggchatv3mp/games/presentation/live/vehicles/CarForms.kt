package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

private val UprightNose = Profile(0f to 0.12f, 0.12f to 0.04f, 0.35f to 0f, 0.6f to 0.03f, 0.8f to 0.09f, 0.93f to 0.2f, 1f to 0.36f)
private val UprightTail = Profile(0f to 0.14f, 0.18f to 0.04f, 0.42f to 0f, 0.7f to 0.03f, 0.9f to 0.07f, 1f to 0.12f)

/** Low and wide with a long bonnet and a roof that falls to the rear. */
internal val SportsCar = CarForm(
    length = 4.45f, width = 1.9f, sill = 0.2f,
    wheel = WheelForm(radius = 0.345f, width = 0.27f, spokes = 5, rimShare = 0.76f),
    frontAxle = -1.36f, rearAxle = 1.28f,
    shoulder = Profile(-2.2f to 0.66f, -1.9f to 0.75f, -1.36f to 0.845f, -0.7f to 0.85f, 0.2f to 0.85f, 1.2f to 0.94f, 1.8f to 0.92f, 2.2f to 0.88f),
    cabin = CabinForm(
        frontBase = -0.9f, frontTop = -0.02f, rearTop = 0.62f, rearBase = 1.8f,
        roof = Profile(-0.1f to 1.2f, 0.25f to 1.235f, 0.7f to 1.21f, 1.2f to 1.1f),
        baseShare = 0.86f, topShare = 0.64f,
        windows = listOf(-0.62f..0.42f, 0.46f..1.1f),
    ),
    nose = Profile(0f to 0.08f, 0.12f to 0.02f, 0.32f to 0f, 0.55f to 0.04f, 0.75f to 0.11f, 0.92f to 0.24f, 1f to 0.4f),
    tail = Profile(0f to 0.2f, 0.2f to 0.06f, 0.5f to 0.02f, 0.75f to 0f, 0.92f to 0.03f, 1f to 0.09f),
    frontCorners = 3.3f, rearCorners = 4f,
    doorGaps = listOf(-0.72f, 0.5f),
    headlights = LampForm(across = 0.56f, along = 0.72f, shares = 0.62f..0.82f),
    rearLights = LampForm(across = 0.4f, along = 0.3f, shares = 0.72f..0.88f),
    hasLightBar = true, hasSpoiler = true, exhausts = 2,
)

internal val Hatchback = CarForm(
    length = 4.2f, width = 1.79f, sill = 0.23f,
    wheel = WheelForm(radius = 0.325f, width = 0.22f, spokes = 7),
    frontAxle = -1.3f, rearAxle = 1.3f,
    shoulder = Profile(-2.1f to 0.68f, -1.8f to 0.8f, -1.2f to 0.92f, -0.8f to 0.95f, 0.5f to 0.98f, 1.5f to 1.02f, 2.1f to 1.0f),
    cabin = CabinForm(
        frontBase = -1.02f, frontTop = -0.22f, rearTop = 1.68f, rearBase = 2.0f,
        roof = Profile(-0.3f to 1.42f, 0.2f to 1.47f, 1f to 1.455f, 1.8f to 1.38f),
        windows = listOf(-0.72f..0.24f, 0.3f..1.16f, 1.22f..1.62f),
    ),
    nose = UprightNose, tail = UprightTail,
    doorGaps = listOf(-0.82f, 0.27f, 1.12f),
    headlights = LampForm(across = 0.58f, along = 0.62f, shares = 0.62f..0.85f),
    rearLights = LampForm(across = 0.56f, along = 0.3f, shares = 0.68f..0.92f),
)

internal val Estate = CarForm(
    length = 4.72f, width = 1.84f, sill = 0.22f,
    wheel = WheelForm(radius = 0.335f, width = 0.23f, spokes = 10),
    frontAxle = -1.46f, rearAxle = 1.36f,
    shoulder = Profile(-2.36f to 0.66f, -2f to 0.78f, -1.4f to 0.89f, -0.9f to 0.93f, 0.5f to 0.96f, 1.6f to 0.99f, 2.36f to 0.98f),
    cabin = CabinForm(
        frontBase = -1.12f, frontTop = -0.2f, rearTop = 1.82f, rearBase = 2.26f,
        roof = Profile(-0.3f to 1.41f, 0.2f to 1.45f, 1.2f to 1.44f, 2f to 1.38f),
        windows = listOf(-0.8f..0.2f, 0.26f..1.14f, 1.2f..1.86f),
    ),
    nose = UprightNose, tail = UprightTail,
    doorGaps = listOf(-0.9f, 0.23f, 1.14f),
    headlights = LampForm(across = 0.56f, along = 0.68f, shares = 0.64f..0.84f),
    rearLights = LampForm(across = 0.48f, along = 0.36f, shares = 0.7f..0.9f),
    hasRails = true, exhausts = 2,
)

internal val OffRoader = CarForm(
    length = 4.62f, width = 1.92f, sill = 0.32f,
    wheel = WheelForm(radius = 0.385f, width = 0.25f, spokes = 6),
    frontAxle = -1.4f, rearAxle = 1.38f,
    shoulder = Profile(-2.31f to 0.88f, -2f to 1.0f, -1.4f to 1.08f, -0.9f to 1.1f, 0.5f to 1.12f, 1.6f to 1.16f, 2.31f to 1.14f),
    cabin = CabinForm(
        frontBase = -1.02f, frontTop = -0.3f, rearTop = 1.86f, rearBase = 2.2f,
        roof = Profile(-0.4f to 1.65f, 0.2f to 1.7f, 1.2f to 1.69f, 2f to 1.62f),
        windows = listOf(-0.72f..0.24f, 0.3f..1.18f, 1.24f..1.78f),
    ),
    nose = UprightNose, tail = UprightTail,
    doorGaps = listOf(-0.84f, 0.27f, 1.16f),
    headlights = LampForm(across = 0.56f, along = 0.55f, shares = 0.66f..0.85f),
    rearLights = LampForm(across = 0.5f, along = 0.32f, shares = 0.7f..0.9f),
    hasRails = true, hasCladding = true, exhausts = 2,
)

internal val Van = CarForm(
    length = 5.6f, width = 2.0f, sill = 0.28f,
    wheel = WheelForm(radius = 0.35f, width = 0.23f, spokes = 8, rimShare = 0.62f),
    frontAxle = -1.85f, rearAxle = 1.65f,
    shoulder = Profile(-2.8f to 0.92f, -2.5f to 1.06f, -2.1f to 1.16f, -1.4f to 1.2f, 2.8f to 1.22f),
    cabin = CabinForm(
        frontBase = -2.2f, frontTop = -1.35f, rearTop = 2.7f, rearBase = 2.74f,
        roof = Profile(-1.5f to 2.2f, -0.9f to 2.3f, 2.8f to 2.28f),
        baseShare = 0.96f, topShare = 0.84f,
        windows = listOf(-1.86f..-0.85f),
    ),
    nose = UprightNose, tail = Profile(0f to 0.1f, 0.15f to 0.02f, 0.4f to 0f, 1f to 0.03f),
    frontCorners = 3.8f, rearCorners = 9f,
    doorGaps = listOf(-1.98f, -0.78f, 0.55f),
    headlights = LampForm(across = 0.6f, along = 0.5f, shares = 0.6f..0.86f),
    rearLights = LampForm(across = 0.82f, along = 0.12f, shares = 0.45f..0.9f),
    hasCladding = true,
)

/** Short and tall, for parcels in narrow streets. */
internal val CityVan = CarForm(
    length = 2.65f, width = 1.6f, sill = 0.25f,
    wheel = WheelForm(radius = 0.27f, width = 0.18f, spokes = 6, rimShare = 0.62f),
    frontAxle = -0.88f, rearAxle = 0.82f,
    shoulder = Profile(-1.32f to 0.8f, -1.15f to 0.92f, -0.9f to 0.97f, 1.32f to 1f),
    cabin = CabinForm(
        frontBase = -1.06f, frontTop = -0.62f, rearTop = 1.24f, rearBase = 1.27f,
        roof = Profile(-0.7f to 1.84f, -0.3f to 1.9f, 1.32f to 1.89f),
        baseShare = 0.96f, topShare = 0.86f,
        windows = listOf(-0.88f..-0.2f),
    ),
    nose = Profile(0f to 0.08f, 0.15f to 0.02f, 0.4f to 0f, 0.8f to 0.04f, 1f to 0.16f),
    tail = Profile(0f to 0.06f, 0.15f to 0.01f, 0.4f to 0f, 1f to 0.02f),
    frontCorners = 4.4f, rearCorners = 9f,
    doorGaps = listOf(-0.96f, -0.14f, 0.5f),
    headlights = LampForm(across = 0.62f, along = 0.3f, shares = 0.6f..0.88f),
    rearLights = LampForm(across = 0.82f, along = 0.1f, shares = 0.4f..0.85f),
)

/** With a cover over its bed. */
internal val Pickup = CarForm(
    length = 4.75f, width = 1.9f, sill = 0.34f,
    wheel = WheelForm(radius = 0.385f, width = 0.26f, spokes = 6),
    frontAxle = -1.5f, rearAxle = 1.42f,
    shoulder = Profile(-2.38f to 0.92f, -2.1f to 1.04f, -1.5f to 1.1f, -1f to 1.12f, 0.6f to 1.14f, 1f to 1.16f, 2.38f to 1.15f),
    cabin = CabinForm(
        frontBase = -1.12f, frontTop = -0.42f, rearTop = 0.78f, rearBase = 0.95f,
        roof = Profile(-0.5f to 1.69f, 0f to 1.74f, 0.9f to 1.71f),
        windows = listOf(-0.82f..0.02f, 0.08f..0.76f),
    ),
    nose = UprightNose, tail = Profile(0f to 0.08f, 0.15f to 0.01f, 0.4f to 0f, 1f to 0.03f),
    rearCorners = 8f,
    doorGaps = listOf(-0.94f, 0.05f, 0.84f),
    headlights = LampForm(across = 0.56f, along = 0.5f, shares = 0.66f..0.88f),
    rearLights = LampForm(across = 0.8f, along = 0.14f, shares = 0.55f..0.92f),
    hasCladding = true, exhausts = 2,
)

/** For the traffic. */
internal val SmallCar = CarForm(
    length = 4f, width = 1.75f, sill = 0.23f,
    wheel = WheelForm(radius = 0.31f, width = 0.2f, spokes = 8, rimShare = 0.66f),
    frontAxle = -1.24f, rearAxle = 1.24f,
    shoulder = Profile(-2f to 0.7f, -1.7f to 0.83f, -1.15f to 0.95f, 0.5f to 1f, 1.4f to 1.04f, 2f to 1.02f),
    cabin = CabinForm(
        frontBase = -1.04f, frontTop = -0.3f, rearTop = 1.6f, rearBase = 1.9f,
        roof = Profile(-0.4f to 1.47f, 0.2f to 1.52f, 1f to 1.5f, 1.7f to 1.43f),
        windows = listOf(-0.74f..0.18f, 0.24f..1.06f, 1.12f..1.54f),
    ),
    nose = UprightNose, tail = UprightTail,
    doorGaps = listOf(-0.84f, 0.21f, 1.02f),
    headlights = LampForm(across = 0.6f, along = 0.56f, shares = 0.6f..0.86f),
    rearLights = LampForm(across = 0.6f, along = 0.26f, shares = 0.62f..0.92f),
)
