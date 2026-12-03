package com.example.gl3d

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Lightweight interleaved [x, y, z, nx, ny, nz] OpenGL ES mesh.
 * Built once on GL surface creation and reused for every draw call (zero per-frame allocations).
 */
class GlMesh(
    vertices: FloatArray,
    indices: ShortArray
) {
    val vertexBuffer: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    val indexBuffer: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
        .order(ByteOrder.nativeOrder())
        .asShortBuffer()
        .apply {
            put(indices)
            position(0)
        }

    val indexCount: Int = indices.size

    companion object {
        const val FLOATS_PER_VERTEX = 6
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

object GlMeshLibrary {

    fun createAll(): Map<GlPrimitive, GlMesh> = mapOf(
        GlPrimitive.SPHERE to createSphere(),
        GlPrimitive.BOX to createBox(),
        GlPrimitive.CYLINDER to createCylinder(),
        GlPrimitive.CONE to createCone(),
        GlPrimitive.TORUS to createTorus(),
        GlPrimitive.DISC to createDisc()
    )

    fun buildUnitMeshArrays(primitive: GlPrimitive): Pair<FloatArray, ShortArray> = when (primitive) {
        GlPrimitive.SPHERE -> buildSphereArrays()
        GlPrimitive.BOX -> buildBoxArrays()
        GlPrimitive.CYLINDER -> buildCylinderArrays()
        GlPrimitive.CONE -> buildConeArrays()
        GlPrimitive.TORUS -> buildTorusArrays()
        GlPrimitive.DISC -> buildDiscArrays()
    }

    private fun createSphere(): GlMesh {
        val (v, i) = buildSphereArrays()
        return GlMesh(v, i)
    }

    private fun createBox(): GlMesh {
        val (v, i) = buildBoxArrays()
        return GlMesh(v, i)
    }

    private fun createCylinder(): GlMesh {
        val (v, i) = buildCylinderArrays()
        return GlMesh(v, i)
    }

    private fun createCone(): GlMesh {
        val (v, i) = buildConeArrays()
        return GlMesh(v, i)
    }

    private fun createTorus(): GlMesh {
        val (v, i) = buildTorusArrays()
        return GlMesh(v, i)
    }

    private fun createDisc(): GlMesh {
        val (v, i) = buildDiscArrays()
        return GlMesh(v, i)
    }

    fun buildSphereArrays(latSegs: Int = 14, lonSegs: Int = 20): Pair<FloatArray, ShortArray> {
        val radius = 0.5f
        val verts = ArrayList<Float>((latSegs + 1) * (lonSegs + 1) * 6)
        val inds = ArrayList<Short>(latSegs * lonSegs * 6)

        for (lat in 0..latSegs) {
            val theta = (lat.toFloat() / latSegs.toFloat()) * PI.toFloat()
            val sinT = sin(theta)
            val cosT = cos(theta)
            for (lon in 0..lonSegs) {
                val phi = (lon.toFloat() / lonSegs.toFloat()) * (2f * PI.toFloat())
                val sinP = sin(phi)
                val cosP = cos(phi)
                val nx = cosP * sinT
                val ny = cosT
                val nz = sinP * sinT
                verts.add(nx * radius)
                verts.add(ny * radius)
                verts.add(nz * radius)
                verts.add(nx)
                verts.add(ny)
                verts.add(nz)
            }
        }

        val stride = lonSegs + 1
        for (lat in 0 until latSegs) {
            for (lon in 0 until lonSegs) {
                val first = (lat * stride + lon).toShort()
                val second = (first + stride).toShort()
                inds.add(first)
                inds.add(second)
                inds.add((first + 1).toShort())

                inds.add(second)
                inds.add((second + 1).toShort())
                inds.add((first + 1).toShort())
            }
        }
        return verts.toFloatArray() to inds.toShortArray()
    }

    fun buildBoxArrays(): Pair<FloatArray, ShortArray> {
        val h = 0.5f
        val vertices = floatArrayOf(
            // Front (+Z)
            -h, -h,  h,  0f,  0f,  1f,
             h, -h,  h,  0f,  0f,  1f,
             h,  h,  h,  0f,  0f,  1f,
            -h,  h,  h,  0f,  0f,  1f,
            // Back (-Z)
             h, -h, -h,  0f,  0f, -1f,
            -h, -h, -h,  0f,  0f, -1f,
            -h,  h, -h,  0f,  0f, -1f,
             h,  h, -h,  0f,  0f, -1f,
            // Top (+Y)
            -h,  h,  h,  0f,  1f,  0f,
             h,  h,  h,  0f,  1f,  0f,
             h,  h, -h,  0f,  1f,  0f,
            -h,  h, -h,  0f,  1f,  0f,
            // Bottom (-Y)
            -h, -h, -h,  0f, -1f,  0f,
             h, -h, -h,  0f, -1f,  0f,
             h, -h,  h,  0f, -1f,  0f,
            -h, -h,  h,  0f, -1f,  0f,
            // Right (+X)
             h, -h,  h,  1f,  0f,  0f,
             h, -h, -h,  1f,  0f,  0f,
             h,  h, -h,  1f,  0f,  0f,
             h,  h,  h,  1f,  0f,  0f,
            // Left (-X)
            -h, -h, -h, -1f,  0f,  0f,
            -h, -h,  h, -1f,  0f,  0f,
            -h,  h,  h, -1f,  0f,  0f,
            -h,  h, -h, -1f,  0f,  0f
        )
        val indices = ShortArray(36)
        for (face in 0 until 6) {
            val vBase = (face * 4).toShort()
            val iBase = face * 6
            indices[iBase] = vBase
            indices[iBase + 1] = (vBase + 1).toShort()
            indices[iBase + 2] = (vBase + 2).toShort()
            indices[iBase + 3] = vBase
            indices[iBase + 4] = (vBase + 2).toShort()
            indices[iBase + 5] = (vBase + 3).toShort()
        }
        return vertices to indices
    }

    fun buildCylinderArrays(segments: Int = 20): Pair<FloatArray, ShortArray> {
        val r = 0.5f
        val halfH = 0.5f
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()

        // Side ring bottom & top
        for (i in 0..segments) {
            val a = (i.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
            val nx = cos(a)
            val nz = sin(a)
            verts.addAll(listOf(nx * r, -halfH, nz * r, nx, 0f, nz))
            verts.addAll(listOf(nx * r, halfH, nz * r, nx, 0f, nz))
        }
        for (i in 0 until segments) {
            val b0 = (i * 2).toShort()
            val t0 = (b0 + 1).toShort()
            val b1 = (b0 + 2).toShort()
            val t1 = (b0 + 3).toShort()
            inds.addAll(listOf(b0, t0, t1, b0, t1, b1))
        }

        // Top cap
        val topCenterIdx = (verts.size / 6).toShort()
        verts.addAll(listOf(0f, halfH, 0f, 0f, 1f, 0f))
        val topRingStart = (verts.size / 6).toShort()
        for (i in 0..segments) {
            val a = (i.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
            verts.addAll(listOf(cos(a) * r, halfH, sin(a) * r, 0f, 1f, 0f))
        }
        for (i in 0 until segments) {
            inds.addAll(listOf(topCenterIdx, (topRingStart + i + 1).toShort(), (topRingStart + i).toShort()))
        }

        // Bottom cap
        val botCenterIdx = (verts.size / 6).toShort()
        verts.addAll(listOf(0f, -halfH, 0f, 0f, -1f, 0f))
        val botRingStart = (verts.size / 6).toShort()
        for (i in 0..segments) {
            val a = (i.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
            verts.addAll(listOf(cos(a) * r, -halfH, sin(a) * r, 0f, -1f, 0f))
        }
        for (i in 0 until segments) {
            inds.addAll(listOf(botCenterIdx, (botRingStart + i).toShort(), (botRingStart + i + 1).toShort()))
        }

        return verts.toFloatArray() to inds.toShortArray()
    }

    fun buildConeArrays(segments: Int = 20): Pair<FloatArray, ShortArray> {
        val r = 0.5f
        val halfH = 0.5f
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val slopeLen = sqrt(r * r + 1f)
        val ny = r / slopeLen
        val nHoriz = 1f / slopeLen

        for (i in 0..segments) {
            val a = (i.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
            val nx = cos(a) * nHoriz
            val nz = sin(a) * nHoriz
            verts.addAll(listOf(cos(a) * r, -halfH, sin(a) * r, nx, ny, nz))
            verts.addAll(listOf(0f, halfH, 0f, nx, ny, nz))
        }
        for (i in 0 until segments) {
            val b0 = (i * 2).toShort()
            val tip = (b0 + 1).toShort()
            val b1 = (b0 + 2).toShort()
            inds.addAll(listOf(b0, tip, b1))
        }

        val botCenter = (verts.size / 6).toShort()
        verts.addAll(listOf(0f, -halfH, 0f, 0f, -1f, 0f))
        val botStart = (verts.size / 6).toShort()
        for (i in 0..segments) {
            val a = (i.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
            verts.addAll(listOf(cos(a) * r, -halfH, sin(a) * r, 0f, -1f, 0f))
        }
        for (i in 0 until segments) {
            inds.addAll(listOf(botCenter, (botStart + i).toShort(), (botStart + i + 1).toShort()))
        }
        return verts.toFloatArray() to inds.toShortArray()
    }

    fun buildTorusArrays(
        majorSegs: Int = 24,
        minorSegs: Int = 12,
        majorR: Float = 0.36f,
        minorR: Float = 0.14f
    ): Pair<FloatArray, ShortArray> {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()

        for (i in 0..majorSegs) {
            val u = (i.toFloat() / majorSegs.toFloat()) * (2f * PI.toFloat())
            val cosU = cos(u)
            val sinU = sin(u)
            for (j in 0..minorSegs) {
                val v = (j.toFloat() / minorSegs.toFloat()) * (2f * PI.toFloat())
                val cosV = cos(v)
                val sinV = sin(v)
                val ring = majorR + minorR * cosV
                val x = ring * cosU
                val y = minorR * sinV
                val z = ring * sinU
                val nx = cosV * cosU
                val ny = sinV
                val nz = cosV * sinU
                verts.addAll(listOf(x, y, z, nx, ny, nz))
            }
        }
        val stride = minorSegs + 1
        for (i in 0 until majorSegs) {
            for (j in 0 until minorSegs) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                inds.addAll(listOf(a, b, (a + 1).toShort(), b, (b + 1).toShort(), (a + 1).toShort()))
            }
        }
        return verts.toFloatArray() to inds.toShortArray()
    }

    fun buildDiscArrays(segments: Int = 24): Pair<FloatArray, ShortArray> {
        val r = 0.5f
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        verts.addAll(listOf(0f, 0f, 0f, 0f, 1f, 0f))
        for (i in 0..segments) {
            val a = (i.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
            verts.addAll(listOf(cos(a) * r, 0f, sin(a) * r, 0f, 1f, 0f))
        }
        for (i in 1..segments) {
            inds.addAll(listOf(0.toShort(), (i + 1).toShort(), i.toShort()))
        }
        return verts.toFloatArray() to inds.toShortArray()
    }
}
