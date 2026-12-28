package com.example.lab3_ui

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.util.Locale

class SyncWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val repository = WorkoutRepository.getInstance(context)
            val syncResult = repository.performSync()

            NotificationHelper.showSyncNotification(
                context,
                "Garmin Sync Complete",
                "Synced steps: ${String.format(Locale.getDefault(), "%,d", syncResult.steps)}. New activity imported!"
            )

            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure()
        }
    }
}
