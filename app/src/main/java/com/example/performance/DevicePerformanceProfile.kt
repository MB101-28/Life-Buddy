package com.example.performance

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CopyOnWriteArrayList

enum class RamPerformanceTier {
    ULTRA_LITE,
    LITE_1GB,
    STANDARD
}

enum class LiteModeOverride(val label: String, val emoji: String, val description: String) {
    AUTO("Auto", "⚡", "Detects RAM, CPU, and Android version automatically"),
    FORCE_ULTRA_LITE("Lite (2D)", "🌿", "Always use 2D room, calm motion, and battery saver"),
    FORCE_STANDARD("Full", "✨", "Use 3D room and full animations on capable devices");

    companion object {
        fun fromRaw(raw: String?): LiteModeOverride =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

data class DevicePerformanceProfile(
    val tier: RamPerformanceTier,
    val totalRamMb: Long,
    val isSystemLowRam: Boolean,
    val useHighDetail3d: Boolean,
    val glTargetFrameMs: Long,
    val maxStoryboardCellPx: Int,
    val maxDecodeImageDimPx: Int,
    val maxStorybookPageDimPx: Int,
    val maxMascotTextureDimPx: Int,
    val preferRgb565: Boolean,
    val coilMemoryCachePercent: Double,
    val coilDiskCacheBytes: Long,
    val maxVideoUploadBytes: Int,
    val maxDocUploadBytes: Int,
    val use2dCozyMascotOnly: Boolean = false,
    val enableBatterySaverPolling: Boolean = false,
    val appGuardScreenOnPollMs: Long = 250L,
    val appGuardScreenOffPollMs: Long = 1_200L,
    val appliedOverride: LiteModeOverride = LiteModeOverride.AUTO,
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val cpuCores: Int = 8
) {
    val isUltraLite: Boolean
        get() = tier == RamPerformanceTier.ULTRA_LITE

    val isLowRam: Boolean
        get() = tier == RamPerformanceTier.LITE_1GB || tier == RamPerformanceTier.ULTRA_LITE
}

private const val ULTRA_LITE_RAM_BYTES_THRESHOLD = 850_000_000L // <= ~810 MB (512MB–768MB phones)
private const val LOW_RAM_BYTES_THRESHOLD = 1_610_612_736L // 1.5 GiB catches 1 GB & 1.5 GB devices

fun computeDevicePerformanceProfile(
    isSystemLowRam: Boolean,
    totalRamBytes: Long,
    override: LiteModeOverride = LiteModeOverride.AUTO,
    sdkInt: Int = 24,
    cpuCores: Int = 8
): DevicePerformanceProfile {
    val safeRamMb = if (totalRamBytes > 0L) (totalRamBytes / (1024L * 1024L)).coerceAtLeast(1L) else 0L
    val safeCpuCores = cpuCores.coerceAtLeast(1)

    val resolvedTier = when (override) {
        LiteModeOverride.FORCE_ULTRA_LITE -> RamPerformanceTier.ULTRA_LITE
        LiteModeOverride.FORCE_STANDARD -> RamPerformanceTier.STANDARD
        LiteModeOverride.AUTO -> when {
            sdkInt <= Build.VERSION_CODES.M -> RamPerformanceTier.ULTRA_LITE // Android 5.0–6.0
            totalRamBytes in 1L..ULTRA_LITE_RAM_BYTES_THRESHOLD -> RamPerformanceTier.ULTRA_LITE // 512MB–768MB
            isSystemLowRam && safeCpuCores <= 4 -> RamPerformanceTier.ULTRA_LITE
            isSystemLowRam || (totalRamBytes in 1L..LOW_RAM_BYTES_THRESHOLD) -> RamPerformanceTier.LITE_1GB
            else -> RamPerformanceTier.STANDARD
        }
    }

    return when (resolvedTier) {
        RamPerformanceTier.ULTRA_LITE -> DevicePerformanceProfile(
            tier = RamPerformanceTier.ULTRA_LITE,
            totalRamMb = safeRamMb,
            isSystemLowRam = isSystemLowRam,
            useHighDetail3d = false,
            glTargetFrameMs = 50L,
            maxStoryboardCellPx = 192,
            maxDecodeImageDimPx = 384,
            maxStorybookPageDimPx = 480,
            maxMascotTextureDimPx = 96,
            preferRgb565 = true,
            coilMemoryCachePercent = 0.06,
            coilDiskCacheBytes = 8L * 1024L * 1024L,
            maxVideoUploadBytes = 8 * 1024 * 1024,
            maxDocUploadBytes = 6 * 1024 * 1024,
            use2dCozyMascotOnly = true,
            enableBatterySaverPolling = true,
            appGuardScreenOnPollMs = 850L,
            appGuardScreenOffPollMs = 3_000L,
            appliedOverride = override,
            sdkInt = sdkInt,
            cpuCores = safeCpuCores
        )
        RamPerformanceTier.LITE_1GB -> DevicePerformanceProfile(
            tier = RamPerformanceTier.LITE_1GB,
            totalRamMb = safeRamMb,
            isSystemLowRam = isSystemLowRam,
            useHighDetail3d = false,
            glTargetFrameMs = 33L,
            maxStoryboardCellPx = 256,
            maxDecodeImageDimPx = 512,
            maxStorybookPageDimPx = 640,
            maxMascotTextureDimPx = 128,
            preferRgb565 = true,
            coilMemoryCachePercent = 0.10,
            coilDiskCacheBytes = 16L * 1024L * 1024L,
            maxVideoUploadBytes = 12 * 1024 * 1024,
            maxDocUploadBytes = 10 * 1024 * 1024,
            use2dCozyMascotOnly = false,
            enableBatterySaverPolling = true,
            appGuardScreenOnPollMs = 500L,
            appGuardScreenOffPollMs = 2_000L,
            appliedOverride = override,
            sdkInt = sdkInt,
            cpuCores = safeCpuCores
        )
        RamPerformanceTier.STANDARD -> DevicePerformanceProfile(
            tier = RamPerformanceTier.STANDARD,
            totalRamMb = safeRamMb,
            isSystemLowRam = false,
            useHighDetail3d = true,
            glTargetFrameMs = 16L,
            maxStoryboardCellPx = 384,
            maxDecodeImageDimPx = 768,
            maxStorybookPageDimPx = 900,
            maxMascotTextureDimPx = 256,
            preferRgb565 = false,
            coilMemoryCachePercent = 0.20,
            coilDiskCacheBytes = 48L * 1024L * 1024L,
            maxVideoUploadBytes = 18 * 1024 * 1024,
            maxDocUploadBytes = 15 * 1024 * 1024,
            use2dCozyMascotOnly = false,
            enableBatterySaverPolling = false,
            appGuardScreenOnPollMs = 250L,
            appGuardScreenOffPollMs = 1_200L,
            appliedOverride = override,
            sdkInt = sdkInt,
            cpuCores = safeCpuCores
        )
    }
}

object PerformanceRuntime {

    @Volatile
    private var lastSystemLowRam: Boolean = false

    @Volatile
    private var lastTotalRamBytes: Long = 4L * 1024L * 1024L * 1024L

    @Volatile
    private var lastOverride: LiteModeOverride = LiteModeOverride.AUTO

    private val _profileFlow = MutableStateFlow(
        computeDevicePerformanceProfile(
            isSystemLowRam = false,
            totalRamBytes = 4L * 1024L * 1024L * 1024L,
            override = LiteModeOverride.AUTO,
            sdkInt = Build.VERSION.SDK_INT,
            cpuCores = Runtime.getRuntime().availableProcessors()
        )
    )
    val profileFlow: StateFlow<DevicePerformanceProfile> = _profileFlow.asStateFlow()

    val currentProfile: DevicePerformanceProfile
        get() = _profileFlow.value

    @Volatile
    private var initialized = false

    private val trimListeners = CopyOnWriteArrayList<(Int) -> Unit>()

    fun init(context: Context): DevicePerformanceProfile {
        if (initialized) return currentProfile
        runCatching {
            val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            lastSystemLowRam = am?.isLowRamDevice ?: false
            lastTotalRamBytes = memInfo.totalMem.takeIf { it > 0L } ?: (2L * 1024L * 1024L * 1024L)
        }.onFailure {
            lastSystemLowRam = false
            lastTotalRamBytes = 2L * 1024L * 1024L * 1024L
        }
        val computed = computeDevicePerformanceProfile(
            isSystemLowRam = lastSystemLowRam,
            totalRamBytes = lastTotalRamBytes,
            override = lastOverride,
            sdkInt = Build.VERSION.SDK_INT,
            cpuCores = Runtime.getRuntime().availableProcessors()
        )
        _profileFlow.value = computed
        initialized = true
        return computed
    }

    fun applyLiteModeOverride(override: LiteModeOverride): DevicePerformanceProfile {
        lastOverride = override
        val updated = computeDevicePerformanceProfile(
            isSystemLowRam = lastSystemLowRam,
            totalRamBytes = lastTotalRamBytes,
            override = override,
            sdkInt = Build.VERSION.SDK_INT,
            cpuCores = Runtime.getRuntime().availableProcessors()
        )
        _profileFlow.value = updated
        return updated
    }

    fun addTrimListener(listener: (Int) -> Unit) {
        trimListeners.addIfAbsent(listener)
    }

    fun removeTrimListener(listener: (Int) -> Unit) {
        trimListeners.remove(listener)
    }

    @Suppress("DEPRECATION")
    fun notifyTrimMemory(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            trimListeners.forEach { listener ->
                runCatching { listener(level) }
            }
        }
    }
}
