package com.example.gl3d

import com.example.model.AiGenerated3dProp
import com.example.model.Mascot3dMaterialFinish
import com.example.model.MascotAccessory
import com.example.model.MascotConfig
import com.example.model.MascotHabitat
import com.example.model.MascotMood
import com.example.model.MascotOutfit
import com.example.model.MascotPetPal
import com.example.model.MascotRoomEffect
import com.example.model.MascotSpecies
import com.example.model.PlacedRoomItem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class GlPrimitive {
    SPHERE,
    BOX,
    CYLINDER,
    CONE,
    TORUS,
    DISC,
    CAPSULE
}

data class GlPart(
    val primitive: GlPrimitive,
    val tx: Float,
    val ty: Float,
    val tz: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val rx: Float = 0f,
    val ry: Float = 0f,
    val rz: Float = 0f,
    val argb: Long,
    val emissive: Float = 0f,
    val alpha: Float = 1f,
    val roughness: Float = 0.55f,
    val metallic: Float = 0f,
    val useTexture: Boolean = false,
    val patternMode: Int = 0
)

/**
 * Pure-Kotlin 4x4 column-major matrix math & ray-plane intersection helpers.
 * Runs identically in OpenGL ES rendering and plain JVM unit tests.
 */
object GlMath {

    const val ROOM_HALF_WIDTH = 2.4f
    const val ROOM_HALF_DEPTH = 2.4f

    fun fractionToWorldXZ(xFraction: Float, yFraction: Float): Pair<Float, Float> {
        val wx = (xFraction.coerceIn(0.08f, 0.92f) - 0.5f) * 3.8f
        val wz = (yFraction.coerceIn(0.14f, 0.88f) - 0.52f) * 3.6f
        return wx to wz
    }

    fun worldXZToFraction(wx: Float, wz: Float): Pair<Float, Float> {
        val xf = (wx / 3.8f + 0.5f).coerceIn(0.08f, 0.92f)
        val yf = (wz / 3.6f + 0.52f).coerceIn(0.14f, 0.88f)
        return xf to yf
    }

    fun setIdentity(m: FloatArray) {
        for (i in 0 until 16) m[i] = 0f
        m[0] = 1f; m[5] = 1f; m[10] = 1f; m[15] = 1f
    }

    fun perspectiveM(m: FloatArray, fovYDeg: Float, aspect: Float, near: Float, far: Float) {
        val f = 1f / tan((fovYDeg * PI.toFloat() / 180f) * 0.5f)
        val rangeInv = 1f / (near - far)
        for (i in 0 until 16) m[i] = 0f
        m[0] = f / aspect.coerceAtLeast(0.1f)
        m[5] = f
        m[10] = (near + far) * rangeInv
        m[11] = -1f
        m[14] = 2f * far * near * rangeInv
    }

    fun lookAtM(
        m: FloatArray,
        eyeX: Float, eyeY: Float, eyeZ: Float,
        centerX: Float, centerY: Float, centerZ: Float,
        upX: Float, upY: Float, upZ: Float
    ) {
        var fx = centerX - eyeX
        var fy = centerY - eyeY
        var fz = centerZ - eyeZ
        val rlf = 1f / sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(1e-6f)
        fx *= rlf; fy *= rlf; fz *= rlf

        var sx = fy * upZ - fz * upY
        var sy = fz * upX - fx * upZ
        var sz = fx * upY - fy * upX
        val rls = 1f / sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(1e-6f)
        sx *= rls; sy *= rls; sz *= rls

        val ux = sy * fz - sz * fy
        val uy = sz * fx - sx * fz
        val uz = sx * fy - sy * fx

        m[0] = sx; m[4] = sy; m[8] = sz; m[12] = -(sx * eyeX + sy * eyeY + sz * eyeZ)
        m[1] = ux; m[5] = uy; m[9] = uz; m[13] = -(ux * eyeX + uy * eyeY + uz * eyeZ)
        m[2] = -fx; m[6] = -fy; m[10] = -fz; m[14] = (fx * eyeX + fy * eyeY + fz * eyeZ)
        m[3] = 0f; m[7] = 0f; m[11] = 0f; m[15] = 1f
    }

    fun multiplyMM(result: FloatArray, lhs: FloatArray, rhs: FloatArray) {
        for (col in 0 until 4) {
            val c4 = col * 4
            val r0 = rhs[c4]
            val r1 = rhs[c4 + 1]
            val r2 = rhs[c4 + 2]
            val r3 = rhs[c4 + 3]
            result[c4] = lhs[0] * r0 + lhs[4] * r1 + lhs[8] * r2 + lhs[12] * r3
            result[c4 + 1] = lhs[1] * r0 + lhs[5] * r1 + lhs[9] * r2 + lhs[13] * r3
            result[c4 + 2] = lhs[2] * r0 + lhs[6] * r1 + lhs[10] * r2 + lhs[14] * r3
            result[c4 + 3] = lhs[3] * r0 + lhs[7] * r1 + lhs[11] * r2 + lhs[15] * r3
        }
    }

    fun multiplyMV(outVec: FloatArray, m: FloatArray, x: Float, y: Float, z: Float, w: Float) {
        outVec[0] = m[0] * x + m[4] * y + m[8] * z + m[12] * w
        outVec[1] = m[1] * x + m[5] * y + m[9] * z + m[13] * w
        outVec[2] = m[2] * x + m[6] * y + m[10] * z + m[14] * w
        outVec[3] = m[3] * x + m[7] * y + m[11] * z + m[15] * w
    }

    fun invertM(invOut: FloatArray, m: FloatArray): Boolean {
        val inv = FloatArray(16)
        inv[0] = m[5] * m[10] * m[15] - m[5] * m[11] * m[14] - m[9] * m[6] * m[15] +
            m[9] * m[7] * m[14] + m[13] * m[6] * m[11] - m[13] * m[7] * m[10]
        inv[4] = -m[4] * m[10] * m[15] + m[4] * m[11] * m[14] + m[8] * m[6] * m[15] -
            m[8] * m[7] * m[14] - m[12] * m[6] * m[11] + m[12] * m[7] * m[10]
        inv[8] = m[4] * m[9] * m[15] - m[4] * m[11] * m[13] - m[8] * m[5] * m[15] +
            m[8] * m[7] * m[13] + m[12] * m[5] * m[11] - m[12] * m[7] * m[9]
        inv[12] = -m[4] * m[9] * m[14] + m[4] * m[10] * m[13] + m[8] * m[5] * m[14] -
            m[8] * m[6] * m[13] - m[12] * m[5] * m[10] + m[12] * m[6] * m[9]
        inv[1] = -m[1] * m[10] * m[15] + m[1] * m[11] * m[14] + m[9] * m[2] * m[15] -
            m[9] * m[3] * m[14] - m[13] * m[2] * m[11] + m[13] * m[3] * m[10]
        inv[5] = m[0] * m[10] * m[15] - m[0] * m[11] * m[14] - m[8] * m[2] * m[15] +
            m[8] * m[3] * m[14] + m[12] * m[2] * m[11] - m[12] * m[3] * m[10]
        inv[9] = -m[0] * m[9] * m[15] + m[0] * m[11] * m[13] + m[8] * m[1] * m[15] -
            m[8] * m[3] * m[13] - m[12] * m[1] * m[11] + m[12] * m[3] * m[9]
        inv[13] = m[0] * m[9] * m[14] - m[0] * m[10] * m[13] - m[8] * m[1] * m[14] +
            m[8] * m[2] * m[13] + m[12] * m[1] * m[10] - m[12] * m[2] * m[9]
        inv[2] = m[1] * m[6] * m[15] - m[1] * m[7] * m[14] - m[5] * m[2] * m[15] +
            m[5] * m[3] * m[14] + m[13] * m[2] * m[7] - m[13] * m[3] * m[6]
        inv[6] = -m[0] * m[6] * m[15] + m[0] * m[7] * m[14] + m[4] * m[2] * m[15] -
            m[4] * m[3] * m[14] - m[12] * m[2] * m[7] + m[12] * m[3] * m[6]
        inv[10] = m[0] * m[5] * m[15] - m[0] * m[7] * m[13] - m[4] * m[1] * m[15] +
            m[4] * m[3] * m[13] + m[12] * m[1] * m[7] - m[12] * m[3] * m[5]
        inv[14] = -m[0] * m[5] * m[14] + m[0] * m[6] * m[13] + m[4] * m[1] * m[14] -
            m[4] * m[2] * m[13] - m[12] * m[1] * m[6] + m[12] * m[2] * m[5]
        inv[3] = -m[1] * m[6] * m[11] + m[1] * m[7] * m[10] + m[5] * m[2] * m[11] -
            m[5] * m[3] * m[10] - m[9] * m[2] * m[7] + m[9] * m[3] * m[6]
        inv[7] = m[0] * m[6] * m[11] - m[0] * m[7] * m[10] - m[4] * m[2] * m[11] +
            m[4] * m[3] * m[10] + m[8] * m[2] * m[7] - m[8] * m[3] * m[6]
        inv[11] = -m[0] * m[5] * m[11] + m[0] * m[7] * m[9] + m[4] * m[1] * m[11] -
            m[4] * m[3] * m[9] - m[8] * m[1] * m[7] + m[8] * m[3] * m[5]
        inv[15] = m[0] * m[5] * m[10] - m[0] * m[6] * m[9] - m[4] * m[1] * m[10] +
            m[4] * m[2] * m[9] + m[8] * m[1] * m[6] - m[8] * m[2] * m[5]

        var det = m[0] * inv[0] + m[1] * inv[4] + m[2] * inv[8] + m[3] * inv[12]
        if (abs(det) < 1e-8f) return false
        det = 1f / det
        for (i in 0 until 16) invOut[i] = inv[i] * det
        return true
    }

    /**
     * Intersects normalized device coords (ndcX in [-1..1], ndcY in [-1..1] with +1 = top)
     * with the room floor plane y = 0 and returns clamped (xFraction, yFraction).
     */
    fun raycastFloorFraction(
        ndcX: Float,
        ndcY: Float,
        invVpMatrix: FloatArray
    ): Pair<Float, Float>? {
        val nearVec = FloatArray(4)
        val farVec = FloatArray(4)
        multiplyMV(nearVec, invVpMatrix, ndcX, ndcY, -1f, 1f)
        multiplyMV(farVec, invVpMatrix, ndcX, ndcY, 1f, 1f)
        if (abs(nearVec[3]) < 1e-6f || abs(farVec[3]) < 1e-6f) return null

        val nx = nearVec[0] / nearVec[3]
        val ny = nearVec[1] / nearVec[3]
        val nz = nearVec[2] / nearVec[3]
        val fx = farVec[0] / farVec[3]
        val fy = farVec[1] / farVec[3]
        val fz = farVec[2] / farVec[3]

        val dy = fy - ny
        if (abs(dy) < 1e-5f) return null
        val t = -ny / dy
        if (t < 0f || t > 1.5f) return null

        val hitX = nx + (fx - nx) * t
        val hitZ = nz + (fz - nz) * t
        return worldXZToFraction(hitX, hitZ)
    }

    fun pickPlacedItemAt(
        placedItems: List<PlacedRoomItem>,
        xFraction: Float,
        yFraction: Float,
        radius: Float = 0.14f
    ): PlacedRoomItem? {
        return placedItems
            .filter { item ->
                val dx = item.xFraction - xFraction
                val dy = item.yFraction - yFraction
                (dx * dx + dy * dy) <= radius * radius
            }
            .maxByOrNull { it.zOrder }
    }
}

object GlCozyModels {

    private fun wallpaperWallColor(wallpaperId: String): Long = when (wallpaperId) {
        "MINT_BREEZE" -> 0xFFD9F3E4
        "STARRY_LILAC" -> 0xFFE3DBFB
        "PEACH_SUNSET" -> 0xFFFFE2CF
        else -> 0xFFFFF5E2
    }

    private fun wallpaperTrimColor(wallpaperId: String): Long = when (wallpaperId) {
        "MINT_BREEZE" -> 0xFF9ACFB1
        "STARRY_LILAC" -> 0xFFB4A3E8
        "PEACH_SUNSET" -> 0xFFF2B591
        else -> 0xFFE8C89E
    }

    fun buildRoomShellParts(wallpaperId: String): List<GlPart> {
        val wallColor = wallpaperWallColor(wallpaperId)
        val trimColor = wallpaperTrimColor(wallpaperId)
        val parts = ArrayList<GlPart>(16)

        // Floor deck & wood base trim
        parts.add(GlPart(GlPrimitive.BOX, 0f, -0.10f, 0f, 4.9f, 0.20f, 4.9f, argb = 0xFFDAB68C))
        parts.add(GlPart(GlPrimitive.BOX, 0f, -0.004f, 0f, 4.7f, 0.015f, 4.7f, argb = 0xFFF3DEC0))
        // Subtle floor plank lines
        for (i in -3..3) {
            parts.add(GlPart(GlPrimitive.BOX, 0f, 0.005f, i * 0.62f, 4.6f, 0.004f, 0.02f, argb = 0xFFDFBE95))
        }

        // Back (-Z) and Left (-X) diorama walls
        parts.add(GlPart(GlPrimitive.BOX, 0f, 1.35f, -2.42f, 4.9f, 2.9f, 0.14f, argb = wallColor))
        parts.add(GlPart(GlPrimitive.BOX, -2.42f, 1.35f, 0f, 0.14f, 2.9f, 4.9f, argb = wallColor))
        // Baseboard molding
        parts.add(GlPart(GlPrimitive.BOX, 0f, 0.09f, -2.33f, 4.75f, 0.18f, 0.06f, argb = trimColor))
        parts.add(GlPart(GlPrimitive.BOX, -2.33f, 0.09f, 0f, 0.06f, 0.18f, 4.75f, argb = trimColor))
        // Top crown molding
        parts.add(GlPart(GlPrimitive.BOX, 0f, 2.78f, -2.35f, 4.9f, 0.10f, 0.18f, argb = trimColor))
        parts.add(GlPart(GlPrimitive.BOX, -2.35f, 2.78f, 0f, 0.18f, 0.10f, 4.9f, argb = trimColor))
        return parts
    }

