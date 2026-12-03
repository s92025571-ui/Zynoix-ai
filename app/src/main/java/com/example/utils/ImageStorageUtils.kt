package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class PreparedImageResult {
  data class Success(val base64: String, val mimeType: String, val previewBitmap: Bitmap) : PreparedImageResult()
  data class Error(val reason: ImageErrorReason) : PreparedImageResult()
}

enum class ImageErrorReason {
  TOO_LARGE,
  UNSUPPORTED_FORMAT,
}

object ImageStorageUtils {
  private const val MAX_RAW_BYTES = 20 * 1024 * 1024 // 20 MB input safety limit
  private const val MAX_UPLOAD_BYTES = 4 * 1024 * 1024 // 4 MB compressed inlineData limit
  private const val MAX_DIMENSION_PX = 1600

  fun createTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
  }

  suspend fun prepareImageForGemini(context: Context, uri: Uri): PreparedImageResult =
    withContext(Dispatchers.IO) {
      try {
        val resolver = context.contentResolver
        val rawBytes = resolver.openInputStream(uri)?.use { stream ->
          val buffer = ByteArrayOutputStream()
          val chunk = ByteArray(8192)
          var total = 0
          while (true) {
            val read = stream.read(chunk)
            if (read == -1) break
            total += read
            if (total > MAX_RAW_BYTES) {
              return@withContext PreparedImageResult.Error(ImageErrorReason.TOO_LARGE)
            }
            buffer.write(chunk, 0, read)
          }
          buffer.toByteArray()
        } ?: return@withContext PreparedImageResult.Error(ImageErrorReason.UNSUPPORTED_FORMAT)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
          return@withContext PreparedImageResult.Error(ImageErrorReason.UNSUPPORTED_FORMAT)
        }

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX, MAX_DIMENSION_PX)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
          ?: return@withContext PreparedImageResult.Error(ImageErrorReason.UNSUPPORTED_FORMAT)

        var quality = 88
        var compressed: ByteArray
        do {
          val out = ByteArrayOutputStream()
          bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
          compressed = out.toByteArray()
          quality -= 12
        } while (compressed.size > MAX_UPLOAD_BYTES && quality >= 30)

        if (compressed.size > MAX_UPLOAD_BYTES) {
          return@withContext PreparedImageResult.Error(ImageErrorReason.TOO_LARGE)
        }

        val b64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
        PreparedImageResult.Success(
          base64 = b64,
          mimeType = "image/jpeg",
          previewBitmap = bitmap,
        )
      } catch (_: Exception) {
        PreparedImageResult.Error(ImageErrorReason.UNSUPPORTED_FORMAT)
      }
    }

  fun decodeBase64Bitmap(base64: String): Bitmap? {
    return try {
      val bytes = Base64.decode(base64, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
      null
    }
  }

  suspend fun saveBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    displayName: String = "ZYNEX_${System.currentTimeMillis()}.png",
  ): Uri? = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
      put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
      put(MediaStore.Images.Media.MIME_TYPE, "image/png")
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ZYNEX AI")
        put(MediaStore.Images.Media.IS_PENDING, 1)
      }
    }
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
    try {
      resolver.openOutputStream(uri)?.use { out ->
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
          throw IOException("Failed to compress bitmap")
        }
      } ?: throw IOException("Failed to open output stream")

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val doneValues = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
        resolver.update(uri, doneValues, null, null)
      }
      uri
    } catch (_: Exception) {
      resolver.delete(uri, null, null)
      null
    }
  }

  private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
    var inSampleSize = 1
    if (height > reqHeight || width > reqWidth) {
      val halfHeight = height / 2
      val halfWidth = width / 2
      while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
        inSampleSize *= 2
      }
    }
    return inSampleSize
  }
}
