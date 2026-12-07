package com.extracal.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/** Journal photos: copied into the app's private folder, shrunk to ~1600px so a year of pics stays small. */
object Photos {
    private fun dir(ctx: Context) = File(ctx.filesDir, "photos").apply { mkdirs() }

    /** Temporary file the camera app writes into. */
    fun cameraTarget(ctx: Context, keep: Boolean = false): Pair<File, Uri> {
        val f = File(dir(ctx), "camera_tmp.jpg")
        if (!keep && f.exists()) f.delete()
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        return f to uri
    }

    /** Copies a picture (camera or gallery) into a new journal photo. Returns its path, or null if it couldn't be read. */
    fun import(ctx: Context, uri: Uri, tag: String): String? = try {
        val cr = ctx.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1600) sample *= 2
        val bmp = cr.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: throw IllegalStateException("decode failed")
        val rotation = cr.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        val upright = if (rotation == 0f) bmp else
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(rotation) }, true)
        val out = File(dir(ctx), "${LocalDate.now()}_${tag}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(out).use { upright.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        out.absolutePath
    } catch (e: Exception) {
        null
    }

    /** Small bitmap for thumbnails and the journal. */
    fun load(path: String, maxPx: Int): Bitmap? = try {
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, b)
        var sample = 1
        while (maxOf(b.outWidth, b.outHeight) / (sample * 2) >= maxPx) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    } catch (e: Exception) {
        null
    }
}
