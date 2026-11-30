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
import com.gothmi.tameed.Net
import com.gothmi.tameed.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * كل ربع ساعة تقريبا: هل وصلت ردود موردين جديدة؟ إن وصلت يظهر إشعار على الجوال.
 * يعمل والتطبيق مغلق، بجلسة المستخدم نفسها (كعكة الموقع في التطبيق).
 */
class RepliesWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (!Net.hasSession()) return@withContext Result.success()
        val p = Net.pulse() ?: return@withContext Result.success()
        notifyIfNew(applicationContext, p.first, p.second)
        Result.success()
    }

    companion object {
        const val CHANNEL = "replies"
        const val EXTRA_OPEN = "open"
        private const val PREFS = "tameed_replies"

        fun notifyIfNew(ctx: Context, count: Int, last: String) {
            val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val primed = prefs.getBoolean("primed", false)
            val seenLast = prefs.getString("last", "") ?: ""
            prefs.edit().putString("last", last).putBoolean("primed", true).apply()
            // أول مرة: لا إشعار بما وصل قبل تثبيت التطبيق
            if (!primed || count <= 0 || last.isEmpty() || last == seenLast) return
            show(ctx, count)
        }

        private fun show(ctx: Context, count: Int) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val open = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN, "replies")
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
