package com.rdp.sync.display

import android.content.Context
import android.util.DisplayMetrics
import android.view.WindowManager
import com.rdp.sync.data.AppSettings
import com.rdp.sync.data.Device

data class ResolvedDeviceDisplay(val size: DesktopSize, val scalingPercent: Int)

object DeviceDisplayResolution {
    fun resolve(context: Context, device: Device, settings: AppSettings, landscape: Boolean): ResolvedDeviceDisplay {
        val configured = when (device.resolutionMode) {
            "MATCH_DEVICE" -> displaySize(context, landscape).let {
                (it.width to it.height) to device.desktopScaleFactor
            }
            "PROFILE" -> (device.width to device.height) to device.desktopScaleFactor
            else -> defaultSize(context, settings, landscape)
        }
        val size = DisplayPolicy.boundedSize(configured.first.first, configured.first.second)
        return ResolvedDeviceDisplay(size, configured.second.coerceIn(100, 500))
    }

    fun displaySize(context: Context, landscape: Boolean): DesktopSize {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val longSide = maxOf(metrics.widthPixels, metrics.heightPixels)
        val shortSide = minOf(metrics.widthPixels, metrics.heightPixels)
        return if (landscape) DesktopSize(longSide, shortSide) else DesktopSize(shortSide, longSide)
    }

    private fun defaultSize(context: Context, settings: AppSettings, landscape: Boolean): Pair<Pair<Int, Int>, Int> =
        when (settings.defaultResolutionMode) {
            "MATCH_DEVICE" -> displaySize(context, landscape).let { (it.width to it.height) to 100 }
            "PRESET_1280x720" -> (1280 to 720) to 100
            "PRESET_1920x1080" -> (1920 to 1080) to 100
            else -> settings.customResolutionPresets.find { it.id == settings.defaultResolutionMode }
                ?.let { (it.width to it.height) to it.scalingPercent }
                ?: ((1280 to 720) to 100)
        }
}
