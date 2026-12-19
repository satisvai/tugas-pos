package id.unsia.kasirku.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import android.view.View
import android.widget.ImageView
import java.io.File
import java.io.FileOutputStream

object ProductImageLoader {
    private const val RES_PREFIX = "res:"
    private const val IMAGES_DIR = "product_images"
    private const val MAX_DIMENSION_PX = 640

    private val bitmapCache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount / 1024
        }
    }

    fun loadInto(
        imageView: ImageView,
        fallbackView: View?,
        imagePath: String
    ) {
        val trimmed = imagePath.trim()
        if (trimmed.isEmpty()) {
            showFallback(imageView, fallbackView)
            return
        }

        val cached = bitmapCache.get(trimmed)
        if (cached != null && !cached.isRecycled) {
            showBitmap(imageView, fallbackView, cached)
            return
        }

        val bitmap = decodeImage(imageView.context, trimmed)
        if (bitmap != null) {
            bitmapCache.put(trimmed, bitmap)
            showBitmap(imageView, fallbackView, bitmap)
        } else {
            showFallback(imageView, fallbackView)
        }
    }

    fun saveFromUri(context: Context, uri: Uri): String? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            saveFromBitmap(context, decoded)
        } catch (e: Exception) {
            PosLogger.e("Failed saving image from URI", e)
            null
        }
    }

    fun saveFromBitmap(context: Context, source: Bitmap): String? {
        return try {
            val scaled = scaleDownIfNeeded(source, MAX_DIMENSION_PX)
            val dir = File(context.filesDir, IMAGES_DIR).apply { if (!exists()) mkdirs() }
            val file = File(dir, "prod_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            bitmapCache.put(file.absolutePath, scaled)
            file.absolutePath
        } catch (e: Exception) {
            PosLogger.e("Failed saving bitmap to internal storage", e)
            null
        }
    }

    private fun decodeImage(context: Context, path: String): Bitmap? {
        return try {
            if (path.startsWith(RES_PREFIX)) {
                val resName = path.removePrefix(RES_PREFIX)
                val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
                if (resId == 0) return null
                BitmapFactory.decodeResource(context.resources, resId)
            } else {
                val file = File(path)
                if (!file.exists()) return null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX)
                }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }
        } catch (e: Exception) {
            PosLogger.e("Failed decoding product image: $path", e)
            null
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxOf(width, height).toFloat()
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqSize: Int): Int {
        var inSampleSize = 1
        if (width > reqSize || height > reqSize) {
            var halfW = width / 2
            var halfH = height / 2
            while (halfW / inSampleSize >= reqSize && halfH / inSampleSize >= reqSize) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun showBitmap(imageView: ImageView, fallbackView: View?, bitmap: Bitmap) {
        imageView.setImageBitmap(bitmap)
        imageView.visibility = View.VISIBLE
        fallbackView?.visibility = View.GONE
    }

    private fun showFallback(imageView: ImageView, fallbackView: View?) {
        imageView.setImageDrawable(null)
        imageView.visibility = View.GONE
        fallbackView?.visibility = View.VISIBLE
    }
}
