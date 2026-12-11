package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import com.example.data.local.DurvaDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class LocalStorageStats(
    val dbKb: Long,
    val thumbsKb: Long,
    val exportCacheKb: Long
) {
    val totalKb: Long get() = dbKb + thumbsKb + exportCacheKb
}

/**
 * Standardized low-storage optimizer:
 * 1. Compresses farmer photos into <= 256px WebP thumbnails (~10-18 KB instead of 4-10 MB).
 * 2. Purges stale PDF export cache and unused thumbnails automatically.
 * 3. Runs SQLite WAL checkpoint + PRAGMA optimize so local DB stays compact and superfast.
 */
object StorageOptimizer {
    private const val MAX_THUMB_PX = 256
    private const val EXPORT_TTL_MS = 12 * 60 * 60 * 1000L

    suspend fun compressPhotoToCompactWebp(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                appCtx.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val rawW = bounds.outWidth
                val rawH = bounds.outHeight
                if (rawW <= 0 || rawH <= 0) return@runCatching null

                var sampleSize = 1
                while (rawW / sampleSize > MAX_THUMB_PX * 2 || rawH / sampleSize > MAX_THUMB_PX * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val decoded = appCtx.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@runCatching null

                val scale = minOf(
                    MAX_THUMB_PX.toFloat() / decoded.width.coerceAtLeast(1),
                    MAX_THUMB_PX.toFloat() / decoded.height.coerceAtLeast(1),
                    1f
                )
                val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                val finalBmp = if (scale < 1f) {
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it != decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                val thumbsDir = File(appCtx.filesDir, "farmer_thumbs").apply { mkdirs() }
                val outFile = File(thumbsDir, "f_${UUID.randomUUID().toString().replace("-", "").take(12)}.webp")
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                FileOutputStream(outFile).use { out ->
                    finalBmp.compress(format, 74, out)
                }
                finalBmp.recycle()
                Uri.fromFile(outFile).toString()
            }.getOrNull()
        }

    suspend fun runStartupMaintenance(context: Context, db: DurvaDatabase) =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                val now = System.currentTimeMillis()

                // 1. Prune stale PDF export files
                val exportDir = File(appCtx.cacheDir, "exports")
                if (exportDir.exists()) {
                    exportDir.listFiles()?.forEach { file ->
                        if (now - file.lastModified() > EXPORT_TTL_MS) {
                            file.delete()
                        }
                    }
                }

                // 2. Prune orphaned thumbnail files no longer linked to any farmer
                val activeThumbFiles = db.farmerDao().getAllLocalPhotoUris()
                    .mapNotNull { runCatching { Uri.parse(it).path }.getOrNull() }
                    .toSet()
                val thumbsDir = File(appCtx.filesDir, "farmer_thumbs")
                if (thumbsDir.exists()) {
                    thumbsDir.listFiles()?.forEach { file ->
                        if (file.absolutePath !in activeThumbFiles && (now - file.lastModified() > 60_000L)) {
                            file.delete()
                        }
                    }
                }

                // 3. Compact SQLite WAL & update query planner statistics
                val sqlite = db.openHelper.writableDatabase
                sqlite.query("PRAGMA wal_checkpoint(TRUNCATE)").close()
                sqlite.execSQL("PRAGMA optimize")
            }
        }

    suspend fun measureStats(context: Context): LocalStorageStats = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val dbBytes = listOf(
            appCtx.getDatabasePath("ps_durva_kavach_offline.db"),
            appCtx.getDatabasePath("ps_durva_kavach_offline.db-wal"),
            appCtx.getDatabasePath("ps_durva_kavach_offline.db-shm")
        ).sumOf { if (it.exists()) it.length() else 0L }

        val thumbsBytes = folderBytes(File(appCtx.filesDir, "farmer_thumbs"))
        val exportsBytes = folderBytes(File(appCtx.cacheDir, "exports"))

        LocalStorageStats(
            dbKb = (dbBytes / 1024L),
            thumbsKb = (thumbsBytes / 1024L),
            exportCacheKb = (exportsBytes / 1024L)
        )
    }

    private fun folderBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }
}
