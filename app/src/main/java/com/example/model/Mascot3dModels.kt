package com.example.model

import com.example.data.ConnectivityTier

enum class Mascot3dQualityTier(
    val badgeEmoji: String,
    val badgeLabel: String
) {
    LOW_POLY_OFFLINE("🧊", "Low-Poly 3D • Offline"),
    ULTRA_HD_CLOUD("✨", "Ultra-HD 3D • Wi-Fi")
}

fun resolveMascot3dQualityTier(connectivityTier: ConnectivityTier): Mascot3dQualityTier =
    if (connectivityTier == ConnectivityTier.WIFI_CONNECTED) {
        Mascot3dQualityTier.ULTRA_HD_CLOUD
    } else {
        Mascot3dQualityTier.LOW_POLY_OFFLINE
    }

enum class Mascot3dMaterialFinish(
    val title: String,
    val emoji: String,
    val roughness: Float,
    val metallic: Float,
    val patternMode: Int,
    val promptHint: String
) {
    PLUSH_FUR(
        title = "Plush Fur",
        emoji = "🧸",
        roughness = 0.84f,
        metallic = 0.0f,
        patternMode = 1,
        promptHint = "soft woven felt and cozy plush toy texture"
    ),
    GLOSSY_CLAY(
        title = "Glossy Clay",
        emoji = "🫧",
        roughness = 0.20f,
        metallic = 0.06f,
        patternMode = 0,
        promptHint = "smooth pastel polymer clay ceramic glaze"
    ),
    STARRY_CRYSTAL(
        title = "Starry Crystal",
        emoji = "💎",
        roughness = 0.14f,
        metallic = 0.44f,
        patternMode = 3,
        promptHint = "iridescent pastel crystal facets with stardust sparkles"
    ),
    WARM_WOOD(
        title = "Warm Wood",
        emoji = "🪵",
        roughness = 0.56f,
        metallic = 0.0f,
        patternMode = 2,
        promptHint = "hand-carved warm maple wood grain craft texture"
    )
}

data class AiSculptedPartSpec(
    val primitive: String,
    val tx: Float,
    val ty: Float,
    val tz: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val rx: Float = 0f,
    val ry: Float = 0f,
    val rz: Float = 0f,
    val colorHex: Long,
    val emissive: Float = 0f
)

data class AiGenerated3dProp(
    val id: String,
    val prompt: String,
    val title: String,
    val finish: Mascot3dMaterialFinish,
    val parts: List<AiSculptedPartSpec>,
    val texturePath: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
