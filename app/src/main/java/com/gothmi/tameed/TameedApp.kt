package com.gothmi.tameed

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.gothmi.tameed.data.Api
import com.gothmi.tameed.data.Repo
import com.gothmi.tameed.work.RepliesWorker
import java.util.concurrent.TimeUnit

class TameedApp : Application() {

    lateinit var repo: Repo
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        repo = Repo(Api(this, BuildConfig.SITE_URL))
        createChannel()
        scheduleReplies()
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val ch = NotificationChannel(RepliesWorker.CHANNEL, getString(R.string.channel_replies),
            NotificationManager.IMPORTANCE_DEFAULT)
        nm.createNotificationChannel(ch)
    }

    fun scheduleReplies() {
        val req = PeriodicWorkRequestBuilder<RepliesWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork("replies", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    companion object {
        lateinit var instance: TameedApp
            private set
    }
}
