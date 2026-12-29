package com.example.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.SchoolAutoApp
import com.example.domain.SubscriptionGuard
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SchoolAutoApp ?: return Result.success()
        val prefs = app.preferences.current()
        if (!prefs.remindersEnabled) return Result.success()
        val driverId = prefs.driverId ?: return Result.success()

        ensureChannel(applicationContext)
        val nowTime = LocalTime.now()
        val today = LocalDate.now()

        // Morning attendance window
        if (nowTime.hour == prefs.morningReminderHour) {
            postNotification(
                applicationContext,
                id = 1001,
                title = "AutoSaathi — Morning Trip",
                body = "Tap to mark today's morning attendance."
            )
        }

        // Return attendance window
        if (nowTime.hour == prefs.returnReminderHour) {
            postNotification(
                applicationContext,
                id = 1002,
                title = "AutoSaathi — Return Trip",
                body = "Tap to mark today's return attendance."
            )
        }

        // Fee due day
        if (today.dayOfMonth == prefs.feeReminderDay && nowTime.hour == 9) {
            postNotification(
                applicationContext,
                id = 1003,
                title = "AutoSaathi — Fee Due Day",
                body = "Generate this month's invoices and send reminders to parents."
            )
        }

        // Subscription expiry reminder (fires once per day whenever plan ends within 7 days, in grace, or expired)
        val sub = app.database.dao().getSubscription(driverId)
        val eval = SubscriptionGuard.evaluate(
            trialEndsAtMs = sub?.trialEndsAtMs,
            paidUntilMs = sub?.paidUntilMs,
            isBlocked = sub?.isBlocked ?: false,
            lastServerTimeMs = prefs.lastServerTimeMs,
            lastServerElapsedRealtimeMs = prefs.lastServerElapsedMs,
            currentDeviceTimeMs = System.currentTimeMillis(),
            currentElapsedRealtimeMs = SystemClock.elapsedRealtime(),
            lastOnlineCheckMs = prefs.lastOnlineCheckMs
        )
        val todayIso = today.toString()
        val shouldNotifyExpiry = (eval.expiresSoon || eval.isReadOnly) &&
            nowTime.hour in 8..20 &&
            prefs.lastExpiryReminderDate != todayIso
        if (shouldNotifyExpiry) {
            val brandLabel = prefs.customAppName.trim().ifBlank { "AutoSaathi" }
            val (title, body) = when {
                eval.isReadOnly ->
                    "$brandLabel • Plan Expired" to
                        "Your subscription expired. Renew and upload your receipt to unlock AutoSaathi."
                eval.daysRemaining <= 1L ->
                    "$brandLabel • Urgent Renewal" to
                        "Your plan ends tomorrow! Renew now and submit your receipt + UTR to avoid interruption."
                else ->
                    "$brandLabel • Plan Ending Soon" to
                        "Your plan expires in ${eval.daysRemaining} day(s). Renew early to keep writing enabled."
            }
            postNotification(
                applicationContext,
                id = 1004,
                title = title,
                body = body
            )
            app.preferences.setLastExpiryReminderDate(todayIso)
        }

        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "schoolauto_reminders"
        private const val UNIQUE_NAME = "schoolauto_reminders_worker"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "AutoSaathi Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                nm.createNotificationChannel(channel)
            }
        }

        private fun postNotification(context: Context, id: Int, title: String, body: String) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_auto)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(id, notification)
        }
    }
}
