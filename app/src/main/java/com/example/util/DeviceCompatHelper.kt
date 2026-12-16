package com.example.util

import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Runtime compatibility & optimization helpers for Android 10 (API 29) through Android 15/16+ (API 35/36),
 * including low-RAM device detection, metered/slow network image tuning, and graceful picker fallbacks.
 */
object DeviceCompatHelper {

    fun isLowRamDevice(context: Context): Boolean {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.isLowRamDevice == true
        } catch (_: Exception) {
            false
        }
    }

    fun isMeteredOrSlowConnection(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val activeNetwork = cm.activeNetwork ?: return true
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
            val isUnmetered = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            val isCellular = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            val downstreamKbps = capabilities.linkDownstreamBandwidthKbps
            !isUnmetered || isCellular || (downstreamKbps in 1..2500)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Optimizes remote Unsplash food photography URLs for faster loading on slower networks
     * and lower memory footprint on budget Android 10+ phones using native WebP compression.
     */
    fun optimizeFoodImageUrl(
        rawUrl: String,
        lowBandwidth: Boolean,
        lowRam: Boolean,
    ): String {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://images.unsplash.com/", ignoreCase = true)) {
            return trimmed
        }
        val targetWidth = when {
            lowBandwidth || lowRam -> 420
            else -> 600
        }
        val targetQuality = when {
            lowBandwidth || lowRam -> 68
            else -> 76
        }
        var updated = trimmed
        updated = if (updated.contains(Regex("[?&]w=\\d+"))) {
            updated.replace(Regex("([?&])w=\\d+"), "$1w=$targetWidth")
        } else {
            "$updated${if (updated.contains('?')) '&' else '?'}w=$targetWidth"
        }
        updated = if (updated.contains(Regex("[?&]q=\\d+"))) {
            updated.replace(Regex("([?&])q=\\d+"), "$1q=$targetQuality")
        } else {
            "$updated&q=$targetQuality"
        }
        if (!updated.contains("fm=")) {
            updated = "$updated&fm=webp"
        }
        return updated
    }

    /**
     * Launches the zero-permission Android Photo Picker (Android 11–15+ & backported Android 10),
     * gracefully falling back to Android's system file picker (ACTION_GET_CONTENT) on older or
     * stripped-down Android 10 ROMs where PickVisualMedia is unavailable.
     */
    fun launchImagePickerWithFallback(
        photoPickerLauncher: ManagedActivityResultLauncher<PickVisualMediaRequest, android.net.Uri?>,
        legacyPickerLauncher: ManagedActivityResultLauncher<String, android.net.Uri?>,
        onPickerUnavailable: () -> Unit = {},
    ) {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: ActivityNotFoundException) {
            try {
                legacyPickerLauncher.launch("image/*")
            } catch (_: ActivityNotFoundException) {
                onPickerUnavailable()
            }
        } catch (_: Exception) {
            try {
                legacyPickerLauncher.launch("image/*")
            } catch (_: Exception) {
                onPickerUnavailable()
            }
        }
    }
}
