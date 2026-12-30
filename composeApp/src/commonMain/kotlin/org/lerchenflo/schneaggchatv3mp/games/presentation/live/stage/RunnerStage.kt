package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.Entity
import io.github.erkko68.filament.IndexBuffer
import io.github.erkko68.filament.IndirectLight
import io.github.erkko68.filament.InstanceBuffer
import io.github.erkko68.filament.LightManager
import io.github.erkko68.filament.Material
import io.github.erkko68.filament.MaterialInstance
import io.github.erkko68.filament.RenderableManager
import io.github.erkko68.filament.Scene
import io.github.erkko68.filament.Skybox
import io.github.erkko68.filament.Texture
import io.github.erkko68.filament.TextureSampler
import io.github.erkko68.filament.VertexBuffer
import io.github.erkko68.filament.toBytes
import org.lerchenflo.schneaggchatv3mp.games.domain.live.PictureQuality

/**
 * The 3D world on the graphics chip: light, sky and things standing in it. Everything is uploaded once; for a new
 * picture only the places of the moving things change. Has to be used from the main thread.
 */
internal class RunnerStage(private val stageEngine: StageEngine, private val scene: Scene) {
    private val engine = stageEngine.filament
    private val bentPaints = mutableListOf<MaterialInstance>()
    private val mirrors = mutableListOf<MaterialInstance>()
    private var mood: StageMood? = null
    private var bendX = 0f
    private var bendY = 0f
    private val meshes = mutableListOf<StageMesh>()
    private val textures = mutableListOf<Texture>()
    private val instanceBuffers = mutableListOf<InstanceBuffer>()
    private val entities = mutableListOf<Entity>()

    /** Where the track leads, null for a straight one. To be set before anything is moved. */
    var course: StageCourse? = null

    /** How the picture should be right now: as the player wants it, or as the device manages it. */
    var quality = PictureQuality.BEST

    /** Only what is needed to play should be shown. */
    val isPlain: Boolean get() = quality == PictureQuality.SIMPLE

    val matte: MaterialInstance = createPaint(roughness = 0.85f)
    private val sky = createSky()
    private var emptySky: Skybox? = null
    private val sun = createSun()
    private var ambient: IndirectLight? = null

    fun mesh(shape: MeshShape, bendRoom: Float = 0f): StageMesh = shape.upload(engine, bendRoom).also(meshes::add)

    /**
     * Gives back a [mesh] that no shown thing has any more. A thing that had it needs another one before it is shown again.
     * Keywords: release, destroy, free, mesh, memory
     */
    fun release(mesh: StageMesh) {
        if (meshes.remove(mesh)) mesh.destroy(engine)
    }

    fun <Meshes : Any> meshes(lasting: LastingMeshes<*, Meshes>): Meshes = lasting.on(stageEngine)

    /** An own paint, for things that light up on their own (see [flash]). */
    fun createPaint(roughness: Float): MaterialInstance = createBentPaint(stageEngine.worldMaterial).also {
        it.setParameter("roughness", roughness)
    }

    /** For cars: mirrors the sky and the land around. What shines how is told by the [Finish] of each surface. */
    fun createLacquer(color: LightColor): MaterialInstance = createBentPaint(stageEngine.lacquerMaterial).also {
        it.paint(color)
        it.switchLights(VehicleLights.Off)
        it.setParameter("courseRoom", 0f)
        startMirroring(it)
    }

    /** For what has no color of its own and never gets dents: wheels and shadows. */
    val plainLacquer: MaterialInstance by lazy { createLacquer(LightColor(1f, 1f, 1f)) }

    /** See-through, for the windows of cars and the covers of their lamps. */
    val glass: MaterialInstance by lazy { createBentPaint(stageEngine.glassMaterial).also(::startMirroring) }

    private fun startMirroring(paint: MaterialInstance) {
        mood?.let(paint::mirror)
        mirrors += paint
    }

