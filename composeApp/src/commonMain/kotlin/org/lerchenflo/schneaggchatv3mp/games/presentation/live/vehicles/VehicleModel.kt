package org.lerchenflo.schneaggchatv3mp.games.presentation.live.vehicles

import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.LightColor
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.MeshShape
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.Point3
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.RunnerStage
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.StageMesh
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.VehicleLights
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.bounds
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.paint
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage.switchLights
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Everything of one kind of vehicle that is uploaded once for all of them. */
internal class VehicleModel(shape: VehicleShape, upload: (MeshShape) -> StageMesh) {
    val body: StageMesh = upload(shape.body)
    val shadow: StageMesh = upload(shape.shadow)
    val glass: StageMesh? = shape.glass?.let(upload)
    val indicatorGlow: StageMesh = upload(indicatorGlowShape())
    val brakeGlow: StageMesh = upload(brakeGlowShape())
    val lamps: LampPlaces = shape.lamps
    val driversEye: DriversEye = DriversEye.of(shape.body)
    val axles: List<VehicleAxle<StageMesh>> = shape.axles.map { it.mesh }.distinct().associateWith(upload).let { meshes ->
        shape.axles.map { VehicleAxle(meshes.getValue(it.mesh), it.at, it.radius, it.x, it.isSteered) }
    }

    val trailer: Towed<VehicleModel>? = shape.trailer?.let { Towed(VehicleModel(it.vehicle, upload), it.hitch) }

    private val room = shape.body.bounds()

    /** Of its roof above the road. */
    val height: Float = room.let { (middle, half) -> middle.y + half.y }
    val length: Float = room.let { (_, half) -> half.z * 2 }
}

/** One vehicle on the road. [finer] and [simpler]: the same with more and with less details, if there is one and it is finished. */
internal class VehicleFigure(stage: RunnerStage, private val model: VehicleModel, paint: LightColor, private val finer: () -> VehicleModel? = { null }, private val simpler: () -> VehicleModel? = { null }) {
    private val lacquer = stage.createLacquer(paint)
    private val body = stage.add(model.body, lacquer)
    private val axles = model.axles.map { stage.add(it.mesh, stage.plainLacquer).also { axle -> axle.attachTo(body) } }
    private val shadow = stage.add(model.shadow, stage.glass, castsShadow = false)
    private val glass = model.glass?.let { mesh -> stage.add(mesh, stage.glass, castsShadow = false).also { it.attachTo(body) } }
    private val glows = LampGlows(stage, model, body)
    private val trailer = model.trailer?.let { Towed(VehicleFigure(stage, it.vehicle, paint), it.hitch) }
    private var lights = VehicleLights.Off
    private var isGlassBroken = false
    private var shown = model
    private val hasGlass: Boolean get() = shown.glass != null && !isGlassBroken
    /** In meters. */
    private var rolled = 0f
    private var x = 0f
    private var z = 0f
    private var turn = 0f

    val height: Float get() = model.height
    val driversEye: DriversEye get() = model.driversEye
    val length: Float get() = model.length

    var isShown = false
        set(value) {
            field = value
            body.isShown = value
            axles.forEach { it.isShown = value }
            shadow.isShown = value
            glass?.isShown = value && hasGlass
            trailer?.vehicle?.isShown = value
            if (!value) glows.hide()
        }

    /**
     * To somebody at [eye] who looks at the car that stands at [watched]. Whoever is right between them is hidden.
     * Keywords: show, camera, eye, lights, glow, hide, between
     */
    fun showTo(eye: Point3, watched: Point3) {
        if (isInTheWay(eye, watched) || trailer?.vehicle?.isInTheWay(eye, watched) == true) isShown = false
        trailer?.vehicle?.showTo(eye, watched)
        val isSeenFromBehind = (eye.x - x) * sin(turn) + (eye.z - z) * cos(turn) > 0f
        if (isShown) glows.show(lights, distance = hypot(eye.x - x, eye.z - z), isSeenFromBehind)
    }

    /**
     * It drives so close to the camera, between it and the watched car, that nothing else could be seen.
     * Keywords: camera, blocks, view, between, close, hidden
     */
    private fun isInTheWay(eye: Point3, watched: Point3): Boolean {
        val distance = hypot(watched.x - eye.x, watched.z - eye.z)
        if (distance == 0f) return false
        val lookX = (watched.x - eye.x) / distance
        val lookZ = (watched.z - eye.z) / distance
        val alongLook = abs(sin(turn) * lookX + cos(turn) * lookZ)
        val acrossLook = abs(cos(turn) * lookX - sin(turn) * lookZ)
        val (halfWidth, _, halfLength) = model.body.bounds.halfExtent
        val center = model.body.bounds.center[2]
        val middleX = x + center * sin(turn) - eye.x
        val middleZ = z + center * cos(turn) - eye.z
        if (abs(middleX * lookZ - middleZ * lookX) >= halfWidth * alongLook + halfLength * acrossLook + ROOM_ASIDE) return false
        // The watched car itself is exactly there, wherever the middle of its shape is
        val isBefore = (x - eye.x) * lookX + (z - eye.z) * lookZ < distance - SAME_PLACE
        return isBefore && middleX * lookX + middleZ * lookZ + halfLength * alongLook + halfWidth * acrossLook > 0f
    }

