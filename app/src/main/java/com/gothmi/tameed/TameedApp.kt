package com.gothmi.tameed

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.gothmi.tameed.work.RepliesWorker
import java.util.concurrent.TimeUnit

class TameedApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm?.createNotificationChannel(
            NotificationChannel(RepliesWorker.CHANNEL, getString(R.string.channel_replies),
                NotificationManager.IMPORTANCE_DEFAULT)
        )
        val req = PeriodicWorkRequestBuilder<RepliesWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork("replies", ExistingPeriodicWorkPolicy.UPDATE, req)
    }
}
