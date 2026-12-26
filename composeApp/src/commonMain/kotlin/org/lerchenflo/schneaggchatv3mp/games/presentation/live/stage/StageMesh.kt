package org.lerchenflo.schneaggchatv3mp.games.presentation.live.stage

import io.github.erkko68.filament.Box
import io.github.erkko68.filament.Engine
import io.github.erkko68.filament.IndexBuffer
import io.github.erkko68.filament.SurfaceOrientation
import io.github.erkko68.filament.VertexBuffer
import io.github.erkko68.filament.VertexBuffer.AttributeType
import io.github.erkko68.filament.VertexBuffer.VertexAttribute
import io.github.erkko68.filament.toBytes

/** A [MeshShape] on the graphics chip. Many things can show the same one. */
internal class StageMesh(val vertices: VertexBuffer, val indices: IndexBuffer, val bounds: Box)

/**
 * [bendRoom]: how far the bent world can move the shape sideways or down. It is bent only while drawing, so without
 * this room things at the edge of the picture would be left out too early.
 */
internal fun MeshShape.upload(engine: Engine, bendRoom: Float = 0f, pictureCorners: FloatArray? = null): StageMesh {
    val (middle, half) = bounds(margin = Point3(bendRoom, bendRoom, 0f))
    return StageMesh(
        vertices = uploadCorners(engine, pictureCorners),
        indices = uploadIndices(engine),
        bounds = Box(floatArrayOf(middle.x, middle.y, middle.z), floatArrayOf(half.x, half.y, half.z)),
    )
}

internal fun StageMesh.destroy(engine: Engine) {
    engine.destroy(vertices)
    engine.destroy(indices)
}

private fun MeshShape.uploadCorners(engine: Engine, pictureCorners: FloatArray?): VertexBuffer {
    val builder = VertexBuffer.Builder()
        .vertexCount(cornerCount)
        .bufferCount(if (pictureCorners == null) 3 else 4)
        .attribute(VertexAttribute.POSITION, 0, AttributeType.FLOAT3)
        .attribute(VertexAttribute.TANGENTS, 1, AttributeType.SHORT4)
        .normalized(VertexAttribute.TANGENTS)
        .attribute(VertexAttribute.COLOR, 2, AttributeType.UBYTE4)
        .normalized(VertexAttribute.COLOR)
    if (pictureCorners != null) builder.attribute(VertexAttribute.UV0, 3, AttributeType.FLOAT2)
    return builder.build(engine).apply {
        setBufferAt(engine, 0, positions.toBytes())
        setBufferAt(engine, 1, normalFrames().toBytes())
        setBufferAt(engine, 2, colors)
        if (pictureCorners != null) setBufferAt(engine, 3, pictureCorners.toBytes())
    }
}

private fun MeshShape.uploadIndices(engine: Engine): IndexBuffer = IndexBuffer.Builder()
    .indexCount(indices.size)
    .bufferType(if (hasSmallIndices) IndexBuffer.IndexType.USHORT else IndexBuffer.IndexType.UINT)
    .build(engine)
    .also { it.setBuffer(engine, if (hasSmallIndices) ShortArray(indices.size) { index -> indices[index].toShort() }.toBytes() else indices.toBytes()) }

/** On iPhones this number does not stand for a corner, it begins a new strip of triangles. */
private const val RESTART_INDEX = 0xFFFF

/** Half the memory on the graphics chip. */
private val MeshShape.hasSmallIndices get() = cornerCount < RESTART_INDEX

/** Lit materials want the normals as packed rotations. */
private fun MeshShape.normalFrames(): ShortArray {
    val frames = ShortArray(cornerCount * 4)
    val orientation = checkNotNull(SurfaceOrientation.Builder().vertexCount(cornerCount).normals(normals).build())
    orientation.getQuats(frames, cornerCount)
    orientation.destroy()
    return frames
}
