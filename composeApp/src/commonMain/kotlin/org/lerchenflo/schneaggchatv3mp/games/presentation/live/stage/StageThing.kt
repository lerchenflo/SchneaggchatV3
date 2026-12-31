package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.Box
import io.github.erkko68.filament.Engine
import io.github.erkko68.filament.Entity
import io.github.erkko68.filament.InstanceBuffer
import io.github.erkko68.filament.RenderableManager
import io.github.erkko68.filament.Scene

/** One thing in the world. It is made once and then only moved, shown and hidden. [course]: the track it stands on, null for a straight one. */
internal class StageThing(private val engine: Engine, private val scene: Scene, private val entity: Entity, private val course: () -> StageCourse?) {
    private val matrix = FloatArray(MATRIX_SIZE)
    private var isAttached = false

    var isShown = false
        set(value) {
            if (field == value) return
            field = value
            if (value) scene.addEntity(entity) else scene.remove(entity)
        }

    /**
     * Along the track, angles in radians, see [writePose]. [isLevel]: they are meant from the level, else from the track with its slope.
     * Keywords: move, place, pose, track, tilt, level
     */
    fun moveTo(
        x: Float,
        y: Float,
        z: Float,
        turn: Float = 0f,
        pitch: Float = 0f,
        roll: Float = 0f,
        scaleX: Float = 1f,
        scaleY: Float = scaleX,
        scaleZ: Float = scaleX,
        isLevel: Boolean = false,
    ) {
        writePose(matrix, x, y, z, turn, pitch, roll, scaleX, scaleY, scaleZ)
        if (!isAttached) course()?.run { if (isLevel) carryLevel(matrix) else carry(matrix) }
        writeTransform()
    }

    /** At this place of the world itself, wherever the track leads. */
    fun stand(at: Point3) = stand(at.x, at.y, at.z)

    /**
     * At this place of the world itself, [turn]ed around y in radians.
     * Keywords: stand, place, world, land, turn
     */
    fun stand(x: Float, y: Float, z: Float, turn: Float = 0f) {
        writePose(matrix, x, y, z, turn = turn)
        writeTransform()
    }

    private fun writeTransform() {
        val transforms = engine.transformManager
        transforms.setTransform(transforms.getInstance(entity), matrix)
    }

    fun changeMesh(mesh: StageMesh, bounds: Box = mesh.bounds) {
        val renderables = engine.renderableManager
        val instance = renderables.getInstance(entity)
        renderables.setGeometryAt(instance, 0, RenderableManager.PrimitiveType.TRIANGLES, mesh.vertices, mesh.indices)
        renderables.setAxisAlignedBoundingBox(instance, bounds)
    }

    /** From now on [moveTo] is meant from [parent] on, and moves together with it. */
    fun attachTo(parent: StageThing) {
        isAttached = true
        val transforms = engine.transformManager
        transforms.setParent(transforms.getInstance(entity), transforms.getInstance(parent.entity))
    }
}

/** Many times the same shape. Write all places with [place], then [commit] once per picture. */
internal class StageCrowd(private val places: InstanceBuffer, val size: Int, val thing: StageThing, private val course: () -> StageCourse?) {
    private val matrices = FloatArray(size * MATRIX_SIZE)

    fun place(index: Int, x: Float, y: Float, z: Float, turn: Float = 0f, pitch: Float = 0f, scale: Float = 1f) {
        writePose(matrices, x, y, z, turn = turn, pitch = pitch, scaleX = scale, offset = index * MATRIX_SIZE)
        course()?.carry(matrices, index * MATRIX_SIZE)
    }

    fun hide(index: Int) = matrices.fill(0f, index * MATRIX_SIZE, (index + 1) * MATRIX_SIZE)

    fun commit() = places.setLocalTransforms(matrices)
}
