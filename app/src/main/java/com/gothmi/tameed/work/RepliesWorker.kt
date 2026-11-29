package com.gothmi.tameed.work

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.gothmi.tameed.MainActivity
import com.gothmi.tameed.R
import com.gothmi.tameed.TameedApp

/**
 * كل ربع ساعة تقريبا: هل وصلت ردود موردين جديدة؟ إن وصلت يظهر إشعار.
 * يعمل والتطبيق مغلق، بجلسة المستخدم نفسها.
 */
class RepliesWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val app = TameedApp.instance
        val repo = app.repo
        if (!repo.api.hasSession) return Result.success()
        return try {
            val p = repo.pulse()
            notifyIfNew(applicationContext, p.repliesCount, p.repliesLast)
            Result.success()
        } catch (_: Exception) {
            Result.success()
        }
    }

    companion object {
        const val CHANNEL = "replies"
        private const val PREFS = "tameed_replies"

        /** يقارن بآخر ما رآه المستخدم؛ ويظهر الإشعار إن زاد العدد أو تغير آخر وصول. */
        fun notifyIfNew(ctx: Context, count: Int, last: String) {
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val seenLast = prefs.getString("last", "") ?: ""
            val seenCount = prefs.getInt("count", 0)
            prefs.edit().putString("last", last).putInt("count", count).apply()
            if (count <= 0 || (last == seenLast && count <= seenCount)) return
            if (seenLast.isEmpty() && seenCount == 0 && !prefs.getBoolean("primed", false)) {
                // أول مرة: لا إشعار بما كان قبل تثبيت التطبيق
                prefs.edit().putBoolean("primed", true).apply()
                return
            }
            show(ctx, count)
        }

        fun markSeen(ctx: Context, count: Int, last: String) {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("last", last).putInt("count", count).putBoolean("primed", true).apply()
        }

        private fun show(ctx: Context, count: Int) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val open = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN, "replies")
            }
            val pi = PendingIntent.getActivity(ctx, 1, open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val text = if (count == 1) "وصل رد مورد ينتظر الاعتماد" else "$count ردود موردين تنتظر الاعتماد"
            val n = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle("ردود الموردين")
                .setContentText(text)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            try {
                NotificationManagerCompat.from(ctx).notify(100, n)
            } catch (_: SecurityException) {
            }
        }
    }
}
