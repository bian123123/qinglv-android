package com.qinglv.health.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

/** Input dimensions and decode planning are isolated for regression tests. */
internal object MealPhotoSizing {
    const val MAX_SIDE = 800
    private const val MAX_SOURCE_SIDE = 50_000
    private const val MAX_SOURCE_PIXELS = 200_000_000L

    fun target(width: Int, height: Int, maxSide: Int = MAX_SIDE): Pair<Int, Int> {
        require(width > 0 && height > 0) { "无法识别图片格式，请尝试 JPG、PNG 或 WebP" }
        require(width <= MAX_SOURCE_SIDE && height <= MAX_SOURCE_SIDE &&
            width.toLong() * height <= MAX_SOURCE_PIXELS) { "图片分辨率过大，请先缩小图片" }
        val safeMaxSide = maxSide.coerceIn(256, 2048)
        val longest = max(width, height)
        val scale = minOf(1.0, safeMaxSide.toDouble() / longest)
        return (width * scale).roundToInt().coerceAtLeast(1) to
            (height * scale).roundToInt().coerceAtLeast(1)
    }

    fun sampleSize(width: Int, height: Int, maxSide: Int = MAX_SIDE): Int {
        val safeMaxSide = maxSide.coerceIn(256, 2048)
        target(width, height, safeMaxSide) // Reject invalid / extreme metadata before decoding.
        val longest = max(width, height)
        var sample = 1
        while (longest / (sample * 2) >= safeMaxSide) sample *= 2
        return sample
    }
}

private const val MAX_INPUT_BYTES = 32L * 1024L * 1024L

/**
 * Copy the provider stream once (some content providers cannot be opened repeatedly),
 * decode a sampled bitmap, and encode a small JPEG without source metadata.
 */
internal fun encodeImageUriToJpegBase64(
    context: Context,
    uri: Uri,
    maxSide: Int = MealPhotoSizing.MAX_SIDE
): Pair<Bitmap, String> {
    val cached = File.createTempFile("meal-photo-", ".img", context.cacheDir)
    try {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException("无法打开图片，请重新选择")
        input.use { stream ->
            cached.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    if (count == 0) continue
                    total += count
                    require(total <= MAX_INPUT_BYTES) { "图片文件超过 32 MB，请选择较小图片" }
                    output.write(buffer, 0, count)
                }
                require(total > 0L) { "图片文件为空或未下载完成" }
            }
        }

        val decoded = if (Build.VERSION.SDK_INT >= 28) {
            try {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(cached)) { decoder, info, _ ->
                    val (width, height) = MealPhotoSizing.target(info.size.width, info.size.height, maxSide)
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.setTargetSize(width, height)
                }
            } catch (_: ImageDecoder.DecodeException) {
                decodeLegacy(cached, maxSide)
            }
        } else {
            decodeLegacy(cached, maxSide)
        }

        // Flatten transparency onto white (PNG/WebP), avoiding black backgrounds in JPEG.
        val result = if (decoded.hasAlpha()) {
            Bitmap.createBitmap(decoded.width, decoded.height, Bitmap.Config.ARGB_8888).also { solid ->
                Canvas(solid).apply {
                    drawColor(Color.WHITE)
                    drawBitmap(decoded, 0f, 0f, null)
                }
                solid.setHasAlpha(false)
                decoded.recycle()
            }
        } else decoded
        val bytes = ByteArrayOutputStream()
        if (!result.compress(Bitmap.CompressFormat.JPEG, 78, bytes) || bytes.size() == 0) {
            result.recycle()
            throw IOException("图片压缩失败，请换一张图片")
        }
        return result to Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
    } finally {
        cached.delete()
    }
}

private fun decodeLegacy(file: File, maxSide: Int = MealPhotoSizing.MAX_SIDE): Bitmap {
    // Bounds-only decode deliberately returns null, even on success. Validate metadata,
    // rather than interpreting the decoder's normal null return as a failed read.
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    val sample = MealPhotoSizing.sampleSize(bounds.outWidth, bounds.outHeight, maxSide)
    val raw = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        ?: throw IOException("图片解码失败，请尝试 JPG、PNG 或 WebP")
    val orientation = try {
        ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } catch (_: IOException) {
        ExifInterface.ORIENTATION_NORMAL
    }
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.setRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.setRotate(-90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
    }
    val rotated = if (matrix.isIdentity) raw else {
        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
            if (it !== raw) raw.recycle()
        }
    }
    val (width, height) = MealPhotoSizing.target(rotated.width, rotated.height, maxSide)
    return if (rotated.width == width && rotated.height == height) rotated else {
        Bitmap.createScaledBitmap(rotated, width, height, true).also {
            if (it !== rotated) rotated.recycle()
        }
    }
}