    fun buildMascotParts(
        config: MascotConfig,
        mood: MascotMood,
        petBounce01: Float,
        timeSec: Float,
        includePedestalShadow: Boolean = true
    ): List<GlPart> {
        val parts = ArrayList<GlPart>(28)
        val primary = config.palette.bodyHex
        val secondary = config.palette.accentHex
        val accent = config.palette.cheekHex
        val idleBob = sin(timeSec * 2.6f) * 0.04f + petBounce01 * 0.34f
        val swayDeg = sin(timeSec * 1.8f) * 4f
        val scaleSquash = 1f + petBounce01 * 0.08f
        val yBase = 0.02f + idleBob

        if (includePedestalShadow) {
            val shadowScale = (1.15f - petBounce01 * 0.32f).coerceIn(0.65f, 1.25f)
            parts.add(
                GlPart(
                    primitive = GlPrimitive.DISC,
                    tx = 0f, ty = 0.014f, tz = 0f,
                    sx = shadowScale, sy = 1f, sz = shadowScale,
                    argb = 0xFF3E3A36, alpha = 0.24f
                )
            )
        }

        // Feet
        parts.add(GlPart(GlPrimitive.SPHERE, -0.22f, 0.09f + petBounce01 * 0.18f, 0.10f, 0.20f, 0.14f, 0.28f, argb = accent))
        parts.add(GlPart(GlPrimitive.SPHERE, 0.22f, 0.09f + petBounce01 * 0.18f, 0.10f, 0.20f, 0.14f, 0.28f, argb = accent))

        var headTopY = 1.05f
        var neckY = 0.62f
        var faceZ = 0.42f
        var eyeY = yBase + 0.68f

        when (config.species) {
            MascotSpecies.SPROUT_TREE -> {
                // Trunk + layered round foliage canopies
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, yBase + 0.28f, 0f, 0.30f, 0.46f, 0.30f, argb = 0xFF8C6239))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.68f, 0f, 0.88f * scaleSquash, 0.72f, 0.82f, ry = swayDeg, argb = primary))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.26f, yBase + 0.82f, 0.04f, 0.46f, 0.42f, 0.46f, argb = secondary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.26f, yBase + 0.82f, 0.04f, 0.46f, 0.42f, 0.46f, argb = secondary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.98f, -0.02f, 0.50f, 0.40f, 0.48f, argb = primary))
                headTopY = yBase + 1.18f
                neckY = yBase + 0.45f
                faceZ = 0.40f
                eyeY = yBase + 0.68f
            }

            MascotSpecies.SUNNY_BEAR -> {
                // Plump cozy bear cub with round ears & sunny belly patch
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.34f, -0.02f, 0.72f, 0.56f, 0.62f, argb = primary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.34f, 0.24f, 0.42f, 0.40f, 0.18f, argb = secondary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.78f, 0.04f, 0.76f * scaleSquash, 0.64f, 0.68f, ry = swayDeg, argb = primary))
                // Round bear ears
                parts.add(GlPart(GlPrimitive.SPHERE, -0.28f, yBase + 1.06f, 0.02f, 0.24f, 0.24f, 0.16f, argb = primary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.28f, yBase + 1.06f, 0.02f, 0.24f, 0.24f, 0.16f, argb = primary))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.28f, yBase + 1.06f, 0.07f, 0.13f, 0.13f, 0.08f, argb = secondary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.28f, yBase + 1.06f, 0.07f, 0.13f, 0.13f, 0.08f, argb = secondary))
                // Muzzle & cute button nose
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.71f, 0.35f, 0.28f, 0.20f, 0.20f, argb = secondary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.75f, 0.44f, 0.10f, 0.08f, 0.07f, argb = 0xFF332622))
                headTopY = yBase + 1.12f
                neckY = yBase + 0.52f
                faceZ = 0.38f
                eyeY = yBase + 0.84f
            }

            MascotSpecies.DEWDROP_FOX -> {
                // Cute sitting fox body + head + pointed ears + fluffy tail
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.34f, -0.04f, 0.64f, 0.54f, 0.60f, argb = primary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.34f, 0.22f, 0.36f, 0.38f, 0.20f, argb = 0xFFFFF3E4))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.78f, 0.04f, 0.74f * scaleSquash, 0.62f, 0.68f, ry = swayDeg, argb = primary))
                // Snout
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.70f, 0.36f, 0.28f, 0.20f, 0.24f, argb = 0xFFFFF3E4))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.74f, 0.47f, 0.09f, 0.07f, 0.07f, argb = 0xFF2B2220))
                // Pointed fox ears
                parts.add(GlPart(GlPrimitive.CONE, -0.25f, yBase + 1.12f, 0.02f, 0.24f, 0.34f, 0.22f, rz = 16f, argb = primary))
                parts.add(GlPart(GlPrimitive.CONE, 0.25f, yBase + 1.12f, 0.02f, 0.24f, 0.34f, 0.22f, rz = -16f, argb = primary))
                // Fluffy tail behind
                parts.add(GlPart(GlPrimitive.SPHERE, -0.34f, yBase + 0.28f, -0.34f, 0.30f, 0.28f, 0.54f, rx = 25f, ry = -35f + swayDeg, argb = primary))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.46f, yBase + 0.36f, -0.52f, 0.22f, 0.22f, 0.24f, argb = secondary))
                headTopY = yBase + 1.14f
                neckY = yBase + 0.52f
                faceZ = 0.38f
                eyeY = yBase + 0.84f
            }

            MascotSpecies.STARRY_BUNNY -> {
                // Soft rounded bunny with tall floppy ears & cotton tail
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.34f, -0.02f, 0.64f, 0.54f, 0.60f, argb = primary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.34f, 0.22f, 0.36f, 0.36f, 0.18f, argb = secondary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.76f, 0.04f, 0.70f * scaleSquash, 0.60f, 0.64f, ry = swayDeg, argb = primary))
                // Tall bunny ears
                parts.add(GlPart(GlPrimitive.SPHERE, -0.18f, yBase + 1.20f, 0.02f, 0.18f, 0.48f, 0.14f, rz = 12f + swayDeg * 0.4f, argb = primary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.18f, yBase + 1.20f, 0.02f, 0.18f, 0.48f, 0.14f, rz = -12f - swayDeg * 0.4f, argb = primary))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.18f, yBase + 1.18f, 0.06f, 0.10f, 0.34f, 0.08f, rz = 12f + swayDeg * 0.4f, argb = accent))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.18f, yBase + 1.18f, 0.06f, 0.10f, 0.34f, 0.08f, rz = -12f - swayDeg * 0.4f, argb = accent))
                // Cotton puff tail & star badge
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.24f, -0.34f, 0.24f, 0.24f, 0.24f, argb = 0xFFFFF8F2))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.72f, 0.36f, 0.10f, 0.08f, 0.08f, argb = accent))
                headTopY = yBase + 1.06f
                neckY = yBase + 0.50f
                faceZ = 0.36f
                eyeY = yBase + 0.81f
            }

            MascotSpecies.LEAFY_DINO -> {
                // Friendly chubby baby dino with rounded snout, tail & back crests
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.38f, -0.02f, 0.72f * scaleSquash, 0.62f, 0.72f, argb = primary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.36f, 0.26f, 0.42f, 0.42f, 0.20f, argb = secondary))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.78f, 0.08f, 0.66f, 0.56f, 0.66f, ry = swayDeg, argb = primary))
                // Dino snout
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.72f, 0.38f, 0.36f, 0.26f, 0.30f, argb = primary))
                // Leafy back crests
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 1.08f, -0.08f, 0.16f, 0.24f, 0.18f, rx = -18f, argb = secondary))
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 0.82f, -0.34f, 0.16f, 0.24f, 0.18f, rx = -48f, argb = secondary))
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 0.54f, -0.44f, 0.16f, 0.24f, 0.18f, rx = -72f, argb = secondary))
                // Tail behind
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 0.26f, -0.48f, 0.34f, 0.52f, 0.34f, rx = -84f, ry = swayDeg, argb = primary))
                headTopY = yBase + 1.06f
                neckY = yBase + 0.54f
                faceZ = 0.42f
                eyeY = yBase + 0.84f
            }
        }

        // 3D Outfit props
        when (config.outfit) {
            MascotOutfit.NONE -> Unit
            MascotOutfit.COZY_HOODIE -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, neckY - 0.14f, 0f, 0.74f, 0.32f, 0.68f, argb = 0xFF9AC8FF))
                parts.add(GlPart(GlPrimitive.TORUS, 0f, neckY + 0.02f, -0.04f, 0.62f, 0.24f, 0.62f, rx = 18f, argb = 0xFF79AEF2))
            }
            MascotOutfit.STARRY_PAJAMAS -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, neckY - 0.14f, 0f, 0.72f, 0.32f, 0.66f, argb = 0xFF3E4C8A))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, neckY - 0.10f, 0.33f, 0.14f, 0.14f, 0.06f, argb = 0xFFFFE066, emissive = 0.45f))
            }
            MascotOutfit.HERO_CAPE -> {
                parts.add(GlPart(GlPrimitive.BOX, 0f, neckY - 0.16f, -0.38f, 0.68f, 0.54f, 0.08f, rx = 16f, argb = 0xFFE65353))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, neckY, 0.32f, 0.14f, 0.14f, 0.08f, argb = 0xFFFFD54F, emissive = 0.35f))
            }
            MascotOutfit.EXPLORER_VEST -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, neckY - 0.14f, 0f, 0.73f, 0.30f, 0.67f, argb = 0xFF8D9F5B))
                parts.add(GlPart(GlPrimitive.BOX, -0.18f, neckY - 0.16f, 0.33f, 0.15f, 0.13f, 0.05f, argb = 0xFFD9C38C))
                parts.add(GlPart(GlPrimitive.BOX, 0.18f, neckY - 0.16f, 0.33f, 0.15f, 0.13f, 0.05f, argb = 0xFFD9C38C))
            }
        }

        // Face features (Eyes, blush, cheerful smile)
        val eyeColor = if (mood == MascotMood.THRIVING) 0xFF1F2724 else 0xFF282828
        parts.add(GlPart(GlPrimitive.SPHERE, -0.15f, eyeY, faceZ, 0.11f, 0.13f, 0.07f, argb = eyeColor))
        parts.add(GlPart(GlPrimitive.SPHERE, 0.15f, eyeY, faceZ, 0.11f, 0.13f, 0.07f, argb = eyeColor))
        // Eye highlights
        parts.add(GlPart(GlPrimitive.SPHERE, -0.13f, eyeY + 0.03f, faceZ + 0.03f, 0.04f, 0.04f, 0.04f, argb = 0xFFFFFFFF, emissive = 0.5f))
        parts.add(GlPart(GlPrimitive.SPHERE, 0.17f, eyeY + 0.03f, faceZ + 0.03f, 0.04f, 0.04f, 0.04f, argb = 0xFFFFFFFF, emissive = 0.5f))
        // Rosy cheeks
        parts.add(GlPart(GlPrimitive.SPHERE, -0.25f, eyeY - 0.08f, faceZ - 0.02f, 0.12f, 0.07f, 0.05f, argb = accent))
        parts.add(GlPart(GlPrimitive.SPHERE, 0.25f, eyeY - 0.08f, faceZ - 0.02f, 0.12f, 0.07f, 0.05f, argb = accent))

        // 3D Accessories
        when (config.accessory) {
            MascotAccessory.NONE -> Unit
            MascotAccessory.LEAF_CROWN -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, headTopY + 0.06f, 0f, 0.06f, 0.22f, 0.06f, argb = 0xFF538E49))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.12f, headTopY + 0.16f, 0f, 0.24f, 0.10f, 0.14f, rz = 22f, argb = 0xFF74C967))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.12f, headTopY + 0.16f, 0f, 0.24f, 0.10f, 0.14f, rz = -22f, argb = 0xFF8BE07D))
            }
            MascotAccessory.BASEBALL_CAP -> {
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, headTopY - 0.02f, -0.02f, 0.62f, 0.34f, 0.60f, argb = 0xFF4285F4))
                parts.add(GlPart(GlPrimitive.BOX, 0f, headTopY - 0.04f, 0.30f, 0.46f, 0.05f, 0.28f, rx = 10f, argb = 0xFF1D62D1))
            }
            MascotAccessory.COOL_SHADES -> {
                parts.add(GlPart(GlPrimitive.BOX, -0.16f, eyeY, faceZ + 0.05f, 0.22f, 0.13f, 0.05f, argb = 0xFF1B1F26))
                parts.add(GlPart(GlPrimitive.BOX, 0.16f, eyeY, faceZ + 0.05f, 0.22f, 0.13f, 0.05f, argb = 0xFF1B1F26))
                parts.add(GlPart(GlPrimitive.BOX, 0f, eyeY + 0.02f, faceZ + 0.05f, 0.16f, 0.04f, 0.04f, argb = 0xFF2D333B))
            }
            MascotAccessory.COZY_SCARF -> {
                parts.add(GlPart(GlPrimitive.TORUS, 0f, neckY - 0.05f, 0f, 0.72f, 0.26f, 0.72f, argb = 0xFFF26D7D))
                parts.add(GlPart(GlPrimitive.BOX, 0.20f, neckY - 0.22f, 0.32f, 0.14f, 0.28f, 0.07f, rz = -12f, argb = 0xFFD95363))
            }
            MascotAccessory.WIZARD_HAT -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, headTopY - 0.02f, 0f, 0.82f, 0.05f, 0.82f, argb = 0xFF5A42B5))
                parts.add(GlPart(GlPrimitive.CONE, 0f, headTopY + 0.28f, 0f, 0.48f, 0.62f, 0.48f, rz = -6f, argb = 0xFF6B52D1))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, headTopY + 0.15f, 0.22f, 0.10f, 0.10f, 0.06f, argb = 0xFFFFE066, emissive = 0.55f))
            }
        }

        // Pet Pal Companion hopping beside the mascot
        if (config.petPal != MascotPetPal.NONE) {
            val palBob = abs(sin(timeSec * 3.4f)) * 0.09f + petBounce01 * 0.22f
            val px = 0.72f
            val pz = 0.20f
            val py = 0.14f + palBob
            when (config.petPal) {
                MascotPetPal.BABY_DUCKLING -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py, pz, 0.26f, 0.24f, 0.28f, argb = 0xFFFFE066))
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py + 0.18f, pz + 0.04f, 0.20f, 0.19f, 0.20f, argb = 0xFFFFEA8A))
                    parts.add(GlPart(GlPrimitive.CONE, px, py + 0.17f, pz + 0.15f, 0.08f, 0.10f, 0.08f, rx = 90f, argb = 0xFFFF9838))
                }
                MascotPetPal.GLOW_FIREFLY -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py + 0.34f, pz, 0.20f, 0.20f, 0.20f, argb = 0xFFFFF176, emissive = 0.85f))
                    parts.add(GlPart(GlPrimitive.SPHERE, px - 0.10f, py + 0.44f, pz, 0.14f, 0.06f, 0.10f, rz = 25f, argb = 0xFFE3F7FF, alpha = 0.75f))
                    parts.add(GlPart(GlPrimitive.SPHERE, px + 0.10f, py + 0.44f, pz, 0.14f, 0.06f, 0.10f, rz = -25f, argb = 0xFFE3F7FF, alpha = 0.75f))
                }
                MascotPetPal.BOUNCY_FROG -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py, pz, 0.30f, 0.22f, 0.28f, argb = 0xFF6DD17A))
                    parts.add(GlPart(GlPrimitive.SPHERE, px - 0.08f, py + 0.14f, pz + 0.06f, 0.09f, 0.09f, 0.09f, argb = 0xFFBCEFB4))
                    parts.add(GlPart(GlPrimitive.SPHERE, px + 0.08f, py + 0.14f, pz + 0.06f, 0.09f, 0.09f, 0.09f, argb = 0xFFBCEFB4))
                }
                MascotPetPal.SLEEPY_KITTEN -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py, pz, 0.28f, 0.22f, 0.30f, argb = 0xFFFFC9A6))
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py + 0.16f, pz + 0.06f, 0.22f, 0.20f, 0.22f, argb = 0xFFFFD8BD))
                    parts.add(GlPart(GlPrimitive.CONE, px - 0.08f, py + 0.29f, pz + 0.06f, 0.07f, 0.10f, 0.07f, argb = 0xFFFFB48A))
                    parts.add(GlPart(GlPrimitive.CONE, px + 0.08f, py + 0.29f, pz + 0.06f, 0.07f, 0.10f, 0.07f, argb = 0xFFFFB48A))
                }
                MascotPetPal.NONE -> Unit
            }
        }

        // Pet heart sparkles rising cleanly when petted
        if (petBounce01 > 0.05f) {
            val rise = (1f - petBounce01) * 0.75f
            parts.add(GlPart(GlPrimitive.SPHERE, -0.35f, headTopY + 0.25f + rise, 0.12f, 0.13f, 0.13f, 0.13f, argb = 0xFFFF6E91, emissive = 0.5f))
            parts.add(GlPart(GlPrimitive.SPHERE, 0.36f, headTopY + 0.40f + rise * 1.15f, 0.10f, 0.11f, 0.11f, 0.11f, argb = 0xFFFFE066, emissive = 0.6f))
        }

        return parts
    }

    fun resolveGlPrimitive(raw: String): GlPrimitive {
        return when (raw.trim().uppercase()) {
            "CAPSULE" -> GlPrimitive.CAPSULE
            "BOX", "CUBE" -> GlPrimitive.BOX
            "CYLINDER" -> GlPrimitive.CYLINDER
            "CONE" -> GlPrimitive.CONE
            "TORUS", "RING" -> GlPrimitive.TORUS
            "DISC" -> GlPrimitive.DISC
            else -> GlPrimitive.SPHERE
        }
    }

    fun buildMascotHdPedestalParts(
        finish: Mascot3dMaterialFinish,
        hasTexture: Boolean,
        habitat: MascotHabitat,
        timeSec: Float
    ): List<GlPart> {
        val trimColor = when (habitat) {
            MascotHabitat.COZY_TREEHOUSE -> 0xFFE5B48C
            MascotHabitat.BLOSSOM_GARDEN -> 0xFFF3B7C9
            MascotHabitat.STARRY_CAMP -> 0xFF8C7EE0
            MascotHabitat.CORAL_COVE -> 0xFF7AD4E6
            MascotHabitat.SUNNY_MEADOW -> 0xFF9ED48A
        }
        val shimmer = 0.24f + 0.10f * sin(timeSec * 2.2f)
        return listOf(
            GlPart(
                primitive = GlPrimitive.CYLINDER,
                tx = 0f, ty = -0.10f, tz = 0f,
                sx = 2.15f, sy = 0.09f, sz = 2.15f,
                argb = 0xFFD9C3A8,
                roughness = 0.50f,
                metallic = 0.08f,
                patternMode = 2
            ),
            GlPart(
                primitive = GlPrimitive.CYLINDER,
                tx = 0f, ty = -0.03f, tz = 0f,
                sx = 1.92f, sy = 0.06f, sz = 1.92f,
                argb = if (hasTexture) 0xFFFFFFFF else 0xFFFFF4E3,
                roughness = finish.roughness * 0.85f,
                metallic = finish.metallic * 0.5f,
                useTexture = hasTexture,
                patternMode = finish.patternMode
            ),
            GlPart(
                primitive = GlPrimitive.DISC,
                tx = 0f, ty = 0.002f, tz = 0f,
                sx = 1.88f, sy = 1f, sz = 1.88f,
                argb = if (hasTexture) 0xFFFFFFFF else 0xFFFFF8EE,
                roughness = finish.roughness * 0.75f,
                metallic = finish.metallic * 0.35f,
                useTexture = hasTexture,
                patternMode = finish.patternMode
            ),
            GlPart(
                primitive = GlPrimitive.TORUS,
                tx = 0f, ty = -0.002f, tz = 0f,
                sx = 2.58f, sy = 0.14f, sz = 2.58f,
                argb = trimColor,
                emissive = shimmer,
                roughness = 0.22f,
                metallic = 0.42f
            )
        )
    }

    fun buildMascotHdParts(
        config: MascotConfig,
        mood: MascotMood,
        petBounce01: Float,
        timeSec: Float,
        finish: Mascot3dMaterialFinish = Mascot3dMaterialFinish.PLUSH_FUR,
        aiProp: AiGenerated3dProp? = null
    ): List<GlPart> {
        val parts = ArrayList<GlPart>(64)
        val primary = config.palette.bodyHex
        val secondary = config.palette.accentHex
        val accent = config.palette.cheekHex
        val r = finish.roughness
        val m = finish.metallic
        val pat = finish.patternMode

        val idleBob = sin(timeSec * 2.5f) * 0.038f + petBounce01 * 0.32f
        val swayDeg = sin(timeSec * 1.7f) * 4.5f
        val armWaveDeg = sin(timeSec * 2.8f) * 10f + petBounce01 * 28f
        val earBounceDeg = sin(timeSec * 3.1f) * 5.5f + petBounce01 * 14f
        val scaleSquashX = 1f + petBounce01 * 0.10f
        val scaleSquashY = 1f - petBounce01 * 0.06f
        val yBase = 0.02f + idleBob

        val blinkCycle = timeSec % 3.6f
        val blinkAmount = when {
            petBounce01 > 0.22f -> 0.58f
            blinkCycle in 3.24f..3.38f -> ((blinkCycle - 3.24f) / 0.14f).coerceIn(0f, 1f)
            blinkCycle in 3.38f..3.52f -> (1f - (blinkCycle - 3.38f) / 0.14f).coerceIn(0f, 1f)
            else -> 0f
        }

        // Ground shadow
        val shadowScale = (1.22f - petBounce01 * 0.34f).coerceIn(0.65f, 1.30f)
        parts.add(
            GlPart(
                primitive = GlPrimitive.DISC,
                tx = 0f, ty = 0.013f, tz = 0f,
                sx = shadowScale, sy = 1f, sz = shadowScale,
                argb = 0xFF3E3A36, alpha = 0.26f, roughness = 0.9f
            )
        )

        // Articulated capsule legs + feet + paw pads
        val footLift = petBounce01 * 0.16f
        parts.add(GlPart(GlPrimitive.CAPSULE, -0.21f, 0.14f + footLift, 0.06f, 0.24f, 0.22f, 0.24f, rx = 12f, argb = primary, roughness = r, metallic = m, patternMode = pat))
        parts.add(GlPart(GlPrimitive.CAPSULE, 0.21f, 0.14f + footLift, 0.06f, 0.24f, 0.22f, 0.24f, rx = 12f, argb = primary, roughness = r, metallic = m, patternMode = pat))
        parts.add(GlPart(GlPrimitive.SPHERE, -0.22f, 0.08f + footLift, 0.13f, 0.22f, 0.13f, 0.27f, argb = accent, roughness = r, metallic = m, patternMode = pat))
        parts.add(GlPart(GlPrimitive.SPHERE, 0.22f, 0.08f + footLift, 0.13f, 0.22f, 0.13f, 0.27f, argb = accent, roughness = r, metallic = m, patternMode = pat))

        var headTopY = 1.08f
        var neckY = 0.62f
        var faceZ = 0.42f
        var eyeY = yBase + 0.72f

        when (config.species) {
            MascotSpecies.SPROUT_TREE -> {
                // Sculpted trunk with root flare, articulated leafy branch arms & rich layered canopy
                parts.add(GlPart(GlPrimitive.CAPSULE, 0f, yBase + 0.27f, 0f, 0.34f, 0.50f, 0.34f, argb = 0xFF8C6239, roughness = 0.62f, patternMode = 2))
                parts.add(GlPart(GlPrimitive.TORUS, 0f, yBase + 0.11f, 0f, 0.44f, 0.16f, 0.44f, argb = 0xFF7B5430, roughness = 0.68f, patternMode = 2))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.34f, yBase + 0.42f, 0.04f, 0.16f, 0.32f, 0.16f, rz = 44f + armWaveDeg, argb = 0xFF8C6239, roughness = 0.60f, patternMode = 2))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.34f, yBase + 0.42f, 0.04f, 0.16f, 0.32f, 0.16f, rz = -44f - armWaveDeg, argb = 0xFF8C6239, roughness = 0.60f, patternMode = 2))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.45f, yBase + 0.53f, 0.06f, 0.24f, 0.16f, 0.22f, rz = 22f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.45f, yBase + 0.53f, 0.06f, 0.24f, 0.16f, 0.22f, rz = -22f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                // Multi-cluster lush canopy
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.70f, 0f, 0.90f * scaleSquashX, 0.72f * scaleSquashY, 0.84f, ry = swayDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.30f, yBase + 0.84f, 0.06f, 0.48f, 0.42f, 0.46f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.30f, yBase + 0.84f, 0.06f, 0.48f, 0.42f, 0.46f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 1.00f, -0.02f, 0.52f, 0.42f, 0.48f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.14f, yBase + 0.92f, 0.24f, 0.32f, 0.26f, 0.30f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.14f, yBase + 0.92f, 0.24f, 0.32f, 0.26f, 0.30f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                headTopY = yBase + 1.20f
                neckY = yBase + 0.46f
                faceZ = 0.42f
                eyeY = yBase + 0.70f
            }

            MascotSpecies.SUNNY_BEAR -> {
                // Sculpted torso, tummy tuft, articulated capsule arms, fluffy cheeks & bouncing ears
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.35f, -0.02f, 0.74f * scaleSquashX, 0.58f * scaleSquashY, 0.64f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.34f, 0.25f, 0.44f, 0.42f, 0.19f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.38f, yBase + 0.42f, 0.05f, 0.22f, 0.34f, 0.22f, rz = 32f + armWaveDeg, rx = -14f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.38f, yBase + 0.42f, 0.05f, 0.22f, 0.34f, 0.22f, rz = -32f - armWaveDeg, rx = -14f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.78f, 0.04f, 0.78f * scaleSquashX, 0.65f * scaleSquashY, 0.70f, ry = swayDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.29f, yBase + 1.08f, 0.02f, 0.25f, 0.25f, 0.16f, rz = earBounceDeg * 0.4f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.29f, yBase + 1.08f, 0.02f, 0.25f, 0.25f, 0.16f, rz = -earBounceDeg * 0.4f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.29f, yBase + 1.08f, 0.08f, 0.14f, 0.14f, 0.08f, argb = secondary, roughness = r, metallic = m))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.29f, yBase + 1.08f, 0.08f, 0.14f, 0.14f, 0.08f, argb = secondary, roughness = r, metallic = m))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.71f, 0.36f, 0.30f, 0.21f, 0.22f, argb = secondary, roughness = 0.45f))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.75f, 0.46f, 0.10f, 0.08f, 0.08f, argb = 0xFF332622, roughness = 0.15f))
                headTopY = yBase + 1.13f
                neckY = yBase + 0.53f
                faceZ = 0.39f
                eyeY = yBase + 0.85f
            }

            MascotSpecies.DEWDROP_FOX -> {
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.35f, -0.04f, 0.66f * scaleSquashX, 0.56f * scaleSquashY, 0.62f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.35f, 0.23f, 0.38f, 0.40f, 0.20f, argb = 0xFFFFF3E4, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.35f, yBase + 0.42f, 0.05f, 0.20f, 0.32f, 0.20f, rz = 30f + armWaveDeg, rx = -12f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.35f, yBase + 0.42f, 0.05f, 0.20f, 0.32f, 0.20f, rz = -30f - armWaveDeg, rx = -12f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.78f, 0.04f, 0.76f * scaleSquashX, 0.63f * scaleSquashY, 0.70f, ry = swayDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.70f, 0.37f, 0.30f, 0.21f, 0.25f, argb = 0xFFFFF3E4, roughness = 0.45f))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.74f, 0.48f, 0.09f, 0.07f, 0.07f, argb = 0xFF2B2220, roughness = 0.14f))
                // Sculpted ears + inner tufts
                parts.add(GlPart(GlPrimitive.CONE, -0.26f, yBase + 1.13f, 0.02f, 0.26f, 0.36f, 0.22f, rz = 16f + earBounceDeg * 0.6f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CONE, 0.26f, yBase + 1.13f, 0.02f, 0.26f, 0.36f, 0.22f, rz = -16f - earBounceDeg * 0.6f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CONE, -0.25f, yBase + 1.10f, 0.06f, 0.14f, 0.22f, 0.12f, rz = 16f + earBounceDeg * 0.6f, argb = secondary, roughness = r))
                parts.add(GlPart(GlPrimitive.CONE, 0.25f, yBase + 1.10f, 0.06f, 0.14f, 0.22f, 0.12f, rz = -16f - earBounceDeg * 0.6f, argb = secondary, roughness = r))
                // Multi-segment fluffy tail
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.34f, yBase + 0.28f, -0.34f, 0.34f, 0.54f, 0.34f, rx = 32f, ry = -38f + swayDeg * 1.4f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.47f, yBase + 0.38f, -0.53f, 0.24f, 0.24f, 0.25f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                headTopY = yBase + 1.15f
                neckY = yBase + 0.52f
                faceZ = 0.39f
                eyeY = yBase + 0.85f
            }

            MascotSpecies.STARRY_BUNNY -> {
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.35f, -0.02f, 0.66f * scaleSquashX, 0.56f * scaleSquashY, 0.62f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.35f, 0.23f, 0.38f, 0.38f, 0.19f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.35f, yBase + 0.42f, 0.05f, 0.20f, 0.32f, 0.20f, rz = 32f + armWaveDeg, rx = -10f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.35f, yBase + 0.42f, 0.05f, 0.20f, 0.32f, 0.20f, rz = -32f - armWaveDeg, rx = -10f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.77f, 0.04f, 0.72f * scaleSquashX, 0.61f * scaleSquashY, 0.66f, ry = swayDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                // Articulated capsule ears with gentle bounce
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.19f, yBase + 1.22f, 0.02f, 0.24f, 0.54f, 0.18f, rz = 12f + earBounceDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.19f, yBase + 1.22f, 0.02f, 0.24f, 0.54f, 0.18f, rz = -12f - earBounceDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.19f, yBase + 1.20f, 0.07f, 0.14f, 0.38f, 0.10f, rz = 12f + earBounceDeg, argb = accent, roughness = r))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.19f, yBase + 1.20f, 0.07f, 0.14f, 0.38f, 0.10f, rz = -12f - earBounceDeg, argb = accent, roughness = r))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.25f, -0.35f, 0.25f, 0.25f, 0.25f, argb = 0xFFFFF8F2, roughness = 0.85f, patternMode = 1))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.73f, 0.38f, 0.10f, 0.08f, 0.08f, argb = accent, roughness = 0.2f))
                headTopY = yBase + 1.07f
                neckY = yBase + 0.51f
                faceZ = 0.37f
                eyeY = yBase + 0.82f
            }

            MascotSpecies.LEAFY_DINO -> {
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.38f, -0.02f, 0.74f * scaleSquashX, 0.63f * scaleSquashY, 0.74f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.36f, 0.27f, 0.44f, 0.44f, 0.21f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.38f, yBase + 0.44f, 0.06f, 0.21f, 0.30f, 0.21f, rz = 34f + armWaveDeg, rx = -16f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.38f, yBase + 0.44f, 0.06f, 0.21f, 0.30f, 0.21f, rz = -34f - armWaveDeg, rx = -16f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.78f, 0.08f, 0.68f * scaleSquashX, 0.58f * scaleSquashY, 0.68f, ry = swayDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.72f, 0.39f, 0.38f, 0.27f, 0.31f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                // Layered leafy back crests
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 1.09f, -0.08f, 0.17f, 0.26f, 0.19f, rx = -18f + earBounceDeg * 0.4f, argb = secondary, roughness = r))
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 0.83f, -0.35f, 0.17f, 0.26f, 0.19f, rx = -48f, argb = secondary, roughness = r))
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 0.55f, -0.45f, 0.17f, 0.26f, 0.19f, rx = -72f, argb = secondary, roughness = r))
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 0.27f, -0.50f, 0.36f, 0.56f, 0.36f, rx = -84f, ry = swayDeg * 1.4f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                headTopY = yBase + 1.08f
                neckY = yBase + 0.55f
                faceZ = 0.43f
                eyeY = yBase + 0.85f
            }
        }

        // 3D Outfits
        when (config.outfit) {
            MascotOutfit.NONE -> Unit
            MascotOutfit.COZY_HOODIE -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, neckY - 0.14f, 0f, 0.76f, 0.34f, 0.70f, argb = 0xFF9AC8FF, roughness = 0.82f, patternMode = 1))
                parts.add(GlPart(GlPrimitive.TORUS, 0f, neckY + 0.02f, -0.04f, 0.65f, 0.26f, 0.65f, rx = 18f, argb = 0xFF79AEF2, roughness = 0.82f, patternMode = 1))
            }
            MascotOutfit.STARRY_PAJAMAS -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, neckY - 0.14f, 0f, 0.74f, 0.34f, 0.68f, argb = 0xFF3E4C8A, roughness = 0.76f, patternMode = 3))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, neckY - 0.10f, 0.34f, 0.14f, 0.14f, 0.06f, argb = 0xFFFFE066, emissive = 0.55f, roughness = 0.2f))
            }
            MascotOutfit.HERO_CAPE -> {
                parts.add(GlPart(GlPrimitive.BOX, 0f, neckY - 0.16f, -0.39f, 0.70f, 0.56f, 0.08f, rx = 16f, argb = 0xFFE65353, roughness = 0.65f))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, neckY, 0.34f, 0.14f, 0.14f, 0.08f, argb = 0xFFFFD54F, emissive = 0.35f, roughness = 0.2f, metallic = 0.6f))
            }
            MascotOutfit.EXPLORER_VEST -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, neckY - 0.14f, 0f, 0.75f, 0.32f, 0.69f, argb = 0xFF8D9F5B, roughness = 0.74f, patternMode = 1))
                parts.add(GlPart(GlPrimitive.BOX, -0.18f, neckY - 0.16f, 0.35f, 0.15f, 0.13f, 0.05f, argb = 0xFFD9C38C, roughness = 0.72f))
                parts.add(GlPart(GlPrimitive.BOX, 0.18f, neckY - 0.16f, 0.35f, 0.15f, 0.13f, 0.05f, argb = 0xFFD9C38C, roughness = 0.72f))
            }
        }

        // Expressive blinking eyes, brows, catchlights & rosy cheeks
        val eyeColor = if (mood == MascotMood.THRIVING) 0xFF1F2724 else 0xFF282828
        val eyeHeight = (0.14f * (1f - 0.82f * blinkAmount)).coerceAtLeast(0.025f)
        parts.add(GlPart(GlPrimitive.SPHERE, -0.15f, eyeY, faceZ, 0.115f, eyeHeight, 0.075f, argb = eyeColor, roughness = 0.10f, metallic = 0.12f))
        parts.add(GlPart(GlPrimitive.SPHERE, 0.15f, eyeY, faceZ, 0.115f, eyeHeight, 0.075f, argb = eyeColor, roughness = 0.10f, metallic = 0.12f))
        if (blinkAmount > 0.08f) {
            parts.add(GlPart(GlPrimitive.SPHERE, -0.15f, eyeY + 0.045f * (1f - blinkAmount * 0.5f), faceZ + 0.01f, 0.13f, 0.075f * blinkAmount + 0.02f, 0.085f, argb = primary, roughness = r))
            parts.add(GlPart(GlPrimitive.SPHERE, 0.15f, eyeY + 0.045f * (1f - blinkAmount * 0.5f), faceZ + 0.01f, 0.13f, 0.075f * blinkAmount + 0.02f, 0.085f, argb = primary, roughness = r))
        } else {
            parts.add(GlPart(GlPrimitive.SPHERE, -0.13f, eyeY + 0.032f, faceZ + 0.034f, 0.042f, 0.042f, 0.042f, argb = 0xFFFFFFFF, emissive = 0.55f, roughness = 0.1f))
            parts.add(GlPart(GlPrimitive.SPHERE, 0.17f, eyeY + 0.032f, faceZ + 0.034f, 0.042f, 0.042f, 0.042f, argb = 0xFFFFFFFF, emissive = 0.55f, roughness = 0.1f))
        }
        // Sculpted cute brows
        val browLift = petBounce01 * 0.03f
        parts.add(GlPart(GlPrimitive.CAPSULE, -0.15f, eyeY + 0.10f + browLift, faceZ - 0.01f, 0.045f, 0.12f, 0.045f, rz = 78f, argb = 0xFF3E312D, roughness = 0.6f))
        parts.add(GlPart(GlPrimitive.CAPSULE, 0.15f, eyeY + 0.10f + browLift, faceZ - 0.01f, 0.045f, 0.12f, 0.045f, rz = -78f, argb = 0xFF3E312D, roughness = 0.6f))
        // Rosy cheeks
        parts.add(GlPart(GlPrimitive.SPHERE, -0.25f, eyeY - 0.08f, faceZ - 0.01f, 0.125f, 0.075f, 0.055f, argb = accent, roughness = 0.65f))
        parts.add(GlPart(GlPrimitive.SPHERE, 0.25f, eyeY - 0.08f, faceZ - 0.01f, 0.125f, 0.075f, 0.055f, argb = accent, roughness = 0.65f))

        // 3D Accessories
        when (config.accessory) {
            MascotAccessory.NONE -> Unit
            MascotAccessory.LEAF_CROWN -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, headTopY + 0.06f, 0f, 0.065f, 0.22f, 0.065f, argb = 0xFF538E49, roughness = 0.5f))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.12f, headTopY + 0.16f, 0f, 0.25f, 0.10f, 0.14f, rz = 22f + earBounceDeg * 0.5f, argb = 0xFF74C967, roughness = 0.42f))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.12f, headTopY + 0.16f, 0f, 0.25f, 0.10f, 0.14f, rz = -22f - earBounceDeg * 0.5f, argb = 0xFF8BE07D, roughness = 0.42f))
            }
            MascotAccessory.BASEBALL_CAP -> {
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, headTopY - 0.02f, -0.02f, 0.64f, 0.35f, 0.62f, argb = 0xFF4285F4, roughness = 0.62f))
                parts.add(GlPart(GlPrimitive.BOX, 0f, headTopY - 0.04f, 0.30f, 0.48f, 0.05f, 0.29f, rx = 10f, argb = 0xFF1D62D1, roughness = 0.55f))
            }
            MascotAccessory.COOL_SHADES -> {
                parts.add(GlPart(GlPrimitive.BOX, -0.16f, eyeY, faceZ + 0.055f, 0.22f, 0.13f, 0.05f, argb = 0xFF1B1F26, roughness = 0.12f, metallic = 0.5f))
                parts.add(GlPart(GlPrimitive.BOX, 0.16f, eyeY, faceZ + 0.055f, 0.22f, 0.13f, 0.05f, argb = 0xFF1B1F26, roughness = 0.12f, metallic = 0.5f))
                parts.add(GlPart(GlPrimitive.BOX, 0f, eyeY + 0.02f, faceZ + 0.055f, 0.16f, 0.04f, 0.04f, argb = 0xFF2D333B, roughness = 0.18f, metallic = 0.45f))
            }
            MascotAccessory.COZY_SCARF -> {
                parts.add(GlPart(GlPrimitive.TORUS, 0f, neckY - 0.05f, 0f, 0.74f, 0.28f, 0.74f, argb = 0xFFF26D7D, roughness = 0.85f, patternMode = 1))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.21f, neckY - 0.22f, 0.33f, 0.16f, 0.32f, 0.10f, rz = -12f, argb = 0xFFD95363, roughness = 0.85f, patternMode = 1))
            }
            MascotAccessory.WIZARD_HAT -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, headTopY - 0.02f, 0f, 0.84f, 0.05f, 0.84f, argb = 0xFF5A42B5, roughness = 0.45f, patternMode = 3))
                parts.add(GlPart(GlPrimitive.CONE, 0f, headTopY + 0.29f, 0f, 0.50f, 0.64f, 0.50f, rz = -6f, argb = 0xFF6B52D1, roughness = 0.45f, patternMode = 3))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, headTopY + 0.15f, 0.23f, 0.10f, 0.10f, 0.06f, argb = 0xFFFFE066, emissive = 0.60f, roughness = 0.15f, metallic = 0.6f))
            }
        }

        // Pet Pal Companion hopping beside the mascot (+right)
        if (config.petPal != MascotPetPal.NONE) {
            val palBob = abs(sin(timeSec * 3.4f)) * 0.09f + petBounce01 * 0.22f
            val px = 0.72f
            val pz = 0.20f
            val py = 0.14f + palBob
            when (config.petPal) {
                MascotPetPal.BABY_DUCKLING -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py, pz, 0.26f, 0.24f, 0.28f, argb = 0xFFFFE066, roughness = r))
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py + 0.18f, pz + 0.04f, 0.20f, 0.19f, 0.20f, argb = 0xFFFFEA8A, roughness = r))
                    parts.add(GlPart(GlPrimitive.CONE, px, py + 0.17f, pz + 0.15f, 0.08f, 0.10f, 0.08f, rx = 90f, argb = 0xFFFF9838, roughness = 0.3f))
                }
                MascotPetPal.GLOW_FIREFLY -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py + 0.34f, pz, 0.20f, 0.20f, 0.20f, argb = 0xFFFFF176, emissive = 0.85f, roughness = 0.2f))
                    parts.add(GlPart(GlPrimitive.SPHERE, px - 0.10f, py + 0.44f, pz, 0.14f, 0.06f, 0.10f, rz = 25f, argb = 0xFFE3F7FF, alpha = 0.75f, roughness = 0.15f))
                    parts.add(GlPart(GlPrimitive.SPHERE, px + 0.10f, py + 0.44f, pz, 0.14f, 0.06f, 0.10f, rz = -25f, argb = 0xFFE3F7FF, alpha = 0.75f, roughness = 0.15f))
                }
                MascotPetPal.BOUNCY_FROG -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py, pz, 0.30f, 0.22f, 0.28f, argb = 0xFF6DD17A, roughness = 0.25f))
                    parts.add(GlPart(GlPrimitive.SPHERE, px - 0.08f, py + 0.14f, pz + 0.06f, 0.09f, 0.09f, 0.09f, argb = 0xFFBCEFB4, roughness = 0.2f))
                    parts.add(GlPart(GlPrimitive.SPHERE, px + 0.08f, py + 0.14f, pz + 0.06f, 0.09f, 0.09f, 0.09f, argb = 0xFFBCEFB4, roughness = 0.2f))
                }
                MascotPetPal.SLEEPY_KITTEN -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py, pz, 0.28f, 0.22f, 0.30f, argb = 0xFFFFC9A6, roughness = r))
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py + 0.16f, pz + 0.06f, 0.22f, 0.20f, 0.22f, argb = 0xFFFFD8BD, roughness = r))
                    parts.add(GlPart(GlPrimitive.CONE, px - 0.08f, py + 0.29f, pz + 0.06f, 0.07f, 0.10f, 0.07f, argb = 0xFFFFB48A, roughness = r))
                    parts.add(GlPart(GlPrimitive.CONE, px + 0.08f, py + 0.29f, pz + 0.06f, 0.07f, 0.10f, 0.07f, argb = 0xFFFFB48A, roughness = r))
                }
                MascotPetPal.NONE -> Unit
            }
        }

        // Floating 3D habitat & room effect particles orbiting the mascot
        val particleColor = when (config.roomEffect) {
            MascotRoomEffect.CHERRY_BLOSSOMS -> 0xFFFFB7D2
            MascotRoomEffect.BUBBLE_FLOAT -> 0xFFB8ECFF
            MascotRoomEffect.FIREFLY_GLOW -> 0xFFFFEE66
            MascotRoomEffect.FLOATING_SPARKLES -> 0xFFFFE57F
            MascotRoomEffect.NONE -> when (config.habitat) {
                MascotHabitat.BLOSSOM_GARDEN -> 0xFFFFC0D9
                MascotHabitat.STARRY_CAMP -> 0xFFFFEA8A
                MascotHabitat.CORAL_COVE -> 0xFF9CE8FF
                MascotHabitat.COZY_TREEHOUSE -> 0xFFFFD8A8
                MascotHabitat.SUNNY_MEADOW -> 0xFFC5F29A
            }
        }
        val particlePrim = when (config.roomEffect) {
            MascotRoomEffect.CHERRY_BLOSSOMS -> GlPrimitive.DISC
            MascotRoomEffect.FLOATING_SPARKLES -> GlPrimitive.CONE
            else -> GlPrimitive.SPHERE
        }
        val particleCount = 14
        for (i in 0 until particleCount) {
            val angle = (i.toFloat() / particleCount.toFloat()) * (2f * PI.toFloat()) + timeSec * (0.35f + (i % 3) * 0.08f)
            val orbitR = 0.88f + (i % 4) * 0.14f
            val py = 0.24f + ((i % 5) * 0.24f) + sin(timeSec * 2.1f + i * 0.9f) * 0.09f
            val pSize = 0.042f + (i % 3) * 0.014f
            parts.add(
                GlPart(
                    primitive = particlePrim,
                    tx = cos(angle) * orbitR,
                    ty = py,
                    tz = sin(angle) * orbitR,
                    sx = pSize,
                    sy = if (particlePrim == GlPrimitive.DISC) 1f else pSize,
                    sz = pSize,
                    rx = sin(timeSec + i) * 28f,
                    ry = timeSec * 45f + i * 25f,
                    argb = particleColor,
                    emissive = 0.72f,
                    alpha = if (config.roomEffect == MascotRoomEffect.BUBBLE_FLOAT) 0.72f else 0.92f,
                    roughness = 0.18f
                )
            )
        }

        // Wi-Fi AI-Generated 3D Composite Prop anchored beside mascot on pedestal
        if (aiProp != null && aiProp.parts.isNotEmpty()) {
            val propBob = sin(timeSec * 2.2f) * 0.04f
            val propSpinDeg = sin(timeSec * 0.85f) * 14f
            val anchorX = -0.82f
            val anchorY = 0.02f + propBob
            val anchorZ = 0.16f
            val propScale = 0.52f
            val propHasTex = aiProp.texturePath.isNotBlank()
            for (spec in aiProp.parts.take(14)) {
                parts.add(
                    GlPart(
                        primitive = resolveGlPrimitive(spec.primitive),
                        tx = anchorX + spec.tx * propScale,
                        ty = anchorY + spec.ty * propScale,
                        tz = anchorZ + spec.tz * propScale,
                        sx = (spec.sx * propScale).coerceIn(0.04f, 0.9f),
                        sy = (spec.sy * propScale).coerceIn(0.04f, 0.9f),
                        sz = (spec.sz * propScale).coerceIn(0.04f, 0.9f),
                        rx = spec.rx,
                        ry = spec.ry + propSpinDeg,
                        rz = spec.rz,
                        argb = spec.colorHex,
                        emissive = spec.emissive.coerceIn(0f, 1f),
                        roughness = aiProp.finish.roughness,
                        metallic = aiProp.finish.metallic,
                        useTexture = propHasTex,
                        patternMode = aiProp.finish.patternMode
                    )
                )
            }
        }

        // Pet heart sparkles rising cleanly when petted
        if (petBounce01 > 0.05f) {
            val rise = (1f - petBounce01) * 0.78f
            parts.add(GlPart(GlPrimitive.SPHERE, -0.35f, headTopY + 0.25f + rise, 0.12f, 0.14f, 0.14f, 0.14f, argb = 0xFFFF6E91, emissive = 0.55f))
            parts.add(GlPart(GlPrimitive.SPHERE, 0.36f, headTopY + 0.40f + rise * 1.15f, 0.10f, 0.12f, 0.12f, 0.12f, argb = 0xFFFFE066, emissive = 0.65f))
        }

        return parts
    }

    fun resolveGlPrimitive(raw: String): GlPrimitive {
        return when (raw.trim().uppercase()) {
            "CAPSULE" -> GlPrimitive.CAPSULE
            "BOX", "CUBE" -> GlPrimitive.BOX
            "CYLINDER" -> GlPrimitive.CYLINDER
            "CONE" -> GlPrimitive.CONE
            "TORUS", "RING" -> GlPrimitive.TORUS
            "DISC" -> GlPrimitive.DISC
            else -> GlPrimitive.SPHERE
        }
    }

    fun buildMascotHdPedestalParts(
        finish: Mascot3dMaterialFinish,
        hasTexture: Boolean,
        habitat: MascotHabitat,
        timeSec: Float
    ): List<GlPart> {
        val trimColor = when (habitat) {
            MascotHabitat.COZY_TREEHOUSE -> 0xFFE5B48C
            MascotHabitat.BLOSSOM_GARDEN -> 0xFFF3B7C9
            MascotHabitat.STARRY_CAMP -> 0xFF8C7EE0
            MascotHabitat.CORAL_COVE -> 0xFF7AD4E6
            MascotHabitat.SUNNY_MEADOW -> 0xFF9ED48A
        }
        val shimmer = 0.24f + 0.10f * sin(timeSec * 2.2f)
        return listOf(
            GlPart(
                primitive = GlPrimitive.CYLINDER,
                tx = 0f, ty = -0.10f, tz = 0f,
                sx = 2.15f, sy = 0.09f, sz = 2.15f,
                argb = 0xFFD9C3A8,
                roughness = 0.50f,
                metallic = 0.08f,
                patternMode = 2
            ),
            GlPart(
                primitive = GlPrimitive.CYLINDER,
                tx = 0f, ty = -0.03f, tz = 0f,
                sx = 1.92f, sy = 0.06f, sz = 1.92f,
                argb = if (hasTexture) 0xFFFFFFFF else 0xFFFFF4E3,
                roughness = finish.roughness * 0.85f,
                metallic = finish.metallic * 0.5f,
                useTexture = hasTexture,
                patternMode = finish.patternMode
            ),
            GlPart(
                primitive = GlPrimitive.DISC,
                tx = 0f, ty = 0.002f, tz = 0f,
                sx = 1.88f, sy = 1f, sz = 1.88f,
                argb = if (hasTexture) 0xFFFFFFFF else 0xFFFFF8EE,
                roughness = finish.roughness * 0.75f,
                metallic = finish.metallic * 0.35f,
                useTexture = hasTexture,
                patternMode = finish.patternMode
            ),
            GlPart(
                primitive = GlPrimitive.TORUS,
                tx = 0f, ty = -0.002f, tz = 0f,
                sx = 2.58f, sy = 0.14f, sz = 2.58f,
                argb = trimColor,
                emissive = shimmer,
                roughness = 0.22f,
                metallic = 0.42f
            )
        )
    }

    fun buildMascotHdParts(
        config: MascotConfig,
        mood: MascotMood,
        petBounce01: Float,
        timeSec: Float,
        finish: Mascot3dMaterialFinish = Mascot3dMaterialFinish.PLUSH_FUR,
        aiProp: AiGenerated3dProp? = null
    ): List<GlPart> {
        val parts = ArrayList<GlPart>(64)
        val primary = config.palette.bodyHex
        val secondary = config.palette.accentHex
        val accent = config.palette.cheekHex
        val r = finish.roughness
        val m = finish.metallic
        val pat = finish.patternMode

        val idleBob = sin(timeSec * 2.5f) * 0.038f + petBounce01 * 0.32f
        val swayDeg = sin(timeSec * 1.7f) * 4.5f
        val armWaveDeg = sin(timeSec * 2.8f) * 10f + petBounce01 * 28f
        val earBounceDeg = sin(timeSec * 3.1f) * 5.5f + petBounce01 * 14f
        val scaleSquashX = 1f + petBounce01 * 0.10f
        val scaleSquashY = 1f - petBounce01 * 0.06f
        val yBase = 0.02f + idleBob

        val blinkCycle = timeSec % 3.6f
        val blinkAmount = when {
            petBounce01 > 0.22f -> 0.58f
            blinkCycle in 3.24f..3.38f -> ((blinkCycle - 3.24f) / 0.14f).coerceIn(0f, 1f)
            blinkCycle in 3.38f..3.52f -> (1f - (blinkCycle - 3.38f) / 0.14f).coerceIn(0f, 1f)
            else -> 0f
        }

        // Ground shadow
        val shadowScale = (1.22f - petBounce01 * 0.34f).coerceIn(0.65f, 1.30f)
        parts.add(
            GlPart(
                primitive = GlPrimitive.DISC,
                tx = 0f, ty = 0.013f, tz = 0f,
                sx = shadowScale, sy = 1f, sz = shadowScale,
                argb = 0xFF3E3A36, alpha = 0.26f, roughness = 0.9f
            )
        )

        // Articulated capsule legs + feet + paw pads
        val footLift = petBounce01 * 0.16f
        parts.add(GlPart(GlPrimitive.CAPSULE, -0.21f, 0.14f + footLift, 0.06f, 0.24f, 0.22f, 0.24f, rx = 12f, argb = primary, roughness = r, metallic = m, patternMode = pat))
        parts.add(GlPart(GlPrimitive.CAPSULE, 0.21f, 0.14f + footLift, 0.06f, 0.24f, 0.22f, 0.24f, rx = 12f, argb = primary, roughness = r, metallic = m, patternMode = pat))
        parts.add(GlPart(GlPrimitive.SPHERE, -0.22f, 0.08f + footLift, 0.13f, 0.22f, 0.13f, 0.27f, argb = accent, roughness = r, metallic = m, patternMode = pat))
        parts.add(GlPart(GlPrimitive.SPHERE, 0.22f, 0.08f + footLift, 0.13f, 0.22f, 0.13f, 0.27f, argb = accent, roughness = r, metallic = m, patternMode = pat))

        var headTopY = 1.08f
        var neckY = 0.62f
        var faceZ = 0.42f
        var eyeY = yBase + 0.72f

        when (config.species) {
            MascotSpecies.SPROUT_TREE -> {
                // Sculpted trunk with root flare, articulated leafy branch arms & rich layered canopy
                parts.add(GlPart(GlPrimitive.CAPSULE, 0f, yBase + 0.27f, 0f, 0.34f, 0.50f, 0.34f, argb = 0xFF8C6239, roughness = 0.62f, patternMode = 2))
                parts.add(GlPart(GlPrimitive.TORUS, 0f, yBase + 0.11f, 0f, 0.44f, 0.16f, 0.44f, argb = 0xFF7B5430, roughness = 0.68f, patternMode = 2))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.34f, yBase + 0.42f, 0.04f, 0.16f, 0.32f, 0.16f, rz = 44f + armWaveDeg, argb = 0xFF8C6239, roughness = 0.60f, patternMode = 2))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.34f, yBase + 0.42f, 0.04f, 0.16f, 0.32f, 0.16f, rz = -44f - armWaveDeg, argb = 0xFF8C6239, roughness = 0.60f, patternMode = 2))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.45f, yBase + 0.53f, 0.06f, 0.24f, 0.16f, 0.22f, rz = 22f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.45f, yBase + 0.53f, 0.06f, 0.24f, 0.16f, 0.22f, rz = -22f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                // Multi-cluster lush canopy
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.70f, 0f, 0.90f * scaleSquashX, 0.72f * scaleSquashY, 0.84f, ry = swayDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.30f, yBase + 0.84f, 0.06f, 0.48f, 0.42f, 0.46f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.30f, yBase + 0.84f, 0.06f, 0.48f, 0.42f, 0.46f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 1.00f, -0.02f, 0.52f, 0.42f, 0.48f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.14f, yBase + 0.92f, 0.24f, 0.32f, 0.26f, 0.30f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.14f, yBase + 0.92f, 0.24f, 0.32f, 0.26f, 0.30f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                headTopY = yBase + 1.20f
                neckY = yBase + 0.46f
                faceZ = 0.42f
                eyeY = yBase + 0.70f
            }

            MascotSpecies.SUNNY_BEAR -> {
                // Sculpted torso, tummy tuft, articulated capsule arms, fluffy cheeks & bouncing ears
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.35f, -0.02f, 0.74f * scaleSquashX, 0.58f * scaleSquashY, 0.64f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.34f, 0.25f, 0.44f, 0.42f, 0.19f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.38f, yBase + 0.42f, 0.05f, 0.22f, 0.34f, 0.22f, rz = 32f + armWaveDeg, rx = -14f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.38f, yBase + 0.42f, 0.05f, 0.22f, 0.34f, 0.22f, rz = -32f - armWaveDeg, rx = -14f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.78f, 0.04f, 0.78f * scaleSquashX, 0.65f * scaleSquashY, 0.70f, ry = swayDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.29f, yBase + 1.08f, 0.02f, 0.25f, 0.25f, 0.16f, rz = earBounceDeg * 0.4f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.29f, yBase + 1.08f, 0.02f, 0.25f, 0.25f, 0.16f, rz = -earBounceDeg * 0.4f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.29f, yBase + 1.08f, 0.08f, 0.14f, 0.14f, 0.08f, argb = secondary, roughness = r, metallic = m))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.29f, yBase + 1.08f, 0.08f, 0.14f, 0.14f, 0.08f, argb = secondary, roughness = r, metallic = m))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.71f, 0.36f, 0.30f, 0.21f, 0.22f, argb = secondary, roughness = 0.45f))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.75f, 0.46f, 0.10f, 0.08f, 0.08f, argb = 0xFF332622, roughness = 0.15f))
                headTopY = yBase + 1.13f
                neckY = yBase + 0.53f
                faceZ = 0.39f
                eyeY = yBase + 0.85f
            }

            MascotSpecies.DEWDROP_FOX -> {
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.35f, -0.04f, 0.66f * scaleSquashX, 0.56f * scaleSquashY, 0.62f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.35f, 0.23f, 0.38f, 0.40f, 0.20f, argb = 0xFFFFF3E4, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.35f, yBase + 0.42f, 0.05f, 0.20f, 0.32f, 0.20f, rz = 30f + armWaveDeg, rx = -12f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.35f, yBase + 0.42f, 0.05f, 0.20f, 0.32f, 0.20f, rz = -30f - armWaveDeg, rx = -12f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.78f, 0.04f, 0.76f * scaleSquashX, 0.63f * scaleSquashY, 0.70f, ry = swayDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.70f, 0.37f, 0.30f, 0.21f, 0.25f, argb = 0xFFFFF3E4, roughness = 0.45f))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.74f, 0.48f, 0.09f, 0.07f, 0.07f, argb = 0xFF2B2220, roughness = 0.14f))
                // Sculpted ears + inner tufts
                parts.add(GlPart(GlPrimitive.CONE, -0.26f, yBase + 1.13f, 0.02f, 0.26f, 0.36f, 0.22f, rz = 16f + earBounceDeg * 0.6f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CONE, 0.26f, yBase + 1.13f, 0.02f, 0.26f, 0.36f, 0.22f, rz = -16f - earBounceDeg * 0.6f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CONE, -0.25f, yBase + 1.10f, 0.06f, 0.14f, 0.22f, 0.12f, rz = 16f + earBounceDeg * 0.6f, argb = secondary, roughness = r))
                parts.add(GlPart(GlPrimitive.CONE, 0.25f, yBase + 1.10f, 0.06f, 0.14f, 0.22f, 0.12f, rz = -16f - earBounceDeg * 0.6f, argb = secondary, roughness = r))
                // Multi-segment fluffy tail
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.34f, yBase + 0.28f, -0.34f, 0.34f, 0.54f, 0.34f, rx = 32f, ry = -38f + swayDeg * 1.4f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.47f, yBase + 0.38f, -0.53f, 0.24f, 0.24f, 0.25f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                headTopY = yBase + 1.15f
                neckY = yBase + 0.52f
                faceZ = 0.39f
                eyeY = yBase + 0.85f
            }

            MascotSpecies.STARRY_BUNNY -> {
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.35f, -0.02f, 0.66f * scaleSquashX, 0.56f * scaleSquashY, 0.62f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.35f, 0.23f, 0.38f, 0.38f, 0.19f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.35f, yBase + 0.42f, 0.05f, 0.20f, 0.32f, 0.20f, rz = 32f + armWaveDeg, rx = -10f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.35f, yBase + 0.42f, 0.05f, 0.20f, 0.32f, 0.20f, rz = -32f - armWaveDeg, rx = -10f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.77f, 0.04f, 0.72f * scaleSquashX, 0.61f * scaleSquashY, 0.66f, ry = swayDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                // Articulated capsule ears with gentle bounce
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.19f, yBase + 1.22f, 0.02f, 0.24f, 0.54f, 0.18f, rz = 12f + earBounceDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.19f, yBase + 1.22f, 0.02f, 0.24f, 0.54f, 0.18f, rz = -12f - earBounceDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.19f, yBase + 1.20f, 0.07f, 0.14f, 0.38f, 0.10f, rz = 12f + earBounceDeg, argb = accent, roughness = r))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.19f, yBase + 1.20f, 0.07f, 0.14f, 0.38f, 0.10f, rz = -12f - earBounceDeg, argb = accent, roughness = r))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.25f, -0.35f, 0.25f, 0.25f, 0.25f, argb = 0xFFFFF8F2, roughness = 0.85f, patternMode = 1))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.73f, 0.38f, 0.10f, 0.08f, 0.08f, argb = accent, roughness = 0.2f))
                headTopY = yBase + 1.07f
                neckY = yBase + 0.51f
                faceZ = 0.37f
                eyeY = yBase + 0.82f
            }

            MascotSpecies.LEAFY_DINO -> {
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.38f, -0.02f, 0.74f * scaleSquashX, 0.63f * scaleSquashY, 0.74f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.36f, 0.27f, 0.44f, 0.44f, 0.21f, argb = secondary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, -0.38f, yBase + 0.44f, 0.06f, 0.21f, 0.30f, 0.21f, rz = 34f + armWaveDeg, rx = -16f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.38f, yBase + 0.44f, 0.06f, 0.21f, 0.30f, 0.21f, rz = -34f - armWaveDeg, rx = -16f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.78f, 0.08f, 0.68f * scaleSquashX, 0.58f * scaleSquashY, 0.68f, ry = swayDeg, argb = primary, roughness = r, metallic = m, patternMode = pat))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, yBase + 0.72f, 0.39f, 0.38f, 0.27f, 0.31f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                // Layered leafy back crests
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 1.09f, -0.08f, 0.17f, 0.26f, 0.19f, rx = -18f + earBounceDeg * 0.4f, argb = secondary, roughness = r))
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 0.83f, -0.35f, 0.17f, 0.26f, 0.19f, rx = -48f, argb = secondary, roughness = r))
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 0.55f, -0.45f, 0.17f, 0.26f, 0.19f, rx = -72f, argb = secondary, roughness = r))
                parts.add(GlPart(GlPrimitive.CONE, 0f, yBase + 0.27f, -0.50f, 0.36f, 0.56f, 0.36f, rx = -84f, ry = swayDeg * 1.4f, argb = primary, roughness = r, metallic = m, patternMode = pat))
                headTopY = yBase + 1.08f
                neckY = yBase + 0.55f
                faceZ = 0.43f
                eyeY = yBase + 0.85f
            }
        }

        // 3D Outfits
        when (config.outfit) {
            MascotOutfit.NONE -> Unit
            MascotOutfit.COZY_HOODIE -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, neckY - 0.14f, 0f, 0.76f, 0.34f, 0.70f, argb = 0xFF9AC8FF, roughness = 0.82f, patternMode = 1))
                parts.add(GlPart(GlPrimitive.TORUS, 0f, neckY + 0.02f, -0.04f, 0.65f, 0.26f, 0.65f, rx = 18f, argb = 0xFF79AEF2, roughness = 0.82f, patternMode = 1))
            }
            MascotOutfit.STARRY_PAJAMAS -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, neckY - 0.14f, 0f, 0.74f, 0.34f, 0.68f, argb = 0xFF3E4C8A, roughness = 0.76f, patternMode = 3))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, neckY - 0.10f, 0.34f, 0.14f, 0.14f, 0.06f, argb = 0xFFFFE066, emissive = 0.55f, roughness = 0.2f))
            }
            MascotOutfit.HERO_CAPE -> {
                parts.add(GlPart(GlPrimitive.BOX, 0f, neckY - 0.16f, -0.39f, 0.70f, 0.56f, 0.08f, rx = 16f, argb = 0xFFE65353, roughness = 0.65f))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, neckY, 0.34f, 0.14f, 0.14f, 0.08f, argb = 0xFFFFD54F, emissive = 0.35f, roughness = 0.2f, metallic = 0.6f))
            }
            MascotOutfit.EXPLORER_VEST -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, neckY - 0.14f, 0f, 0.75f, 0.32f, 0.69f, argb = 0xFF8D9F5B, roughness = 0.74f, patternMode = 1))
                parts.add(GlPart(GlPrimitive.BOX, -0.18f, neckY - 0.16f, 0.35f, 0.15f, 0.13f, 0.05f, argb = 0xFFD9C38C, roughness = 0.72f))
                parts.add(GlPart(GlPrimitive.BOX, 0.18f, neckY - 0.16f, 0.35f, 0.15f, 0.13f, 0.05f, argb = 0xFFD9C38C, roughness = 0.72f))
            }
        }

        // Expressive blinking eyes, brows, catchlights & rosy cheeks
        val eyeColor = if (mood == MascotMood.THRIVING) 0xFF1F2724 else 0xFF282828
        val eyeHeight = (0.14f * (1f - 0.82f * blinkAmount)).coerceAtLeast(0.025f)
        parts.add(GlPart(GlPrimitive.SPHERE, -0.15f, eyeY, faceZ, 0.115f, eyeHeight, 0.075f, argb = eyeColor, roughness = 0.10f, metallic = 0.12f))
        parts.add(GlPart(GlPrimitive.SPHERE, 0.15f, eyeY, faceZ, 0.115f, eyeHeight, 0.075f, argb = eyeColor, roughness = 0.10f, metallic = 0.12f))
        if (blinkAmount > 0.08f) {
            parts.add(GlPart(GlPrimitive.SPHERE, -0.15f, eyeY + 0.045f * (1f - blinkAmount * 0.5f), faceZ + 0.01f, 0.13f, 0.075f * blinkAmount + 0.02f, 0.085f, argb = primary, roughness = r))
            parts.add(GlPart(GlPrimitive.SPHERE, 0.15f, eyeY + 0.045f * (1f - blinkAmount * 0.5f), faceZ + 0.01f, 0.13f, 0.075f * blinkAmount + 0.02f, 0.085f, argb = primary, roughness = r))
        } else {
            parts.add(GlPart(GlPrimitive.SPHERE, -0.13f, eyeY + 0.032f, faceZ + 0.034f, 0.042f, 0.042f, 0.042f, argb = 0xFFFFFFFF, emissive = 0.55f, roughness = 0.1f))
            parts.add(GlPart(GlPrimitive.SPHERE, 0.17f, eyeY + 0.032f, faceZ + 0.034f, 0.042f, 0.042f, 0.042f, argb = 0xFFFFFFFF, emissive = 0.55f, roughness = 0.1f))
        }
        // Sculpted cute brows
        val browLift = petBounce01 * 0.03f
        parts.add(GlPart(GlPrimitive.CAPSULE, -0.15f, eyeY + 0.10f + browLift, faceZ - 0.01f, 0.045f, 0.12f, 0.045f, rz = 78f, argb = 0xFF3E312D, roughness = 0.6f))
        parts.add(GlPart(GlPrimitive.CAPSULE, 0.15f, eyeY + 0.10f + browLift, faceZ - 0.01f, 0.045f, 0.12f, 0.045f, rz = -78f, argb = 0xFF3E312D, roughness = 0.6f))
        // Rosy cheeks
        parts.add(GlPart(GlPrimitive.SPHERE, -0.25f, eyeY - 0.08f, faceZ - 0.01f, 0.125f, 0.075f, 0.055f, argb = accent, roughness = 0.65f))
        parts.add(GlPart(GlPrimitive.SPHERE, 0.25f, eyeY - 0.08f, faceZ - 0.01f, 0.125f, 0.075f, 0.055f, argb = accent, roughness = 0.65f))

        // 3D Accessories
        when (config.accessory) {
            MascotAccessory.NONE -> Unit
            MascotAccessory.LEAF_CROWN -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, headTopY + 0.06f, 0f, 0.065f, 0.22f, 0.065f, argb = 0xFF538E49, roughness = 0.5f))
                parts.add(GlPart(GlPrimitive.SPHERE, -0.12f, headTopY + 0.16f, 0f, 0.25f, 0.10f, 0.14f, rz = 22f + earBounceDeg * 0.5f, argb = 0xFF74C967, roughness = 0.42f))
                parts.add(GlPart(GlPrimitive.SPHERE, 0.12f, headTopY + 0.16f, 0f, 0.25f, 0.10f, 0.14f, rz = -22f - earBounceDeg * 0.5f, argb = 0xFF8BE07D, roughness = 0.42f))
            }
            MascotAccessory.BASEBALL_CAP -> {
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, headTopY - 0.02f, -0.02f, 0.64f, 0.35f, 0.62f, argb = 0xFF4285F4, roughness = 0.62f))
                parts.add(GlPart(GlPrimitive.BOX, 0f, headTopY - 0.04f, 0.30f, 0.48f, 0.05f, 0.29f, rx = 10f, argb = 0xFF1D62D1, roughness = 0.55f))
            }
            MascotAccessory.COOL_SHADES -> {
                parts.add(GlPart(GlPrimitive.BOX, -0.16f, eyeY, faceZ + 0.055f, 0.22f, 0.13f, 0.05f, argb = 0xFF1B1F26, roughness = 0.12f, metallic = 0.5f))
                parts.add(GlPart(GlPrimitive.BOX, 0.16f, eyeY, faceZ + 0.055f, 0.22f, 0.13f, 0.05f, argb = 0xFF1B1F26, roughness = 0.12f, metallic = 0.5f))
                parts.add(GlPart(GlPrimitive.BOX, 0f, eyeY + 0.02f, faceZ + 0.055f, 0.16f, 0.04f, 0.04f, argb = 0xFF2D333B, roughness = 0.18f, metallic = 0.45f))
            }
            MascotAccessory.COZY_SCARF -> {
                parts.add(GlPart(GlPrimitive.TORUS, 0f, neckY - 0.05f, 0f, 0.74f, 0.28f, 0.74f, argb = 0xFFF26D7D, roughness = 0.85f, patternMode = 1))
                parts.add(GlPart(GlPrimitive.CAPSULE, 0.21f, neckY - 0.22f, 0.33f, 0.16f, 0.32f, 0.10f, rz = -12f, argb = 0xFFD95363, roughness = 0.85f, patternMode = 1))
            }
            MascotAccessory.WIZARD_HAT -> {
                parts.add(GlPart(GlPrimitive.CYLINDER, 0f, headTopY - 0.02f, 0f, 0.84f, 0.05f, 0.84f, argb = 0xFF5A42B5, roughness = 0.45f, patternMode = 3))
                parts.add(GlPart(GlPrimitive.CONE, 0f, headTopY + 0.29f, 0f, 0.50f, 0.64f, 0.50f, rz = -6f, argb = 0xFF6B52D1, roughness = 0.45f, patternMode = 3))
                parts.add(GlPart(GlPrimitive.SPHERE, 0f, headTopY + 0.15f, 0.23f, 0.10f, 0.10f, 0.06f, argb = 0xFFFFE066, emissive = 0.60f, roughness = 0.15f, metallic = 0.6f))
            }
        }

        // Pet Pal Companion hopping beside the mascot (+right)
        if (config.petPal != MascotPetPal.NONE) {
            val palBob = abs(sin(timeSec * 3.4f)) * 0.09f + petBounce01 * 0.22f
            val px = 0.72f
            val pz = 0.20f
            val py = 0.14f + palBob
            when (config.petPal) {
                MascotPetPal.BABY_DUCKLING -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py, pz, 0.26f, 0.24f, 0.28f, argb = 0xFFFFE066, roughness = r))
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py + 0.18f, pz + 0.04f, 0.20f, 0.19f, 0.20f, argb = 0xFFFFEA8A, roughness = r))
                    parts.add(GlPart(GlPrimitive.CONE, px, py + 0.17f, pz + 0.15f, 0.08f, 0.10f, 0.08f, rx = 90f, argb = 0xFFFF9838, roughness = 0.3f))
                }
                MascotPetPal.GLOW_FIREFLY -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py + 0.34f, pz, 0.20f, 0.20f, 0.20f, argb = 0xFFFFF176, emissive = 0.85f, roughness = 0.2f))
                    parts.add(GlPart(GlPrimitive.SPHERE, px - 0.10f, py + 0.44f, pz, 0.14f, 0.06f, 0.10f, rz = 25f, argb = 0xFFE3F7FF, alpha = 0.75f, roughness = 0.15f))
                    parts.add(GlPart(GlPrimitive.SPHERE, px + 0.10f, py + 0.44f, pz, 0.14f, 0.06f, 0.10f, rz = -25f, argb = 0xFFE3F7FF, alpha = 0.75f, roughness = 0.15f))
                }
                MascotPetPal.BOUNCY_FROG -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py, pz, 0.30f, 0.22f, 0.28f, argb = 0xFF6DD17A, roughness = 0.25f))
                    parts.add(GlPart(GlPrimitive.SPHERE, px - 0.08f, py + 0.14f, pz + 0.06f, 0.09f, 0.09f, 0.09f, argb = 0xFFBCEFB4, roughness = 0.2f))
                    parts.add(GlPart(GlPrimitive.SPHERE, px + 0.08f, py + 0.14f, pz + 0.06f, 0.09f, 0.09f, 0.09f, argb = 0xFFBCEFB4, roughness = 0.2f))
                }
                MascotPetPal.SLEEPY_KITTEN -> {
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py, pz, 0.28f, 0.22f, 0.30f, argb = 0xFFFFC9A6, roughness = r))
                    parts.add(GlPart(GlPrimitive.SPHERE, px, py + 0.16f, pz + 0.06f, 0.22f, 0.20f, 0.22f, argb = 0xFFFFD8BD, roughness = r))
                    parts.add(GlPart(GlPrimitive.CONE, px - 0.08f, py + 0.29f, pz + 0.06f, 0.07f, 0.10f, 0.07f, argb = 0xFFFFB48A, roughness = r))
                    parts.add(GlPart(GlPrimitive.CONE, px + 0.08f, py + 0.29f, pz + 0.06f, 0.07f, 0.10f, 0.07f, argb = 0xFFFFB48A, roughness = r))
                }
                MascotPetPal.NONE -> Unit
            }
        }

        // Floating 3D habitat & room effect particles orbiting the mascot
        val particleColor = when (config.roomEffect) {
            MascotRoomEffect.CHERRY_BLOSSOMS -> 0xFFFFB7D2
            MascotRoomEffect.BUBBLE_FLOAT -> 0xFFB8ECFF
            MascotRoomEffect.FIREFLY_GLOW -> 0xFFFFEE66
            MascotRoomEffect.FLOATING_SPARKLES -> 0xFFFFE57F
            MascotRoomEffect.NONE -> when (config.habitat) {
                MascotHabitat.BLOSSOM_GARDEN -> 0xFFFFC0D9
                MascotHabitat.STARRY_CAMP -> 0xFFFFEA8A
                MascotHabitat.CORAL_COVE -> 0xFF9CE8FF
                MascotHabitat.COZY_TREEHOUSE -> 0xFFFFD8A8
                MascotHabitat.SUNNY_MEADOW -> 0xFFC5F29A
            }
        }
        val particlePrim = when (config.roomEffect) {
            MascotRoomEffect.CHERRY_BLOSSOMS -> GlPrimitive.DISC
            MascotRoomEffect.FLOATING_SPARKLES -> GlPrimitive.CONE
            else -> GlPrimitive.SPHERE
        }
        val particleCount = 14
        for (i in 0 until particleCount) {
            val angle = (i.toFloat() / particleCount.toFloat()) * (2f * PI.toFloat()) + timeSec * (0.35f + (i % 3) * 0.08f)
            val orbitR = 0.88f + (i % 4) * 0.14f
            val py = 0.24f + ((i % 5) * 0.24f) + sin(timeSec * 2.1f + i * 0.9f) * 0.09f
            val pSize = 0.042f + (i % 3) * 0.014f
            parts.add(
                GlPart(
                    primitive = particlePrim,
                    tx = cos(angle) * orbitR,
                    ty = py,
                    tz = sin(angle) * orbitR,
                    sx = pSize,
                    sy = if (particlePrim == GlPrimitive.DISC) 1f else pSize,
                    sz = pSize,
                    rx = sin(timeSec + i) * 28f,
                    ry = timeSec * 45f + i * 25f,
                    argb = particleColor,
                    emissive = 0.72f,
                    alpha = if (config.roomEffect == MascotRoomEffect.BUBBLE_FLOAT) 0.72f else 0.92f,
                    roughness = 0.18f
                )
            )
        }

        // Wi-Fi AI-Generated 3D Composite Prop anchored beside mascot on pedestal
        if (aiProp != null && aiProp.parts.isNotEmpty()) {
            val propBob = sin(timeSec * 2.2f) * 0.04f
            val propSpinDeg = sin(timeSec * 0.85f) * 14f
            val anchorX = -0.82f
            val anchorY = 0.02f + propBob
            val anchorZ = 0.16f
            val propScale = 0.52f
            val propHasTex = aiProp.texturePath.isNotBlank()
            for (spec in aiProp.parts.take(14)) {
                parts.add(
                    GlPart(
                        primitive = resolveGlPrimitive(spec.primitive),
                        tx = anchorX + spec.tx * propScale,
                        ty = anchorY + spec.ty * propScale,
                        tz = anchorZ + spec.tz * propScale,
                        sx = (spec.sx * propScale).coerceIn(0.04f, 0.9f),
                        sy = (spec.sy * propScale).coerceIn(0.04f, 0.9f),
                        sz = (spec.sz * propScale).coerceIn(0.04f, 0.9f),
                        rx = spec.rx,
                        ry = spec.ry + propSpinDeg,
                        rz = spec.rz,
                        argb = spec.colorHex,
                        emissive = spec.emissive.coerceIn(0f, 1f),
                        roughness = aiProp.finish.roughness,
                        metallic = aiProp.finish.metallic,
                        useTexture = propHasTex,
                        patternMode = aiProp.finish.patternMode
                    )
                )
            }
        }

        // Pet heart sparkles rising cleanly when petted
        if (petBounce01 > 0.05f) {
            val rise = (1f - petBounce01) * 0.78f
            parts.add(GlPart(GlPrimitive.SPHERE, -0.35f, headTopY + 0.25f + rise, 0.12f, 0.14f, 0.14f, 0.14f, argb = 0xFFFF6E91, emissive = 0.55f))
            parts.add(GlPart(GlPrimitive.SPHERE, 0.36f, headTopY + 0.40f + rise * 1.15f, 0.10f, 0.12f, 0.12f, 0.12f, argb = 0xFFFFE066, emissive = 0.65f))
        }

        return parts
    }

    fun buildFurnitureParts(
        itemId: String,
        flipped: Boolean,
        timeSec: Float
    ): List<GlPart> {
        val dir = if (flipped) -1f else 1f
        return when (itemId) {
            "starter_cozy_rug" -> listOf(
                GlPart(GlPrimitive.DISC, 0f, 0.016f, 0f, 1.55f, 1f, 1.15f, argb = 0xFFFFC9BE),
                GlPart(GlPrimitive.DISC, 0f, 0.020f, 0f, 1.25f, 1f, 0.90f, argb = 0xFFFFE8DF),
                GlPart(GlPrimitive.SPHERE, 0f, 0.024f, 0f, 0.24f, 0.02f, 0.22f, argb = 0xFFF48FB1)
            )
            "starter_beanbag" -> listOf(
                GlPart(GlPrimitive.SPHERE, 0f, 0.22f, 0f, 0.86f, 0.44f, 0.82f, argb = 0xFF9ACDFB),
                GlPart(GlPrimitive.SPHERE, 0f, 0.44f, -0.22f * dir, 0.66f, 0.44f, 0.46f, argb = 0xFF7CB7F2),
                GlPart(GlPrimitive.SPHERE, 0f, 0.38f, 0.10f * dir, 0.56f, 0.16f, 0.52f, argb = 0xFFCFE8FF)
            )
            "starter_potted_sprout" -> listOf(
                GlPart(GlPrimitive.CYLINDER, 0f, 0.18f, 0f, 0.36f, 0.36f, 0.36f, argb = 0xFFD27D56),
                GlPart(GlPrimitive.CYLINDER, 0f, 0.35f, 0f, 0.40f, 0.08f, 0.40f, argb = 0xFFE3936E),
                GlPart(GlPrimitive.SPHERE, 0f, 0.56f, 0f, 0.46f, 0.34f, 0.46f, argb = 0xFF5DBE6E),
                GlPart(GlPrimitive.SPHERE, -0.18f, 0.64f, 0.10f, 0.26f, 0.22f, 0.26f, argb = 0xFF7AD689),
                GlPart(GlPrimitive.SPHERE, 0.18f, 0.64f, -0.08f, 0.26f, 0.22f, 0.26f, argb = 0xFF7AD689)
            )
            "starter_paper_lantern" -> listOf(
                GlPart(GlPrimitive.CYLINDER, 0f, 0.04f, 0f, 0.36f, 0.06f, 0.36f, argb = 0xFF8C6239),
                GlPart(GlPrimitive.CYLINDER, 0f, 0.44f, 0f, 0.06f, 0.78f, 0.06f, argb = 0xFF8C6239),
                GlPart(GlPrimitive.SPHERE, 0f, 0.88f, 0f, 0.40f, 0.46f, 0.40f, argb = 0xFFFFE59E, emissive = 0.55f),
                GlPart(GlPrimitive.CYLINDER, 0f, 1.11f, 0f, 0.16f, 0.05f, 0.16f, argb = 0xFFD98B48)
            )
            "starter_rainbow_window" -> listOf(
                GlPart(GlPrimitive.BOX, 0f, 0.90f, 0f, 0.92f, 0.86f, 0.10f, argb = 0xFFC59B6D),
                GlPart(GlPrimitive.BOX, 0f, 0.90f, 0.02f, 0.76f, 0.70f, 0.08f, argb = 0xFF9BE0FF, emissive = 0.22f),
                GlPart(GlPrimitive.SPHERE, -0.14f, 1.04f, 0.07f, 0.22f, 0.14f, 0.08f, argb = 0xFFFFFFFF),
                GlPart(GlPrimitive.SPHERE, 0.18f, 1.06f, 0.07f, 0.16f, 0.16f, 0.08f, argb = 0xFFFFE066, emissive = 0.6f),
                GlPart(GlPrimitive.BOX, 0f, 0.90f, 0.06f, 0.78f, 0.04f, 0.04f, argb = 0xFFC59B6D),
                GlPart(GlPrimitive.BOX, 0f, 0.90f, 0.06f, 0.04f, 0.72f, 0.04f, argb = 0xFFC59B6D)
            )
            "starter_teddy_plush" -> listOf(
                GlPart(GlPrimitive.SPHERE, 0f, 0.20f, 0f, 0.36f, 0.34f, 0.32f, argb = 0xFFC68A5B),
                GlPart(GlPrimitive.SPHERE, 0f, 0.44f, 0.02f * dir, 0.32f, 0.30f, 0.30f, argb = 0xFFD39768),
                GlPart(GlPrimitive.SPHERE, -0.13f, 0.58f, 0.02f * dir, 0.12f, 0.12f, 0.10f, argb = 0xFFC68A5B),
                GlPart(GlPrimitive.SPHERE, 0.13f, 0.58f, 0.02f * dir, 0.12f, 0.12f, 0.10f, argb = 0xFFC68A5B),
                GlPart(GlPrimitive.SPHERE, 0f, 0.22f, 0.14f * dir, 0.16f, 0.16f, 0.08f, argb = 0xFFFFC5D3)
            )
            "starter_storybook_stack" -> listOf(
                GlPart(GlPrimitive.BOX, 0f, 0.07f, 0f, 0.54f, 0.12f, 0.38f, ry = 8f * dir, argb = 0xFF7EB6FF),
                GlPart(GlPrimitive.BOX, 0.02f, 0.19f, 0f, 0.48f, 0.11f, 0.34f, ry = -12f * dir, argb = 0xFFFFB2C8),
                GlPart(GlPrimitive.BOX, -0.02f, 0.30f, 0f, 0.42f, 0.10f, 0.30f, ry = 16f * dir, argb = 0xFFB8E8A2),
                GlPart(GlPrimitive.SPHERE, 0.14f, 0.36f, 0.06f, 0.09f, 0.06f, 0.09f, argb = 0xFFFFDF6B, emissive = 0.45f)
            )
            "starter_pet_pillow" -> listOf(
                GlPart(GlPrimitive.SPHERE, 0f, 0.10f, 0f, 0.72f, 0.20f, 0.64f, argb = 0xFFFFDF94),
                GlPart(GlPrimitive.TORUS, 0f, 0.12f, 0f, 0.72f, 0.20f, 0.64f, argb = 0xFFF5B758)
            )
            "cloud_starry_canopy" -> listOf(
                GlPart(GlPrimitive.DISC, 0f, 0.02f, 0f, 1.05f, 1f, 1.05f, argb = 0xFFD9CCFF),
                GlPart(GlPrimitive.CONE, 0f, 0.58f, 0f, 1.05f, 1.12f, 1.05f, argb = 0xFF8C73DB),
                GlPart(GlPrimitive.SPHERE, 0f, 1.18f, 0f, 0.16f, 0.16f, 0.16f, argb = 0xFFFFE57A, emissive = 0.75f)
            )
            "cloud_fairy_lights" -> {
                val glow = 0.55f + 0.30f * sin(timeSec * 3.8f)
                listOf(
                    GlPart(GlPrimitive.CYLINDER, 0f, 1.05f, 0f, 0.03f, 0.96f, 0.03f, rz = 90f, argb = 0xFF7D6B5D),
                    GlPart(GlPrimitive.SPHERE, -0.36f, 0.96f, 0.03f, 0.11f, 0.11f, 0.11f, argb = 0xFFFFE875, emissive = glow),
                    GlPart(GlPrimitive.SPHERE, -0.12f, 0.92f, 0.03f, 0.11f, 0.11f, 0.11f, argb = 0xFFFFA8CB, emissive = glow),
                    GlPart(GlPrimitive.SPHERE, 0.12f, 0.92f, 0.03f, 0.11f, 0.11f, 0.11f, argb = 0xFF8CF2DC, emissive = glow),
                    GlPart(GlPrimitive.SPHERE, 0.36f, 0.96f, 0.03f, 0.11f, 0.11f, 0.11f, argb = 0xFFFFE875, emissive = glow)
                )
            }
            "cloud_aquarium_bowl" -> listOf(
                GlPart(GlPrimitive.CYLINDER, 0f, 0.16f, 0f, 0.44f, 0.32f, 0.44f, argb = 0xFF9C724A),
                GlPart(GlPrimitive.SPHERE, 0f, 0.48f, 0f, 0.56f, 0.46f, 0.56f, argb = 0xFF95E5FF, alpha = 0.65f),
                GlPart(GlPrimitive.SPHERE, sin(timeSec * 1.5f) * 0.10f * dir, 0.48f, 0.06f, 0.15f, 0.10f, 0.10f, argb = 0xFFFF8243),
                GlPart(GlPrimitive.SPHERE, 0f, 0.32f, 0f, 0.32f, 0.08f, 0.32f, argb = 0xFFF2D4A7)
            )
            "cloud_blossom_bonsai" -> listOf(
                GlPart(GlPrimitive.BOX, 0f, 0.09f, 0f, 0.54f, 0.16f, 0.38f, argb = 0xFF5D7688),
                GlPart(GlPrimitive.CYLINDER, 0f, 0.32f, 0f, 0.14f, 0.42f, 0.14f, rz = 12f * dir, argb = 0xFF704B34),
                GlPart(GlPrimitive.SPHERE, -0.10f * dir, 0.58f, 0.04f, 0.42f, 0.28f, 0.38f, argb = 0xFFFFB5CF),
                GlPart(GlPrimitive.SPHERE, 0.14f * dir, 0.52f, -0.04f, 0.34f, 0.24f, 0.32f, argb = 0xFFFFD3E2)
            )
            "cloud_cozy_fireplace" -> {
                val flicker = 0.65f + 0.3f * sin(timeSec * 6.5f)
                listOf(
                    GlPart(GlPrimitive.BOX, 0f, 0.42f, 0f, 0.84f, 0.84f, 0.46f, argb = 0xFFD98B6C),
                    GlPart(GlPrimitive.BOX, 0f, 0.90f, 0f, 0.94f, 0.12f, 0.52f, argb = 0xFF8E6346),
                    GlPart(GlPrimitive.BOX, 0f, 0.28f, 0.12f * dir, 0.52f, 0.46f, 0.26f, argb = 0xFF2D2522),
                    GlPart(GlPrimitive.CONE, -0.08f, 0.26f, 0.14f * dir, 0.18f, 0.30f, 0.18f, argb = 0xFFFF7B33, emissive = flicker),
                    GlPart(GlPrimitive.CONE, 0.08f, 0.28f, 0.14f * dir, 0.16f, 0.34f, 0.16f, argb = 0xFFFFD24A, emissive = flicker)
                )
            }
            "cloud_music_gramophone" -> listOf(
                GlPart(GlPrimitive.BOX, 0f, 0.16f, 0f, 0.46f, 0.28f, 0.42f, argb = 0xFF7D5438),
                GlPart(GlPrimitive.DISC, 0f, 0.31f, 0f, 0.34f, 1f, 0.34f, argb = 0xFF23262E),
                GlPart(GlPrimitive.CYLINDER, -0.10f * dir, 0.42f, -0.06f, 0.06f, 0.24f, 0.06f, argb = 0xFFD9AF4B),
                GlPart(GlPrimitive.CONE, 0.04f * dir, 0.56f, 0.02f, 0.34f, 0.36f, 0.34f, rx = 50f, rz = -20f * dir, argb = 0xFFF2C85B)
            )
            else -> listOf(
                GlPart(GlPrimitive.BOX, 0f, 0.22f, 0f, 0.52f, 0.42f, 0.46f, argb = 0xFFFFCA8A),
                GlPart(GlPrimitive.BOX, 0f, 0.45f, 0f, 0.56f, 0.08f, 0.50f, argb = 0xFFE59D58)
            )
        }
    }
}