    /** How finely it is drawn: FULL and SIMPLE as soon as they are there, until then as usual. */
    var detail = Detail.MEDIUM
        set(value) {
            field = value
            show(
                when (value) {
                    Detail.FULL -> finer()
                    Detail.MEDIUM -> null
                    Detail.SIMPLE -> simpler()
                } ?: model,
            )
        }

    private fun show(meshes: VehicleModel) {
        if (shown === meshes) return
        shown = meshes
        body.changeMesh(meshes.body)
        axles.forEachIndexed { index, axle -> axle.changeMesh(meshes.axles[index].mesh) }
        meshes.glass?.let { glass?.changeMesh(it) }
        glass?.isShown = isShown && hasGlass
    }

    /**
     * [turn] 0 drives towards -z. [driven]: meters since the last picture. [trailerTurn]: only for those with a trailer. The shadow lies on the ground: [ground] is its
     * height, [groundPitch] and [groundRoll] how it is tilted. [isLevel]: all these angles are meant from the level and not from the road with its slope, a trailer always stands on the road.
     * Keywords: move, place, pose, vehicle, shadow, ground, slope
     */
    fun moveTo(
        x: Float, z: Float, y: Float = 0f, turn: Float = 0f, pitch: Float = 0f, roll: Float = 0f, driven: Float = 0f, steered: Float = 0f, trailerTurn: Float = turn,
        ground: Float = 0f, groundPitch: Float = 0f, groundRoll: Float = 0f, isLevel: Boolean = false,
    ) {
        this.x = x
        this.z = z
        this.turn = turn
        body.moveTo(x, y, z, turn = turn, pitch = pitch, roll = roll, isLevel = isLevel)
        shadow.moveTo(x, ground + CONTACT_SHADOW_LIFT, z, turn = turn, pitch = groundPitch, roll = groundRoll, scaleX = (1f - (y - ground) / SHADOW_UNTIL_HEIGHT).coerceIn(0f, 1f), isLevel = isLevel)
        rolled = (rolled + driven) % ROLLED_AT_MOST
        model.axles.forEachIndexed { index, axle -> axles[index].moveTo(axle.x, axle.radius, axle.at, turn = if (axle.isSteered) steered else 0f, pitch = -(rolled / axle.radius) % FULL_TURN) }
        trailer?.run { vehicle.moveTo(x + sin(turn) * hitch, z + cos(turn) * hitch, turn = trailerTurn, driven = driven) }
    }

    fun paint(color: LightColor) = lacquer.paint(color)

    /** As it looks after everything in [damage]. */
    fun show(damage: CarDamage) {
        val dents = damage.dents()
        lacquer.dent(dents)
        glows.breakLamps(dents)
        isGlassBroken = damage.isGlassBroken
        if (isGlassBroken) glass?.isShown = false
    }

    fun switch(lights: VehicleLights) {
        trailer?.vehicle?.switch(lights)
        lacquer.switchLights(lights)
        this.lights = lights
    }

    private companion object {
        const val FULL_TURN = 6.2831855f

        /** With bigger numbers the wheels would not turn evenly any more. */
        const val ROLLED_AT_MOST = 1_000f

        /** In meters, the camera has a bit of space to both sides. */
        const val ROOM_ASIDE = 0.4f
        const val SAME_PLACE = 0.01f

        /** Higher above the road it doesn't darken it any more. */
        const val SHADOW_UNTIL_HEIGHT = 7f
    }
}

/** Where the driver looks from: [height] above the ground and [ahead] of the middle of the vehicle, in meters. */
internal class DriversEye(val height: Float, val ahead: Float) {
    companion object {
        private const val HEIGHT_SHARE = 0.8f
        private const val LOWEST = 1.05f
        private const val HIGHEST = 1.7f
        private const val BEFORE_BODY = 0.55f

        /**
         * Right before everything of the [body] that is as high as the eyes, so that no part of it is in the way and the bonnet is still seen.
         * Keywords: driver, eye, view, windscreen, first person, camera, mesh
         */
        fun of(body: MeshShape): DriversEye {
            val corners = (0 until body.cornerCount).map { body.positions[it * 3 + 1] to -body.positions[it * 3 + 2] }
            val height = (corners.maxOf { (up, _) -> up } * HEIGHT_SHARE).coerceIn(LOWEST, HIGHEST)
            return DriversEye(height, ahead = (corners.filter { (up, _) -> up >= height - 0.1f }.maxOfOrNull { (_, ahead) -> ahead } ?: 0f) + BEFORE_BODY)
        }
    }
}
