package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.domain.CardArtworkCropConfig
import com.example.domain.CardArtworkRegistry
import com.example.domain.CardImageFitMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Local-only, privacy-preserving image processor for user-uploaded physical card photos.
 *
 * Security & privacy guarantees:
 * - Validates JPG/JPEG/PNG/WebP MIME types before decoding.
 * - Never runs OCR or extracts card numbers, CVVs, or expiration dates.
 * - Never transmits images over the network or to third-party services.
 * - Downscales via `inSampleSize` and writes optimized private WebP assets (full + carousel thumbnail).
 * - Cleans up temporary camera captures immediately.
 */
object CardArtworkImageProcessor {

    private const val MAX_SOURCE_BYTES = 25L * 1024L * 1024L
    private const val FULL_WIDTH = 1200
    private const val FULL_HEIGHT = 756 // ~1.587 ID-1 aspect ratio
    private const val THUMB_WIDTH = 600
    private const val THUMB_HEIGHT = 378
    private const val FULL_WEBP_QUALITY = 88
    private const val THUMB_WEBP_QUALITY = 82

    val SUPPORTED_MIME_TYPES: Set<String> = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp"
    )

    data class ProcessedCardArtwork(
        val fullFileName: String,
        val thumbnailFileName: String,
        val fullByteSize: Long,
        val thumbnailByteSize: Long
    )

    data class CaptureTarget(
        val contentUri: Uri,
        val file: File
    )

    fun createCameraCaptureTarget(context: Context): CaptureTarget {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        return CaptureTarget(contentUri = uri, file = file)
    }

    fun cleanupTempCapture(file: File?) {
        if (file != null && file.exists()) {
            runCatching { file.delete() }
        }
    }

    fun isSupportedMimeType(mimeType: String?): Boolean {
        if (mimeType.isNullOrBlank()) return false
        return mimeType.lowercase() in SUPPORTED_MIME_TYPES
    }

    /**
     * Reads, validates, crops/scales according to [cropConfig], and saves both an optimized
     * full-resolution WebP and a lightweight carousel thumbnail WebP inside [outputDir].
     */
    fun processAndSaveCardPhoto(
        context: Context,
        sourceUri: Uri,
        outputDir: File,
        userPrefix: String,
        safeCardId: String,
        cropConfig: CardArtworkCropConfig
    ): Result<ProcessedCardArtwork> = runCatching {
        val declaredMime = context.contentResolver.getType(sourceUri)
        if (declaredMime != null && !isSupportedMimeType(declaredMime)) {
            throw IllegalArgumentException("Unsupported image format ($declaredMime). Use JPG, PNG, or WebP.")
        }

        val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_SOURCE_BYTES) {
                    throw IllegalArgumentException("Selected image is too large (max 25 MB).")
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } ?: throw IllegalStateException("Could not open the selected image.")

        if (rawBytes.isEmpty()) {
            throw IllegalStateException("Selected image is empty.")
        }

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
            throw IllegalArgumentException("The selected file is not a valid image.")
        }
        val actualMime = boundsOpts.outMimeType
        if (!isSupportedMimeType(actualMime)) {
            throw IllegalArgumentException("Unsupported image format. Please choose a JPG, JPEG, PNG, or WebP image.")
        }

        val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, FULL_WIDTH * 2, FULL_HEIGHT * 2)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw IllegalStateException("Could not decode the selected image.")

        val rotated = rotateIfNeeded(decoded, cropConfig.rotationDegrees)
        if (rotated !== decoded) {
            decoded.recycle()
        }

        val fullBitmap = renderToCardCanvas(rotated, FULL_WIDTH, FULL_HEIGHT, cropConfig)
        rotated.recycle()

        val thumbBitmap = Bitmap.createScaledBitmap(fullBitmap, THUMB_WIDTH, THUMB_HEIGHT, true)

        outputDir.mkdirs()
        val ts = System.currentTimeMillis()
        val fullName = "card_${userPrefix}_${safeCardId}_${ts}.webp"
        val thumbName = "card_thumb_${userPrefix}_${safeCardId}_${ts}.webp"
        val fullFile = File(outputDir, fullName)
        val thumbFile = File(outputDir, thumbName)

        try {
            writeWebp(fullBitmap, fullFile, FULL_WEBP_QUALITY)
            writeWebp(thumbBitmap, thumbFile, THUMB_WEBP_QUALITY)
        } finally {
            fullBitmap.recycle()
            if (thumbBitmap !== fullBitmap) thumbBitmap.recycle()
        }

        if (!fullFile.exists() || fullFile.length() == 0L) {
            fullFile.delete()
            thumbFile.delete()
            throw IllegalStateException("Failed to save optimized card artwork.")
        }

        ProcessedCardArtwork(
            fullFileName = fullName,
            thumbnailFileName = thumbName,
            fullByteSize = fullFile.length(),
            thumbnailByteSize = thumbFile.length()
        )
    }

    internal fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    internal fun computeTargetAspectRatio(): Float = CardArtworkRegistry.STANDARD_CARD_ASPECT_RATIO

    private fun rotateIfNeeded(source: Bitmap, rotationDegrees: Int): Bitmap {
        val norm = ((rotationDegrees % 360) + 360) % 360
        if (norm == 0) return source
        val matrix = Matrix().apply { postRotate(norm.toFloat()) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun renderToCardCanvas(
        source: Bitmap,
        targetW: Int,
        targetH: Int,
        cropConfig: CardArtworkCropConfig
    ): Bitmap {
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        // Neutral clean slate backing for FIT mode letterboxing (matches dark neutral placeholder cleanly)
        canvas.drawColor(Color.rgb(24, 30, 42))

        val srcW = source.width.toFloat().coerceAtLeast(1f)
        val srcH = source.height.toFloat().coerceAtLeast(1f)
        val baseScale = when (cropConfig.fitMode) {
            CardImageFitMode.FIT -> min(targetW / srcW, targetH / srcH)
            CardImageFitMode.COVER -> max(targetW / srcW, targetH / srcH)
        }
        val zoom = cropConfig.zoom.coerceIn(1f, 3.5f)
        val finalScale = baseScale * zoom
        val drawW = srcW * finalScale
        val drawH = srcH * finalScale

        val dx = (targetW - drawW) / 2f + cropConfig.offsetXFraction.coerceIn(-1f, 1f) * targetW * 0.5f
        val dy = (targetH - drawH) / 2f + cropConfig.offsetYFraction.coerceIn(-1f, 1f) * targetH * 0.5f

        val dstRect = RectF(dx, dy, dx + drawW, dy + drawH)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, null, dstRect, paint)
        return out
    }

    private fun writeWebp(bitmap: Bitmap, dest: File, quality: Int) {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        FileOutputStream(dest).use { stream ->
            bitmap.compress(format, quality.coerceIn(40, 100), stream)
        }
    }

    fun formatFileSizeKb(bytes: Long): String {
        val kb = (bytes / 1024.0).roundToInt().coerceAtLeast(1)
        return "$kb KB"
    }
}
