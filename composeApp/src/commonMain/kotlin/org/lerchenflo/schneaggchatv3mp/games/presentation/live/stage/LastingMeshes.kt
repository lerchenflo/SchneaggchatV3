package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.Volatile

/**
 * Shapes that several pictures need, one after the other. They are worked out and uploaded only once as long as the
 * engine is there. From then on they are only on the graphics chip, the app's own memory is free again.
 */
internal class LastingMeshes<Shapes : Any, Meshes : Any>(
    private val build: () -> Shapes,
    private val upload: (Shapes, uploadOne: (MeshShape) -> StageMesh) -> Meshes,
) {
    private val building = Mutex()

    @Volatile
    private var shapes: Shapes? = null

    @Volatile
    private var meshes: Meshes? = null

    val isPrepared: Boolean get() = shapes != null || meshes != null

    /** Takes long, so away from the main thread. Counts only as long as somebody holds the engine. */
    suspend fun prepare() = building.withLock { if (!isPrepared) shapes = build() }

    /** On the main thread. Without [prepare] it has to wait for the shapes. */
    fun on(engine: StageEngine): Meshes = meshes ?: upload(shapes ?: build(), engine::uploadLasting).also {
        meshes = it
        shapes = null
        engine.whenClosing { meshes = null }
    }
}
