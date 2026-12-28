package com.example

import android.content.ContentUris
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.palette.graphics.Palette
import java.io.InputStream
import kotlin.math.abs

object AlbumColorExtractor {
    private const val TAG = "AlbumColorExtractor"

    fun extractColors(context: Context, song: SongEntity, onColorsExtracted: (primary: Int, secondary: Int) -> Unit) {
        val localArtFile = java.io.File(context.filesDir, "downloads/art_${song.albumId}.jpg")
        if (localArtFile.exists()) {
            try {
                val inputStream = java.io.FileInputStream(localArtFile)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream.close()
                if (bitmap != null) {
                    Palette.from(bitmap).generate { palette ->
                        if (palette != null) {
                            val primaryColor = palette.getVibrantColor(
                                palette.getDominantColor(0xFF009891.toInt())
                            )
                            val secondaryColor = palette.getLightVibrantColor(
                                palette.getMutedColor(0xFF00E3D1.toInt())
                            )
                            onColorsExtracted(primaryColor, secondaryColor)
                        }
                    }
                    return
                }
            } catch (e: Exception) {
                Log.d(TAG, "Failed to load local cover art for album ${song.albumId}", e)
            }
        } else if (song.albumId > 0) {
            try {
                val artUri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), song.albumId)
                val inputStream: InputStream? = context.contentResolver.openInputStream(artUri)
                if (inputStream != null) {
                    val bitmap = BitmapFactory.decodeStream(inputStream)
                    inputStream.close()
                    if (bitmap != null) {
                        Palette.from(bitmap).generate { palette ->
                            if (palette != null) {
                                val primaryColor = palette.getVibrantColor(
                                    palette.getDominantColor(0xFF009891.toInt())
                                )
                                val secondaryColor = palette.getLightVibrantColor(
                                    palette.getMutedColor(0xFF00E3D1.toInt())
                                )
                                onColorsExtracted(primaryColor, secondaryColor)
                            }
                        }
                        return
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "No actual cover art found for album ${song.albumId}, generating deterministic palette.")
            }
        }

        // Deterministic fallback using metadata hash
        val hash = abs((song.title + song.artist).hashCode())
        val hue = (hash % 360).toFloat()
        // Primary color: high saturation and brightness
        val primaryColor = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.75f, 0.85f))
        // Secondary color: shifted hue
        val secondaryHue = (hue + 45f) % 360f
        val secondaryColor = android.graphics.Color.HSVToColor(floatArrayOf(secondaryHue, 0.6f, 0.75f))
        
        onColorsExtracted(primaryColor, secondaryColor)
    }
}
