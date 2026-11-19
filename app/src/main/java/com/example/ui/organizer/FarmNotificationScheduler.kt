package com.example.ui.organizer

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.SmartKrushiApp
import com.example.data.model.organizer.FarmActivityReminder
import com.example.data.model.organizer.GiveTakeRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

object FarmNotificationScheduler {
    private const val TAG = "FarmNotificationSched"
    private const val CHANNEL_ID = "farm_activity_reminders"
    private const val EXTRA_ID = "reminder_id"
    private const val EXTRA_TITLE = "reminder_title"
    private const val EXTRA_BODY = "reminder_body"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Farm reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Scheduled crop activities and farm reminders"
                }
                manager.createNotificationChannel(channel)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to create notification channel: ${e.message}")
            }
        }
    }

    fun schedule(context: Context, id: String, title: String, body: String, atMillis: Long) {
        if (id.isBlank() || atMillis <= System.currentTimeMillis()) return
        ensureChannel(context)
        try {
            val intent = Intent(context, FarmReminderReceiver::class.java).apply {
                putExtra(EXTRA_ID, id)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
            }
            val requestCode = id.hashCode()
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pendingIntent)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm permission denied, falling back to inexact alarm: ${e.message}")
            try {
                val intent = Intent(context, FarmReminderReceiver::class.java).apply {
                    putExtra(EXTRA_ID, id)
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_BODY, body)
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    id.hashCode(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pendingIntent)
            } catch (fallbackEx: Exception) {
                Log.w(TAG, "Unable to schedule fallback alarm: ${fallbackEx.message}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to schedule reminder alarm: ${e.message}")
        }
    }

    fun cancel(context: Context, id: String) {
        if (id.isBlank()) return
        try {
            val intent = Intent(context, FarmReminderReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                id.hashCode(),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            ) ?: return
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.cancel(pending)
            pending.cancel()
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException cancelling alarm: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "Error cancelling alarm: ${e.message}")
        }
    }

    internal fun show(context: Context, id: String, title: String, body: String) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(com.example.R.drawable.ic_launcher_foreground)
                .setContentTitle(title.ifBlank { "Farm activity reminder" })
                .setContentText(body.ifBlank { "An activity is due today." })
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(context).notify(id.hashCode(), notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification permission denied when showing reminder: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "Unable to show reminder notification: ${e.message}")
        }
    }

    internal const val KEY_ID = EXTRA_ID
    internal const val KEY_TITLE = EXTRA_TITLE
    internal const val KEY_BODY = EXTRA_BODY
}

class FarmReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        FarmNotificationScheduler.show(
            context,
            intent.getStringExtra(FarmNotificationScheduler.KEY_ID).orEmpty(),
            intent.getStringExtra(FarmNotificationScheduler.KEY_TITLE).orEmpty(),
            intent.getStringExtra(FarmNotificationScheduler.KEY_BODY).orEmpty()
        )
    }
}

class FarmReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SmartKrushiApp.ensureFirebaseInitialized(context)
                val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
                val db = Firebase.firestore
                val reminders = db.collection("users").document(uid).collection("farmReminders").get().await()
                reminders.documents.mapNotNull { doc -> doc.toObject(FarmActivityReminder::class.java)?.copy(id = doc.id) }
                    .filter { it.status == "PENDING" }
                    .forEach { reminder ->
                        val at = reminder.notifyAtMillis.takeIf { it > 0L } ?: reminder.dueAtMillis
                        FarmNotificationScheduler.schedule(context, reminder.id, reminder.title, reminder.notes, at)
                    }
                val giveTake = db.collection("users").document(uid).collection("giveTakeRecords").get().await()
                giveTake.documents.mapNotNull { doc -> doc.toObject(GiveTakeRecord::class.java)?.copy(id = doc.id) }
                    .filter { it.status == "PENDING" }
                    .forEach { record ->
                        FarmNotificationScheduler.schedule(
                            context,
                            "give_${record.id}",
                            "Return ${record.item}",
                            record.personName,
                            record.expectedReturnAtMillis
                        )
                    }
            } catch (_: Exception) {
                // Firestore listeners restore pending alarms when the signed-in user next opens the app.
            } finally {
                pending.finish()
            }
        }
    }
}
