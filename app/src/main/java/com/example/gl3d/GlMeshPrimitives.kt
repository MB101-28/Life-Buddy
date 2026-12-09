package com.example.gl3d

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved [x, y, z, nx, ny, nz, u, v] OpenGL ES mesh.
 * Built on GL thread with smooth beveled boxes and high-segment organic primitives.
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
        const val FLOATS_PER_VERTEX = 8
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

object GlMeshLibrary {

    fun createAll(highDetail: Boolean = true): Map<GlPrimitive, GlMesh> = mapOf(
        GlPrimitive.SPHERE to GlMesh(buildUnitMeshArrays(GlPrimitive.SPHERE, highDetail)),
        GlPrimitive.BOX to GlMesh(buildUnitMeshArrays(GlPrimitive.BOX, highDetail)),
        GlPrimitive.CYLINDER to GlMesh(buildUnitMeshArrays(GlPrimitive.CYLINDER, highDetail)),
        GlPrimitive.CONE to GlMesh(buildUnitMeshArrays(GlPrimitive.CONE, highDetail)),
        GlPrimitive.TORUS to GlMesh(buildUnitMeshArrays(GlPrimitive.TORUS, highDetail)),
        GlPrimitive.DISC to GlMesh(buildUnitMeshArrays(GlPrimitive.DISC, highDetail)),
        GlPrimitive.CAPSULE to GlMesh(buildUnitMeshArrays(GlPrimitive.CAPSULE, highDetail))
    )

    private fun GlMesh(pair: Pair<FloatArray, ShortArray>): GlMesh = GlMesh(pair.first, pair.second)

    fun buildUnitMeshArrays(
        primitive: GlPrimitive,
        highDetail: Boolean = true
    ): Pair<FloatArray, ShortArray> = when (primitive) {
        GlPrimitive.SPHERE -> if (highDetail) buildSphereArrays(30, 42) else buildSphereArrays(18, 26)
        GlPrimitive.BOX -> if (highDetail) buildBoxArrays(subdivisions = 4) else buildBoxArrays(subdivisions = 2)
        GlPrimitive.CYLINDER -> if (highDetail) buildCylinderArrays(40) else buildCylinderArrays(22)
        GlPrimitive.CONE -> if (highDetail) buildConeArrays(38) else buildConeArrays(22)
        GlPrimitive.TORUS -> if (highDetail) buildTorusArrays(44, 22) else buildTorusArrays(26, 12)
        GlPrimitive.DISC -> if (highDetail) buildDiscArrays(42) else buildDiscArrays(24)
        GlPrimitive.CAPSULE -> if (highDetail) buildCapsuleArrays(28, 12) else buildCapsuleArrays(16, 6)
    }