    fun createPicturePaint(picture: StagePicture): MaterialInstance = createBentPaint(stageEngine.pictureMaterial).also {
        changePicture(it, picture)
    }

    fun changePicture(paint: MaterialInstance, picture: StagePicture) = paint.setParameter("picture", upload(picture), PictureSampler)

    private fun createBentPaint(material: Material): MaterialInstance = material.createInstance().also {
        it.flash(LightColor(0f, 0f, 0f), share = 0f)
        it.setParameter("bend", bendX, bendY)
        bentPaints += it
    }

    /** [pictureCorners]: where every corner lies in the picture, two numbers each. */
    fun pictureMesh(shape: MeshShape, pictureCorners: FloatArray): StageMesh =
        shape.upload(engine, pictureCorners = pictureCorners).also(meshes::add)

    fun add(mesh: StageMesh, paint: MaterialInstance = matte, castsShadow: Boolean = true, litAs: LitThings = LitThings.VEHICLES): StageThing =
        StageThing(engine, scene, entity = buildRenderable(mesh, paint, castsShadow) { LitThings.entries.forEach { lightChannel(it.ordinal, it == litAs) } }, course = ::course)

    /** Nothing to see: a place that other things can be attached to. */
    fun addJoint(): StageThing {
        val entity = engine.entityManager.create().also(entities::add)
        engine.transformManager.create(entity)
        return StageThing(engine, scene, entity, ::course)
    }

    /** Up to 64 times the same shape (more is not possible on every device), drawn in one go. */
    fun addCrowd(mesh: StageMesh, size: Int, paint: MaterialInstance = matte, castsShadow: Boolean = true): StageCrowd {
        val places = InstanceBuffer.Builder(size).build(engine).also(instanceBuffers::add)
        val entity = buildRenderable(mesh, paint, castsShadow) { instances(size, places).culling(false) }
        return StageCrowd(places, size, thing = StageThing(engine, scene, entity, ::course), ::course)
    }

    /** Light that falls forwards (-z) and a bit down from where it stands, only on [on]. */
    fun addBeam(color: LightColor, reach: Float, on: LitThings): StageThing {
        val entity = engine.entityManager.create().also(entities::add)
        val strength = maxOf(color.red, color.green, color.blue)
        LightManager.Builder(LightManager.Type.SPOT)
            .direction(0f, BEAM_FALLS, -1f)
            .color(color.red / strength, color.green / strength, color.blue / strength)
            .intensityCandela(strength)
            .falloff(reach)
            .spotLightCone(BEAM_INSIDE, BEAM_OUTSIDE)
            .onlyOn(listOf(on))
            .build(engine, entity)
        engine.transformManager.create(entity)
        return StageThing(engine, scene, entity, ::course)
    }

    /**
     * How much the track curves sideways ([x]) and falls away ([y]) with the square of the distance. [heading]: where it
     * leads to by now in radians, the mountains move aside with it.
     */
    fun bend(x: Float, y: Float, heading: Float) {
        bendX = x
        bendY = y
        bentPaints.forEach { it.setParameter("bend", x, y) }
        sky.paint.setParameter("heading", heading)
    }

    /** Which way the camera looks, in radians to the right. The mountains stay where they are. */
    fun turnSky(heading: Float) {
        sky.paint.setParameter("heading", heading)
        sky.paint.setParameter("turned", heading)
    }

    /**
     * Without the mountains, clouds and the horizon there is only one color far away, that of the haze. It is also faster.
     * Keywords: sky, horizon, mountains, clouds, empty, plain, background
     */
    fun showSky(isShown: Boolean) {
        if (isShown == (emptySky == null)) return
        if (isShown) {
            closeEmptySky()
            scene.addEntity(sky.entity)
            return
        }
        val color = mood?.haze ?: return
        scene.remove(sky.entity)
        scene.skybox = Skybox.Builder().color(color.red, color.green, color.blue, 1f).build(engine).also { emptySky = it }
    }

