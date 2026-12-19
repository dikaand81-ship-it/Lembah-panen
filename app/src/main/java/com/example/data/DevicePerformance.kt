package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext

/**
 * Hardware RAM detector & memory-safe RGB_565 bitmap sampler for 3GB–4GB RAM devices.
 */
object DevicePerformance {

    fun detectDefaultGraphicsQuality(context: Context): GraphicsQuality {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return GraphicsQuality.LOW_RAM
        if (am.isLowRamDevice) return GraphicsQuality.LOW_RAM
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalBytes = memInfo.totalMem
        return when {
            totalBytes <= 4_450_000_000L -> GraphicsQuality.LOW_RAM
            totalBytes <= 6_500_000_000L -> GraphicsQuality.BALANCED
            else -> GraphicsQuality.HIGH
        }
    }

    fun decodeSampledBitmap(
        context: Context,
        @DrawableRes resId: Int,
        reqWidth: Int,
        reqHeight: Int
    ): ImageBitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        var inSample = 1
        val halfH = bounds.outHeight / 2
        val halfW = bounds.outWidth / 2
        while (halfH / inSample >= reqHeight && halfW / inSample >= reqWidth) {
            inSample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = inSample.coerceAtLeast(1)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
    }.getOrNull()
}

@Composable
fun rememberSampledDrawableBitmap(
    @DrawableRes resId: Int,
    reqWidth: Int,
    reqHeight: Int
): ImageBitmap? {
    val context = LocalContext.current
    return remember(context, resId, reqWidth, reqHeight) {
        DevicePerformance.decodeSampledBitmap(context, resId, reqWidth, reqHeight)
    }
}
