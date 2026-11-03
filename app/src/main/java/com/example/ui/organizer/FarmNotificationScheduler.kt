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
import android.content.BroadcastReceiver.PendingResult
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.SmartKrushiApp
import com.example.data.model.organizer.FarmActivityReminder
import com.example.data.model.organizer.GiveTakeRecord
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

object FarmNotificationScheduler {
    private const val CHANNEL_ID = "farm_activity_reminders"
    private const val EXTRA_ID = "reminder_id"
    private const val EXTRA_TITLE = "reminder_title"
    private const val EXTRA_BODY = "reminder_body"

    fun schedule(context: Context, id: String, title: String, body: String, atMillis: Long) {
        if (id.isBlank() || atMillis <= System.currentTimeMillis()) return
        createChannel(context)
        val intent = Intent(context, FarmReminderReceiver::class.java).apply {
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        val requestCode = id.hashCode()
        val pending = PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
    }

    fun cancel(context: Context, id: String) {
        if (id.isBlank()) return
        val intent = Intent(context, FarmReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) ?: return
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending.cancel()
    }

    internal fun show(context: Context, id: String, title: String, body: String) {
        createChannel(context)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.example.R.drawable.ic_launcher_foreground)
            .setContentTitle(title.ifBlank { "Farm activity reminder" })
            .setContentText(body.ifBlank { "An activity is due today." })
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(id.hashCode(), notification)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Farm reminders", NotificationManager.IMPORTANCE_DEFAULT))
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
                val db = SmartKrushiApp.getFirestoreInstance(context)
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
                        FarmNotificationScheduler.schedule(context, "give_${record.id}", "Return ${record.item}", record.personName, record.expectedReturnAtMillis)
                    }
            } catch (_: Exception) {
                // Firestore listeners restore pending alarms when the signed-in user next opens the app.
            } finally {
                pending.finish()
            }
        }
    }
}
