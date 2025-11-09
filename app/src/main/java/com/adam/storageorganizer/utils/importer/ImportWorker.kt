package com.adam.storageorganizer.utils.importer

import android.content.Context
import android.net.Uri
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.adam.storageorganizer.R
import com.adam.storageorganizer.data.BulkUpsertRow
import com.adam.storageorganizer.data.CHUNK_SIZE
import com.adam.storageorganizer.data.GamesRepository

class ImportWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        ensureChannel()
        setForeground(createForegroundInfo("Importing…"))

        val uriStr = inputData.getString(KEY_URI) ?: return Result.failure()
        val uri = Uri.parse(uriStr)

        val rows = applicationContext.contentResolver.openInputStream(uri).use { stream ->
            if (stream == null) return Result.failure()
            CsvReader.parse(stream)
        }

        if (rows.isEmpty()) return Result.success(workDataOf(KEY_IMPORTED to 0))

        val repo = GamesRepository() // All Firestore access is inside this class
        var processed = 0

        // map CSV rows -> repository DTO
        val payload = rows.map { r ->
            BulkUpsertRow(
                name = r.name,
                status = r.status,
            )
        }

        for (chunk in payload.chunked(CHUNK_SIZE)) {
            processed += repo.upsertBatch(chunk)
            setProgress(workDataOf(KEY_IMPORTED to processed))
            setForeground(
                createForegroundInfo(
                    applicationContext.getString(
                        R.string.import_notification_running_with_count,
                        processed
                    )
                )
            )
        }

        return Result.success(workDataOf(KEY_IMPORTED to processed))
    }

    // --- notifications (local-only, no DB) ---
    private fun ensureChannel() {
        val nm = NotificationManagerCompat.from(applicationContext)
        val id = CHANNEL_ID
        if (nm.getNotificationChannel(id) == null) {
            val ch = NotificationChannelCompat.Builder(id, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(applicationContext.getString(R.string.import_channel_name))
                .build()
            nm.createNotificationChannel(ch)
        }
    }

    private fun createForegroundInfo(text: String): ForegroundInfo {
        val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification) // ensure you have this asset
            .setContentTitle(applicationContext.getString(R.string.import_notification_title))
            .setContentText(text)
            .setOngoing(true)
            .build()
        return ForegroundInfo(NOTIF_ID, notif)
    }

    companion object {
        const val KEY_URI = "uri"
        const val KEY_IMPORTED = "imported"
        private const val CHANNEL_ID = "import_channel"
        private const val NOTIF_ID = 1001
    }
}