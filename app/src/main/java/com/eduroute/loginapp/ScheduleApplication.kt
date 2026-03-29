package com.eduroute.loginapp

import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import com.eduroute.loginapp.data.ScheduleDatabase
import java.util.concurrent.TimeUnit

class ScheduleApplication : Application() {
    val database: ScheduleDatabase by lazy { ScheduleDatabase.getDatabase(this) }

    override fun onCreate() {
        super.onCreate()
        setupBackgroundCheck()
        startScheduleService()
    }

    private fun setupBackgroundCheck() {
        val workRequest = PeriodicWorkRequest.Builder(
            ScheduleCheckWorker::class.java,
            30, TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "ScheduleBackgroundCheck",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }

    private fun startScheduleService() {
        val serviceIntent = Intent(this, ScheduleForegroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }
}
