package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.imageLoader
import coil.memory.MemoryCache
import com.example.performance.PerformanceRuntime

class LifeBuddyApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        // Lightweight RAM/API detection only; heavy work is deferred off cold-start main thread.
        PerformanceRuntime.init(this)
    }

    override fun newImageLoader(): ImageLoader {
        val profile = PerformanceRuntime.init(this)
        return ImageLoader.Builder(this)
            .allowRgb565(profile.preferRgb565)
            .crossfade(!profile.isLowRam)
            .respectCacheHeaders(false)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(profile.coilMemoryCachePercent)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(profile.coilDiskCacheBytes)
                    .build()
            }
            .build()
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        PerformanceRuntime.notifyTrimMemory(level)
        val profile = PerformanceRuntime.currentProfile
        val aggressiveTrim = profile.isUltraLite && level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE
        if (aggressiveTrim ||
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            runCatching {
                val loader = imageLoader
                if (aggressiveTrim ||
                    level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                    level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE
                ) {
                    loader.memoryCache?.clear()
                } else {
                    loader.memoryCache?.trimMemory(level)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onLowMemory() {
        super.onLowMemory()
        PerformanceRuntime.notifyTrimMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
        runCatching { imageLoader.memoryCache?.clear() }
    }
}
