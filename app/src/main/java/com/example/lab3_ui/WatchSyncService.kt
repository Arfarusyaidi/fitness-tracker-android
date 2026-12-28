package com.example.lab3_ui

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

class WatchSyncService : Service() {

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        serviceScope.launch {
            try {
                val repository = WorkoutRepository.getInstance(applicationContext)
                val syncResult = repository.performSync()

                NotificationHelper.showSyncNotification(
                    applicationContext,
                    "Garmin Sync Complete",
                    "New activity imported! Total Steps: ${String.format(Locale.getDefault(), "%,d", syncResult.steps)}"
                )
            } finally {
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }

    companion object {
        fun startSync(context: Context) {
            val intent = Intent(context, WatchSyncService::class.java)
            context.startService(intent)
        }
    }
}