    fun buildSphereArrays(latSegs: Int = 28, lonSegs: Int = 38): Pair<FloatArray, ShortArray> {
        val radius = 0.5f
        val verts = ArrayList<Float>((latSegs + 1) * (lonSegs + 1) * 8)
        val inds = ArrayList<Short>(latSegs * lonSegs * 6)

        for (lat in 0..latSegs) {
            val vCoord = lat.toFloat() / latSegs.toFloat()
            val theta = vCoord * PI.toFloat()
            val sinT = sin(theta)
            val cosT = cos(theta)
            for (lon in 0..lonSegs) {
                val uCoord = lon.toFloat() / lonSegs.toFloat()
                val phi = uCoord * (2f * PI.toFloat())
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
                verts.add(uCoord)
                verts.add(vCoord)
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

    fun buildCapsuleArrays(lonSegs: Int = 26, hemiRings: Int = 10): Pair<FloatArray, ShortArray> {
        val radius = 0.36f
        val halfCyl = 0.14f
        val totalLat = hemiRings * 2 + 1
        val verts = ArrayList<Float>((totalLat + 1) * (lonSegs + 1) * 8)
        val inds = ArrayList<Short>(totalLat * lonSegs * 6)

        val profile = ArrayList<Triple<Float, Float, Float>>() // y, r, ny
        for (i in 0..hemiRings) {
            val a = (i.toFloat() / hemiRings.toFloat()) * (PI.toFloat() * 0.5f)
            val ny = cos(a)
            val nr = sin(a)
            profile.add(Triple(halfCyl + radius * ny, radius * nr, ny))
        }
        for (i in 0..hemiRings) {
            val a = (i.toFloat() / hemiRings.toFloat()) * (PI.toFloat() * 0.5f)
            val ny = -sin(a)
            val nr = cos(a)
            profile.add(Triple(-halfCyl + radius * ny, radius * nr, ny))
        }

        for ((ringIdx, ring) in profile.withIndex()) {
            val (py, pr, ny) = ring
            val nr = sqrt((1f - ny * ny).coerceAtLeast(0f))
            val vCoord = ringIdx.toFloat() / (profile.size - 1).coerceAtLeast(1).toFloat()
            for (lon in 0..lonSegs) {
                val uCoord = lon.toFloat() / lonSegs.toFloat()
                val phi = uCoord * (2f * PI.toFloat())
                val cosP = cos(phi)
                val sinP = sin(phi)
                verts.add(cosP * pr)
                verts.add(py)
                verts.add(sinP * pr)
                verts.add(cosP * nr)
                verts.add(ny)
                verts.add(sinP * nr)
                verts.add(uCoord)
                verts.add(vCoord)
            }
        }

        val stride = lonSegs + 1
        for (ring in 0 until profile.size - 1) {
            for (lon in 0 until lonSegs) {
                val a = (ring * stride + lon).toShort()
                val b = (a + stride).toShort()
                inds.add(a)
                inds.add(b)
                inds.add((a + 1).toShort())
                inds.add(b)
                inds.add((b + 1).toShort())
                inds.add((a + 1).toShort())
            }
        }
        return verts.toFloatArray() to inds.toShortArray()
    }

    /**
     * Smooth beveled/chamfered unit box in [-0.5, 0.5]^3.
     * Edge-loop grid points align watertight across all 6 faces with smooth edge normals so
     * furniture, shelves, frames, and accessories catch natural specular highlights.
     */
    fun buildBoxArrays(subdivisions: Int = 4): Pair<FloatArray, ShortArray> {
        val h = 0.5f
        val bevel = 0.06f
        val inner = h - bevel
        val stops: FloatArray = when (subdivisions.coerceIn(1, 6)) {
            1 -> floatArrayOf(0f, 1f)
            2 -> floatArrayOf(0f, 0.5f, 1f)
            3 -> floatArrayOf(0f, bevel, 1f - bevel, 1f)
            4 -> floatArrayOf(0f, bevel, 0.5f, 1f - bevel, 1f)
            5 -> floatArrayOf(0f, bevel * 0.65f, 0.35f, 0.65f, 1f - bevel * 0.65f, 1f)
            else -> floatArrayOf(0f, bevel * 0.55f, bevel * 1.4f, 0.5f, 1f - bevel * 1.4f, 1f - bevel * 0.55f, 1f)
        }
        val n = stops.size - 1
        val verts = ArrayList<Float>(6 * (n + 1) * (n + 1) * 8)
        val inds = ArrayList<Short>(6 * n * n * 6)

        fun bevelPointAndNormal(
            px: Float, py: Float, pz: Float,
            faceNx: Float, faceNy: Float, faceNz: Float
        ): FloatArray {
            if (n <= 1) return floatArrayOf(px, py, pz, faceNx, faceNy, faceNz)
            val cx = px.coerceIn(-inner, inner)
            val cy = py.coerceIn(-inner, inner)
            val cz = pz.coerceIn(-inner, inner)
            val dx = px - cx
            val dy = py - cy
            val dz = pz - cz
            val distSq = dx * dx + dy * dy + dz * dz
            if (distSq < 1e-7f) {
                return floatArrayOf(px, py, pz, faceNx, faceNy, faceNz)
            }
            val dist = sqrt(distSq)
            val inv = bevel / dist
            val rx = cx + dx * inv
            val ry = cy + dy * inv
            val rz = cz + dz * inv
            // Smooth edge normal blending toward sphere-corner normal for crisp highlight bevels
            val bnx = faceNx * 0.25f + (dx / dist) * 0.75f
            val bny = faceNy * 0.25f + (dy / dist) * 0.75f
            val bnz = faceNz * 0.25f + (dz / dist) * 0.75f
            val nLen = sqrt(bnx * bnx + bny * bny + bnz * bnz).coerceAtLeast(1e-5f)
            return floatArrayOf(rx, ry, rz, bnx / nLen, bny / nLen, bnz / nLen)
        }

        fun addFace(
            originX: Float, originY: Float, originZ: Float,
            rightX: Float, rightY: Float, rightZ: Float,
            upX: Float, upY: Float, upZ: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            val baseVertex = (verts.size / 8).toShort()
            for (iy in 0..n) {
                val v = stops[iy]
                for (ix in 0..n) {
                    val u = stops[ix]
                    val px = originX + rightX * u + upX * v
                    val py = originY + rightY * u + upY * v
                    val pz = originZ + rightZ * u + upZ * v
                    val out = bevelPointAndNormal(px, py, pz, nx, ny, nz)
                    verts.add(out[0]); verts.add(out[1]); verts.add(out[2])
                    verts.add(out[3]); verts.add(out[4]); verts.add(out[5])
                    verts.add(u); verts.add(v)
                }
            }
            val rowStride = n + 1
            for (iy in 0 until n) {
                for (ix in 0 until n) {
                    val a = (baseVertex + iy * rowStride + ix).toShort()
                    val b = (a + 1).toShort()
                    val c = (a + rowStride + 1).toShort()
                    val d = (a + rowStride).toShort()
                    inds.add(a); inds.add(b); inds.add(c)
                    inds.add(a); inds.add(c); inds.add(d)
                }
            }
        }

        addFace(-h, -h, h, 1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        addFace(h, -h, -h, -1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, -1f)
        addFace(-h, h, h, 1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f)
        addFace(-h, -h, -h, 1f, 0f, 0f, 0f, 0f, 1f, 0f, -1f, 0f)
        addFace(h, -h, h, 0f, 0f, -1f, 0f, 1f, 0f, 1f, 0f, 0f)
        addFace(-h, -h, -h, 0f, 0f, 1f, 0f, 1f, 0f, -1f, 0f, 0f)

        return verts.toFloatArray() to inds.toShortArray()
    }

    fun buildCylinderArrays(segments: Int = 36): Pair<FloatArray, ShortArray> {
        val r = 0.5f
        val halfH = 0.5f
        val chamfer = 0.03f
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()

        // Profile rings along Y for subtly chamfered top/bottom cylinder rims
        val profile = arrayOf(
            Triple(-halfH, r - chamfer, -0.45f),
            Triple(-halfH + chamfer, r, 0f),
            Triple(halfH - chamfer, r, 0f),
            Triple(halfH, r - chamfer, 0.45f)
        )
        for ((ringIdx, ring) in profile.withIndex()) {
            val (py, pr, ny) = ring
            val nHoriz = sqrt((1f - ny * ny).coerceAtLeast(0.01f))
            val v = ringIdx.toFloat() / (profile.size - 1).toFloat()
            for (i in 0..segments) {
                val u = i.toFloat() / segments.toFloat()
                val a = u * (2f * PI.toFloat())
                val cx = cos(a)
                val cz = sin(a)
                verts.addAll(listOf(cx * pr, py, cz * pr, cx * nHoriz, ny, cz * nHoriz, u, v))
            }
        }
        val stride = segments + 1
        for (ringIdx in 0 until profile.size - 1) {
            for (i in 0 until segments) {
                val b0 = (ringIdx * stride + i).toShort()
                val t0 = (b0 + stride).toShort()
                val b1 = (b0 + 1).toShort()
                val t1 = (t0 + 1).toShort()
                inds.addAll(listOf(b0, t0, t1, b0, t1, b1))
            }
        }

        // Top cap
        val topCenterIdx = (verts.size / 8).toShort()
        verts.addAll(listOf(0f, halfH, 0f, 0f, 1f, 0f, 0.5f, 0.5f))
        val topRingStart = (verts.size / 8).toShort()
        for (i in 0..segments) {
            val a = (i.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
            val cx = cos(a)
            val cz = sin(a)
            val capR = r - chamfer
            verts.addAll(listOf(cx * capR, halfH, cz * capR, 0f, 1f, 0f, 0.5f + cx * 0.5f, 0.5f + cz * 0.5f))
        }
        for (i in 0 until segments) {
            inds.addAll(listOf(topCenterIdx, (topRingStart + i + 1).toShort(), (topRingStart + i).toShort()))
        }

        // Bottom cap
        val botCenterIdx = (verts.size / 8).toShort()
        verts.addAll(listOf(0f, -halfH, 0f, 0f, -1f, 0f, 0.5f, 0.5f))
        val botRingStart = (verts.size / 8).toShort()
        for (i in 0..segments) {
            val a = (i.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
            val cx = cos(a)
            val cz = sin(a)
            val capR = r - chamfer
            verts.addAll(listOf(cx * capR, -halfH, cz * capR, 0f, -1f, 0f, 0.5f + cx * 0.5f, 0.5f + cz * 0.5f))
        }
        for (i in 0 until segments) {
            inds.addAll(listOf(botCenterIdx, (botRingStart + i).toShort(), (botRingStart + i + 1).toShort()))
        }

        return verts.toFloatArray() to inds.toShortArray()
    }

    fun buildConeArrays(segments: Int = 34): Pair<FloatArray, ShortArray> {
        val r = 0.5f
        val halfH = 0.5f
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val slopeLen = sqrt(r * r + 1f)
        val ny = r / slopeLen
        val nHoriz = 1f / slopeLen

        // Rounded organic tip cap + flared base ring for smooth shading
        val rings = arrayOf(
            Triple(-halfH, r, ny),
            Triple(0f, r * 0.52f, ny),
            Triple(halfH - 0.04f, 0.055f, (ny + 0.35f).coerceAtMost(0.95f))
        )
        for ((ringIdx, ring) in rings.withIndex()) {
            val (py, pr, rny) = ring
            val rHoriz = sqrt((1f - rny * rny).coerceAtLeast(0.01f))
            val v = ringIdx.toFloat() / rings.size.toFloat()
            for (i in 0..segments) {
                val u = i.toFloat() / segments.toFloat()
                val a = u * (2f * PI.toFloat())
                val cx = cos(a)
                val cz = sin(a)
                verts.addAll(listOf(cx * pr, py, cz * pr, cx * rHoriz, rny, cz * rHoriz, u, v))
            }
        }
        val stride = segments + 1
        for (ringIdx in 0 until rings.size - 1) {
            for (i in 0 until segments) {
                val b0 = (ringIdx * stride + i).toShort()
                val t0 = (b0 + stride).toShort()
                val b1 = (b0 + 1).toShort()
                val t1 = (t0 + 1).toShort()
                inds.addAll(listOf(b0, t0, t1, b0, t1, b1))
            }
        }
        val tipCenter = (verts.size / 8).toShort()
        verts.addAll(listOf(0f, halfH, 0f, 0f, 1f, 0f, 0.5f, 1f))
        val topRingStart = ((rings.size - 1) * stride).toShort()
        for (i in 0 until segments) {
            inds.addAll(listOf((topRingStart + i).toShort(), tipCenter, (topRingStart + i + 1).toShort()))
        }

        val botCenter = (verts.size / 8).toShort()
        verts.addAll(listOf(0f, -halfH, 0f, 0f, -1f, 0f, 0.5f, 0.5f))
        val botStart = (verts.size / 8).toShort()
        for (i in 0..segments) {
            val a = (i.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
            val cx = cos(a)
            val cz = sin(a)
            verts.addAll(listOf(cx * r, -halfH, cz * r, 0f, -1f, 0f, 0.5f + cx * 0.5f, 0.5f + cz * 0.5f))
        }
        for (i in 0 until segments) {
            inds.addAll(listOf(botCenter, (botStart + i).toShort(), (botStart + i + 1).toShort()))
        }
        return verts.toFloatArray() to inds.toShortArray()
    }

    fun buildTorusArrays(
        majorSegs: Int = 36,
        minorSegs: Int = 18,
        majorR: Float = 0.36f,
        minorR: Float = 0.14f
    ): Pair<FloatArray, ShortArray> {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()

        for (i in 0..majorSegs) {
            val uCoord = i.toFloat() / majorSegs.toFloat()
            val u = uCoord * (2f * PI.toFloat())
            val cosU = cos(u)
            val sinU = sin(u)
            for (j in 0..minorSegs) {
                val vCoord = j.toFloat() / minorSegs.toFloat()
                val v = vCoord * (2f * PI.toFloat())
                val cosV = cos(v)
                val sinV = sin(v)
                val ring = majorR + minorR * cosV
                val x = ring * cosU
                val y = minorR * sinV
                val z = ring * sinU
                val nx = cosV * cosU
                val ny = sinV
                val nz = cosV * sinU
                verts.addAll(listOf(x, y, z, nx, ny, nz, uCoord, vCoord))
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

    fun buildDiscArrays(segments: Int = 36): Pair<FloatArray, ShortArray> {
        val r = 0.5f
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        verts.addAll(listOf(0f, 0f, 0f, 0f, 1f, 0f, 0.5f, 0.5f))
        for (i in 0..segments) {
            val a = (i.toFloat() / segments.toFloat()) * (2f * PI.toFloat())
            val cx = cos(a)
            val cz = sin(a)
            verts.addAll(listOf(cx * r, 0f, cz * r, 0f, 1f, 0f, 0.5f + cx * 0.5f, 0.5f + cz * 0.5f))
        }
        for (i in 1..segments) {
            inds.addAll(listOf(0.toShort(), (i + 1).toShort(), i.toShort()))
        }
        return verts.toFloatArray() to inds.toShortArray()
    }
}
