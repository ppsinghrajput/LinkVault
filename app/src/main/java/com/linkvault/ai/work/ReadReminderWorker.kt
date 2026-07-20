package com.linkvault.ai.work

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.linkvault.ai.LinkVaultApp
import com.linkvault.ai.MainActivity
import com.linkvault.ai.R
import com.linkvault.ai.data.local.BookmarkDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/** Daily check: "You saved this article 30 days ago. Want to read it again?" */
@HiltWorker
class ReadReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val bookmarkDao: BookmarkDao
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val now = System.currentTimeMillis()
        val from = now - TimeUnit.DAYS.toMillis(31)
        val to = now - TimeUnit.DAYS.toMillis(29)
        val candidate = bookmarkDao.reminderCandidate(from, to) ?: return Result.success()

        val manager = NotificationManagerCompat.from(applicationContext)
        if (!manager.areNotificationsEnabled()) return Result.success()

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_BOOKMARK_ID, candidate.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            applicationContext, candidate.id.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, LinkVaultApp.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Time to revisit?")
            .setContentText("You saved \"${candidate.title}\" 30 days ago. Want to read it again?")
            .setStyle(NotificationCompat.BigTextStyle())
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(candidate.id.toInt(), notification)
        } catch (e: SecurityException) {
            // Notification permission revoked; ignore.
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "read_reminder"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReadReminderWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