    private fun closeEmptySky() {
        scene.skybox = null
        emptySky?.let(engine::destroy)
        emptySky = null
    }

    fun light(mood: StageMood) {
        this.mood = mood
        mirrors.forEach { it.mirror(mood) }
        val lights = engine.lightManager
        val strength = maxOf(mood.sun.red, mood.sun.green, mood.sun.blue).coerceAtLeast(MIN_LIGHT)
        lights.setColor(lights.getInstance(sun), mood.sun.red / strength, mood.sun.green / strength, mood.sun.blue / strength)
        lights.setIntensity(lights.getInstance(sun), strength)
        val direction = mood.sunDirection
        lights.setDirection(lights.getInstance(sun), direction.x, direction.y, direction.z)
        sky.paint.setParameter("sunDirection", direction.x, direction.y, direction.z)
        replaceAmbient(mood)
        sky.paint.setParameter("zenith", mood.zenith.red, mood.zenith.green, mood.zenith.blue)
        sky.paint.setParameter("horizon", mood.horizon.red, mood.horizon.green, mood.horizon.blue)
        sky.paint.setParameter("sunGlow", mood.sun.red, mood.sun.green, mood.sun.blue)
        sky.paint.setParameter("haze", mood.haze.red, mood.haze.green, mood.haze.blue)
        sky.paint.setParameter("mountains", mood.mountains.red, mood.mountains.green, mood.mountains.blue)
        sky.paint.setParameter("mountainHeight", mood.mountainHeight)
        sky.paint.setParameter("clouds", mood.clouds)
    }

    fun close() {
        closeEmptySky()
        scene.indirectLight = null
        ambient?.let(engine::destroy)
        scene.remove(sun)
        engine.lightManager.destroy(sun)
        engine.entityManager.destroy(sun)
        entities.forEach { entity ->
            scene.remove(entity)
            engine.destroy(entity)
            engine.entityManager.destroy(entity)
        }
        instanceBuffers.forEach(engine::destroy)
        meshes.forEach { it.destroy(engine) }
        engine.destroy(sky.vertices)
        engine.destroy(sky.indices)
        (bentPaints + sky.paint).forEach(engine::destroy)
        textures.forEach(engine::destroy)
    }

