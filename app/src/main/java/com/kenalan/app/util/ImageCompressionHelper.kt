package com.kenalan.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CompressedImageData(
    val bytes: ByteArray,
    val sizeKb: Int
)

object ImageCompressionHelper {

    suspend fun compressUriToWebp(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1200,
        maxSizeBytes: Int = 200 * 1024
    ): CompressedImageData = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Gagal membaca file gambar.")

        if (rawBytes.size > 15 * 1024 * 1024) {
            throw IllegalArgumentException("Ukuran gambar maksimal 15MB.")
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxSide / sampleSize > maxDimension * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw IllegalStateException("File gambar tidak valid.")

        val scaled = scaleDownIfNeeded(decoded, maxDimension)
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

        var quality = 85
        var outputBytes: ByteArray
        do {
            val stream = ByteArrayOutputStream()
            scaled.compress(format, quality, stream)
            outputBytes = stream.toByteArray()
            quality -= 12
        } while (outputBytes.size > maxSizeBytes && quality >= 30)

        if (scaled !== decoded) {
            scaled.recycle()
        }
        decoded.recycle()

        CompressedImageData(
            bytes = outputBytes,
            sizeKb = max(1, (outputBytes.size / 1024.0).roundToInt())
        )
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val largest = max(width, height)
        if (largest <= maxDimension) return bitmap

        val ratio = maxDimension.toFloat() / largest.toFloat()
        val targetW = max(1, (width * ratio).roundToInt())
        val targetH = max(1, (height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
