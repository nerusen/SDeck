package com.rdp.sync.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream

object SessionPreviewStore {
    private const val PREFS_NAME = "sdeck_session_meta"
    private const val DIR_NAME = "session_previews"
    private const val MAX_WIDTH = 800
    private const val JPEG_QUALITY = 82

    fun saveSessionSnapshot(context: Context, deviceId: Long, sourceBitmap: Bitmap) {
        try {
            val dir = File(context.filesDir, DIR_NAME)
            if (!dir.exists()) dir.mkdirs()
            
            val scaled = if (sourceBitmap.width > MAX_WIDTH) {
                val ratio = MAX_WIDTH.toFloat() / sourceBitmap.width
                val newHeight = (sourceBitmap.height * ratio).toInt()
                Bitmap.createScaledBitmap(sourceBitmap, MAX_WIDTH, newHeight, true)
            } else {
                sourceBitmap
            }
            
            val file = File(dir, "device_${deviceId}.jpg")
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            
            if (scaled != sourceBitmap) scaled.recycle()
            
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong("last_connected_$deviceId", System.currentTimeMillis())
                .apply()
        } catch (e: Exception) {
            // Silent fail, never crash on snapshot save
        }
    }

    fun getSessionPreviewFile(context: Context, deviceId: Long): File? {
        val file = File(File(context.filesDir, DIR_NAME), "device_${deviceId}.jpg")
        return if (file.exists() && file.length() > 0) file else null
    }

    fun getLastConnectedAt(context: Context, deviceId: Long): Long? {
        val timestamp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong("last_connected_$deviceId", 0L)
        return if (timestamp > 0L) timestamp else null
    }

    fun deleteSessionPreview(context: Context, deviceId: Long) {
        try {
            getSessionPreviewFile(context, deviceId)?.delete()
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove("last_connected_$deviceId")
                .apply()
        } catch (e: Exception) {
            // Silent fail
        }
    }

    fun loadPreviewBitmap(file: File): ImageBitmap? {
        return try {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
    
    fun clearAll(context: Context) {
        try {
            val dir = File(context.filesDir, DIR_NAME)
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        } catch (e: Exception) {
            // Silent fail
        }
    }
}
