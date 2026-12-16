package com.example

import android.app.Application
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.example.util.DeviceCompatHelper

/**
 * Configures a global Coil ImageLoader tuned for low-end Android 10+ devices and slower campus
 * networks with aggressive disk caching, bounded memory cache, and RGB_565 bitmap decoding.
 */
class CampusBiteApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        val lowRam = DeviceCompatHelper.isLowRamDevice(this)
        val memoryPercent = if (lowRam) 0.15 else 0.22
        val diskCacheBytes = if (lowRam) 30L * 1024L * 1024L else 55L * 1024L * 1024L

        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(memoryPercent)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("food_image_cache"))
                    .maxSizeBytes(diskCacheBytes)
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .allowRgb565(true)
            .respectCacheHeaders(false)
            .crossfade(if (lowRam) 0 else 150)
            .build()
    }
}
