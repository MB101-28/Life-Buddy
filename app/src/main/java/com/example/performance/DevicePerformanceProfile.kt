package com.example.performance

import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import java.util.concurrent.CopyOnWriteArrayList

enum class RamPerformanceTier {
    LITE_1GB,
    STANDARD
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
    val maxDocUploadBytes: Int
) {
    val isLowRam: Boolean
        get() = tier == RamPerformanceTier.LITE_1GB
}

private const val LOW_RAM_BYTES_THRESHOLD = 1_610_612_736L // 1.5 GiB catches 1 GB & 1.5 GB devices

fun computeDevicePerformanceProfile(
    isSystemLowRam: Boolean,
    totalRamBytes: Long
): DevicePerformanceProfile {
    val safeRamMb = if (totalRamBytes > 0L) (totalRamBytes / (1024L * 1024L)).coerceAtLeast(1L) else 0L
    val lowRam = isSystemLowRam || (totalRamBytes in 1L..LOW_RAM_BYTES_THRESHOLD)
    return if (lowRam) {
        DevicePerformanceProfile(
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
            maxDocUploadBytes = 10 * 1024 * 1024
        )
    } else {
        DevicePerformanceProfile(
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
            maxDocUploadBytes = 15 * 1024 * 1024
        )
    }
}

object PerformanceRuntime {

    @Volatile
    var currentProfile: DevicePerformanceProfile = computeDevicePerformanceProfile(
        isSystemLowRam = false,
        totalRamBytes = 4L * 1024L * 1024L * 1024L
    )
        private set

    @Volatile
    private var initialized = false

    private val trimListeners = CopyOnWriteArrayList<(Int) -> Unit>()

    fun init(context: Context): DevicePerformanceProfile {
        if (initialized) return currentProfile
        val computed = runCatching {
            val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val isSysLowRam = am?.isLowRamDevice ?: false
            computeDevicePerformanceProfile(
                isSystemLowRam = isSysLowRam,
                totalRamBytes = memInfo.totalMem
            )
        }.getOrElse {
            computeDevicePerformanceProfile(isSystemLowRam = false, totalRamBytes = 2L * 1024L * 1024L * 1024L)
        }
        currentProfile = computed
        initialized = true
        return computed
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
