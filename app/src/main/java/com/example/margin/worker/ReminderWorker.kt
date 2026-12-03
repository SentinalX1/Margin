package com.example.margin.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.margin.BuildConfig
import com.example.margin.MainActivity
import com.example.margin.MarginApplication
import com.example.margin.R
import java.io.File
import com.example.margin.data.local.entity.ReminderEntity
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.ReminderStatus
import com.example.margin.domain.model.ReminderType
import com.example.margin.domain.model.RepaymentDirection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_REMINDERS = "margin_reminders"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Payment & Repayment Reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Notifications for upcoming bills and expected repayments in Margin."
        }
        manager.createNotificationChannel(channel)
    }

    fun hasPostNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}

class ReminderScheduler(private val context: Context) {
    private val workManager = WorkManager.getInstance(context)

    fun schedule(reminder: ReminderEntity) {
        val workName = workNameFor(reminder.id)
        if (reminder.status != ReminderStatus.ACTIVE) {
            workManager.cancelUniqueWork(workName)
            return
        }

        val notifyTime = reminder.notificationTime ?: LocalTime.of(9, 0)
        val triggerDateTime = LocalDateTime.of(reminder.dueDate, notifyTime)
        val now = LocalDateTime.now()
        val delayMs = Duration.between(now, triggerDateTime).toMillis().coerceAtLeast(0L)

        // Avoid firing stale overdue notifications from weeks ago if user just added past reminder;
        // only notify if due today or in the future (or within the same day).
        if (reminder.dueDate.isBefore(now.toLocalDate())) {
            workManager.cancelUniqueWork(workName)
            return
        }

        val input = Data.Builder()
            .putLong(ReminderWorker.KEY_REMINDER_ID, reminder.id)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .build()

        workManager.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(reminderId: Long) {
        workManager.cancelUniqueWork(workNameFor(reminderId))
    }

    private fun workNameFor(id: Long) = "margin_reminder_$id"
}

class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val reminderId = inputData.getLong(KEY_REMINDER_ID, -1L)
        if (reminderId <= 0L) return Result.success()

        val app = applicationContext as? MarginApplication ?: return Result.success()
        val prefs = app.container.preferencesRepository.preferencesFlow.first()
        if (!prefs.notificationsEnabled) return Result.success()
        if (!NotificationHelper.hasPostNotificationPermission(applicationContext)) return Result.success()

        val reminder = app.container.reminderRepository.getById(reminderId) ?: return Result.success()
        if (reminder.status != ReminderStatus.ACTIVE) return Result.success()

        NotificationHelper.ensureChannels(applicationContext)

        val formattedAmount = MoneyFormatter.format(reminder.amountMinor, prefs.currencyCode)
        val subtitle = when {
            reminder.type == ReminderType.REPAYMENT && reminder.repaymentDirection == RepaymentDirection.OWED_TO_ME ->
                "Expected repayment · $formattedAmount"
            reminder.type == ReminderType.REPAYMENT ->
                "Repayment due · $formattedAmount"
            else ->
                "Payment due · $formattedAmount"
        }

        val tapIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            reminder.id.toInt(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, NotificationHelper.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(reminder.title)
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(reminder.id.toInt(), notification)
        return Result.success()
    }

    companion object {
        const val KEY_REMINDER_ID = "reminder_id"
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val app = context.applicationContext as? MarginApplication ?: return
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    app.container.reminderRepository.rescheduleAllActive()
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

class PackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        // Clean up cached update APKs after successful update
        File(context.cacheDir, "updates").deleteRecursively()

        if (!NotificationHelper.hasPostNotificationPermission(context)) return
        NotificationHelper.ensureChannels(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            9999,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, NotificationHelper.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Margin updated")
            .setContentText("Updated to v${BuildConfig.VERSION_NAME}. Tap to open.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(9999, notification)
    }
}
