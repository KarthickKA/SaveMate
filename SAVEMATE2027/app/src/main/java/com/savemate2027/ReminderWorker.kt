package com.savemate2027

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Builds the "savings due today" reminder.
 *
 * A deposit is due for each enabled challenge whose current period has not been
 * recorded yet, using the same day/week/month math as the Challenges screen.
 * If nothing is due, any existing reminder notification is dismissed.
 */
object ReminderManager {
    const val CHANNEL_ID = "savemate_reminders"
    const val NOTIFICATION_ID = 20270101

    data class Due(val shortName: String, val amount: Int)

    fun dueToday(context: Context): List<Due> {
        val store = SavingsStore(context)
        return try {
            val now = LocalDate.now()
            val dayOfYear = when {
                now.year < CHALLENGE_YEAR -> 1
                now.year > CHALLENGE_YEAR -> 365
                else -> now.dayOfYear.coerceIn(1, 365)
            }
            val week = ((dayOfYear + 6) / 7).coerceAtMost(52)
            val month = when {
                now.year < CHALLENGE_YEAR -> 1
                now.year > CHALLENGE_YEAR -> 12
                else -> now.monthValue
            }
            val due = mutableListOf<Due>()
            if (store.isEnabled("daily") && !store.hasKey("daily", dayOfYear.toString())) {
                due += Due("Daily", dayOfYear)
            }
            if (store.isEnabled("weekly") && !store.hasKey("weekly", week.toString())) {
                due += Due("Weekly", week * 10)
            }
            if (store.isEnabled("monthly") && !store.hasKey("monthly", month.toString())) {
                due += Due("Monthly", month * 100)
            }
            due
        } finally {
            store.close()
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Savings reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Daily reminder for savings due today" }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun checkAndNotify(context: Context) {
        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        val due = dueToday(context)

        if (due.isEmpty()) {
            // Everything for the current period is saved (or no challenge is active):
            // clear a previous reminder instead of leaving a stale one.
            manager.cancel(NOTIFICATION_ID)
            return
        }

        val totalToday = due.sumOf { it.amount }
        val detail = due.joinToString(", ") { "${it.shortName} ₹${it.amount}" }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (due.size == 1) {
            "SAVEMATE 2027 · Save ₹${due[0].amount} today"
        } else {
            "SAVEMATE 2027 · ${due.size} savings due today"
        }
        val text = "$detail — tap to record."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$text\nTotal to save today: ₹$totalToday")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        if (manager.areNotificationsEnabled()) {
            manager.notify(NOTIFICATION_ID, notification)
        }
    }
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            ReminderManager.checkAndNotify(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}

object ReminderScheduler {
    private const val UNIQUE_WORK = "savemate_daily_reminder"

    /** Enqueues the once-a-day conditional check; WorkManager survives reboots. */
    fun scheduleDaily(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