    private fun buildRenderable(
        mesh: StageMesh,
        paint: MaterialInstance,
        castsShadow: Boolean,
        extra: RenderableManager.Builder.() -> Unit = {},
    ): Entity {
        val entity = engine.entityManager.create().also(entities::add)
        RenderableManager.Builder(1)
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, mesh.vertices, mesh.indices)
            .material(0, paint)
            .boundingBox(mesh.bounds)
            .castShadows(castsShadow)
            .receiveShadows(true)
            .apply(extra)
            .build(engine, entity)
        engine.transformManager.create(entity)
        return entity
    }

    private fun createSun(): Entity {
        val entity = engine.entityManager.create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .castShadows(true)
            .onlyOn(LitThings.entries)
            .shadowOptions(
                LightManager.ShadowOptions().apply {
                    mapSize = SHADOW_MAP_SIZE
                    shadowFar = SHADOW_DISTANCE
                    stable = true
                },
            )
            .build(engine, entity)
        scene.addEntity(entity)
        return entity
    }

    /** Light from the sky above and from the ground below. */
    private fun replaceAmbient(mood: StageMood) {
        val above = mood.ambient
        val below = mood.ground
        val next = IndirectLight.Builder()
            .irradiance(
                bands = 2,
                sh = floatArrayOf(
                    (above.red + below.red) / 2, (above.green + below.green) / 2, (above.blue + below.blue) / 2,
                    (above.red - below.red) / 2, (above.green - below.green) / 2, (above.blue - below.blue) / 2,
                    0f, 0f, 0f,
                    0f, 0f, 0f,
                ),
            )
            .intensity(1f)
            .build(engine)
        scene.indirectLight = next
        ambient?.let(engine::destroy)
        ambient = next
    }

    private fun createSky(): StageSky {
        val vertices = VertexBuffer.Builder()
            .vertexCount(3)
            .bufferCount(1)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3)
            .build(engine)
        // One triangle that is bigger than the whole picture
        vertices.setBufferAt(engine, 0, floatArrayOf(-1f, -1f, 1f, 3f, -1f, 1f, -1f, 3f, 1f).toBytes())
        val indices = IndexBuffer.Builder().indexCount(3).bufferType(IndexBuffer.IndexType.USHORT).build(engine)
        indices.setBuffer(engine, shortArrayOf(0, 1, 2).toBytes())
        val paint = stageEngine.skyMaterial.createInstance().also { it.setParameter("turned", 0f) }
        val entity = engine.entityManager.create().also(entities::add)
        RenderableManager.Builder(1)
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, vertices, indices)
            .material(0, paint)
            .priority(LAST_PRIORITY)
            .culling(false)
            .castShadows(false)
            .receiveShadows(false)
            .build(engine, entity)
        scene.addEntity(entity)
        return StageSky(entity, vertices, indices, paint)
    }

    private fun upload(picture: StagePicture): Texture {
        val texture = Texture.Builder()
            .width(picture.width)
            .height(picture.height)
            .levels(PICTURE_LEVELS)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.SRGB8_A8)
            .usage(Texture.Usage.DEFAULT or Texture.Usage.GEN_MIPMAPPABLE)
            .build(engine)
        texture.setImage(
            engine,
            level = 0,
            Texture.PixelBufferDescriptor(picture.rgba, picture.rgba.size, Texture.Format.RGBA, Texture.Type.UBYTE),
        )
        texture.generateMipmaps(engine)
        textures += texture
        return texture
    }

    private class StageSky(val entity: Entity, val vertices: VertexBuffer, val indices: IndexBuffer, val paint: MaterialInstance)
}

/** A beam that is right for the road far ahead would turn a car close ahead white, so both get their own ones. */
internal enum class LitThings { VEHICLES, ROAD }

private fun LightManager.Builder.onlyOn(things: List<LitThings>) = apply { LitThings.entries.forEach { lightChannel(it.ordinal, it in things) } }

private const val SHADOW_MAP_SIZE = 2048
private const val SHADOW_DISTANCE = 70f
private const val PICTURE_LEVELS = 7
private const val LAST_PRIORITY = 7
private const val MIN_LIGHT = 0.0001f
private const val BEAM_FALLS = -0.09f

/** In radians from the middle of the beam. */
private const val BEAM_INSIDE = 0.1f
private const val BEAM_OUTSIDE = 0.6f
private const val LAND_IN_MIRROR = 0.5f
private const val ROAD_IN_MIRROR = 0.12f

private val PictureSampler = TextureSampler(
    TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,
    TextureSampler.MagFilter.LINEAR,
    TextureSampler.WrapMode.CLAMP_TO_EDGE,
)

private fun MaterialInstance.mirror(mood: StageMood) {
    setParameter("zenith", mood.zenith.red, mood.zenith.green, mood.zenith.blue)
    setParameter("horizon", mood.horizon.red, mood.horizon.green, mood.horizon.blue)
    val land = mood.mountains.mix(mood.ground, 0.5f)
    setParameter("land", land.red * LAND_IN_MIRROR, land.green * LAND_IN_MIRROR, land.blue * LAND_IN_MIRROR)
    setParameter("road", mood.horizon.red * ROAD_IN_MIRROR, mood.horizon.green * ROAD_IN_MIRROR, mood.horizon.blue * ROAD_IN_MIRROR)
}

/** Of a lacquer, see [RunnerStage.createLacquer]. */
internal fun MaterialInstance.paint(color: LightColor) = setParameter("paint", color.red, color.green, color.blue)

/** Paints the thing over with [color], from 0 (not at all) to 1 (completely). */
internal fun MaterialInstance.flash(color: LightColor, share: Float) =
    setParameter("flash", color.red, color.green, color.blue, share)
