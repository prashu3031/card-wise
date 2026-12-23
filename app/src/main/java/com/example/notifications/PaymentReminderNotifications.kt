package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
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
import com.example.MainActivity
import com.example.R
import com.example.domain.CardWiseEngine
import com.example.domain.CountryCurrencyCatalog
import com.example.domain.GlobalCurrencyFormatter
import com.example.domain.PaymentPreferencesAndAuditStore
import com.example.model.CreditCard
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val TAG = "CardWiseNotify"
private const val PREFS_NAME = "cardwise_payment_alarms"
private const val KEY_ALARMS_JSON = "alarms_json"
private const val KEY_HAS_PROMPTED_PERMISSION = "has_prompted_post_notifications"

const val PAYMENT_REMINDER_CHANNEL_ID = "cardwise_payment_reminders"
const val EXTRA_OPEN_DESTINATION = "extra_open_destination"
const val DESTINATION_BILLS = "BILLS"

private const val EXTRA_TITLE = "extra_reminder_title"
private const val EXTRA_BODY = "extra_reminder_body"
private const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

data class AlarmScheduleSummary(
    val scheduledCount: Int = 0,
    val nextReminderLabel: String? = null
)

private data class ScheduledAlarmEntry(
    val requestCode: Int,
    val triggerMillis: Long,
    val title: String,
    val body: String,
    val cardId: String,
    val cardLabel: String
)

object PaymentReminderScheduler {

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasPromptedPermissionOnce(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_HAS_PROMPTED_PERMISSION, false)
    }

    fun markPermissionPrompted(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAS_PROMPTED_PERMISSION, true)
            .apply()
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(PAYMENT_REMINDER_CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    PAYMENT_REMINDER_CHANNEL_ID,
                    context.getString(R.string.notification_channel_payments_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_payments_desc)
                    enableVibration(true)
                    enableLights(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun parseReminderDays(reminderDaysCsv: String): List<Int> {
        val parsed = reminderDaysCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..30 }
            .distinct()
            .sortedDescending()
        return parsed.ifEmpty { listOf(7, 3, 1, 0) }
    }

    fun reschedulePaymentAlarms(
        context: Context,
        cards: List<CreditCard>,
        reminderDaysCsv: String,
        timeZoneId: String = "AUTO",
        dateFormatPreference: String = "AUTO",
        countryCode: String = "US"
    ): AlarmScheduleSummary {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return AlarmScheduleSummary()

        // Cancel previously stored alarms before arming the fresh schedule
        cancelStoredAlarms(context, alarmManager)

        val reminderOffsets = parseReminderDays(reminderDaysCsv)
        val disabledCardIds = PaymentPreferencesAndAuditStore.getDisabledReminderCardIds(context)
        val customAlertDates = PaymentPreferencesAndAuditStore.getCustomAlertDates(context)
        val (reminderHour, reminderMinute) = PaymentPreferencesAndAuditStore.getReminderTime(context)
        val targetTz = if (timeZoneId.isBlank() || timeZoneId == "AUTO") TimeZone.getDefault() else TimeZone.getTimeZone(timeZoneId)
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = targetTz
        }
        val nowMillis = System.currentTimeMillis()
        val entries = mutableListOf<ScheduledAlarmEntry>()
        val usedRequestCodes = mutableSetOf<Int>()

        cards.filter { card ->
            val hasCustomDate = !customAlertDates[card.id].isNullOrBlank()
            card.activeTracking &&
                card.id !in disabledCardIds &&
                (hasCustomDate || (!card.paymentStatus.equals("PAID", ignoreCase = true) && card.paymentDueDate.isNotBlank()))
        }.forEach { card ->
            val cardLabel = "${card.bankName} ${card.cardName}".trim()
            val digits = card.lastFourDigits.ifBlank { "Card" }
            val cardCountry = card.countryCode.ifBlank { countryCode }
            val balStr = GlobalCurrencyFormatter.format(card.statementBalance, card.currency, "AUTO", cardCountry)
            val minStr = GlobalCurrencyFormatter.format(card.minimumPaymentDue, card.currency, "AUTO", cardCountry)

            val customAlertIso = customAlertDates[card.id]?.trim()
            if (!customAlertIso.isNullOrBlank()) {
                val customParsed = try {
                    isoFormat.parse(customAlertIso)
                } catch (_: Exception) {
                    null
                } ?: return@forEach

                val triggerCal = Calendar.getInstance(targetTz).apply {
                    time = customParsed
                    set(Calendar.HOUR_OF_DAY, reminderHour)
                    set(Calendar.MINUTE, reminderMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val triggerMillis = triggerCal.timeInMillis
                if (triggerMillis <= nowMillis) return@forEach

                var reqCode = ("${card.id}|custom|$customAlertIso".hashCode() and 0x7FFFFFFF)
                if (reqCode == 0) reqCode = 1001
                while (!usedRequestCodes.add(reqCode)) {
                    reqCode = (reqCode + 1) and 0x7FFFFFFF
                }

                val dueNote = if (card.paymentDueDate.isNotBlank()) {
                    val fmtDue = CountryCurrencyCatalog.formatDateForUser(card.paymentDueDate, dateFormatPreference, cardCountry)
                    " Due date: $fmtDue."
                } else ""
                val entry = ScheduledAlarmEntry(
                    requestCode = reqCode,
                    triggerMillis = triggerMillis,
                    title = "Payment Alert: $cardLabel",
                    body = "Statement $balStr (min $minStr) for •••• $digits.$dueNote",
                    cardId = card.id,
                    cardLabel = cardLabel
                )
                armAlarm(context, alarmManager, entry)
                entries.add(entry)
                return@forEach
            }

            val dueDateParsed = try {
                isoFormat.parse(card.paymentDueDate.trim())
            } catch (_: Exception) {
                null
            } ?: return@forEach

            reminderOffsets.forEach { daysBefore ->
                val triggerCal = Calendar.getInstance(targetTz).apply {
                    time = dueDateParsed
                    add(Calendar.DAY_OF_YEAR, -daysBefore)
                    set(Calendar.HOUR_OF_DAY, reminderHour)
                    set(Calendar.MINUTE, reminderMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val triggerMillis = triggerCal.timeInMillis
                if (triggerMillis <= nowMillis) return@forEach

                var reqCode = ("${card.id}|${card.paymentDueDate}|$daysBefore".hashCode() and 0x7FFFFFFF)
                if (reqCode == 0) reqCode = 1001
                while (!usedRequestCodes.add(reqCode)) {
                    reqCode = (reqCode + 1) and 0x7FFFFFFF
                }

                val title = when (daysBefore) {
                    0 -> "Payment Due Today: $cardLabel"
                    1 -> "Due Tomorrow: $cardLabel"
                    else -> "Due in $daysBefore days: $cardLabel"
                }
                val formattedDue = CountryCurrencyCatalog.formatDateForUser(card.paymentDueDate, dateFormatPreference, cardCountry)
                val body = "Statement $balStr (min $minStr) for •••• $digits is due on $formattedDue."

                val entry = ScheduledAlarmEntry(
                    requestCode = reqCode,
                    triggerMillis = triggerMillis,
                    title = title,
                    body = body,
                    cardId = card.id,
                    cardLabel = cardLabel
                )
                armAlarm(context, alarmManager, entry)
                entries.add(entry)
            }
        }

        saveStoredAlarms(context, entries)
        return buildSummary(entries)
    }

    fun restoreAlarmsAfterBoot(context: Context) {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val nowMillis = System.currentTimeMillis()
        val futureEntries = loadStoredAlarms(context).filter { it.triggerMillis > nowMillis }
        futureEntries.forEach { armAlarm(context, alarmManager, it) }
        saveStoredAlarms(context, futureEntries)
    }

    fun clearAllPaymentAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        if (alarmManager != null) {
            cancelStoredAlarms(context, alarmManager)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ALARMS_JSON)
            .apply()
    }

    fun getCurrentSummary(context: Context): AlarmScheduleSummary {
        val nowMillis = System.currentTimeMillis()
        val future = loadStoredAlarms(context).filter { it.triggerMillis > nowMillis }
        return buildSummary(future)
    }

    @SuppressLint("MissingPermission")
    fun sendPaymentNotificationNow(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ): Boolean {
        ensureNotificationChannel(context)
        if (!hasNotificationPermission(context)) return false

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_DESTINATION, DESTINATION_BILLS)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, PAYMENT_REMINDER_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (se: SecurityException) {
            Log.w(TAG, "Notification permission rejected at notify time", se)
            false
        }
    }

    private fun armAlarm(
        context: Context,
        alarmManager: AlarmManager,
        entry: ScheduledAlarmEntry
    ) {
        val intent = Intent(context, PaymentReminderReceiver::class.java).apply {
            putExtra(EXTRA_NOTIFICATION_ID, entry.requestCode)
            putExtra(EXTRA_TITLE, entry.title)
            putExtra(EXTRA_BODY, entry.body)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            entry.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, entry.triggerMillis, pendingIntent)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, entry.triggerMillis, pendingIntent)
        }
    }

    private fun cancelStoredAlarms(context: Context, alarmManager: AlarmManager) {
        loadStoredAlarms(context).forEach { entry ->
            val intent = Intent(context, PaymentReminderReceiver::class.java)
            val existing = PendingIntent.getBroadcast(
                context,
                entry.requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (existing != null) {
                alarmManager.cancel(existing)
                existing.cancel()
            }
        }
    }

    private fun loadStoredAlarms(context: Context): List<ScheduledAlarmEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ALARMS_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                ScheduledAlarmEntry(
                    requestCode = obj.optInt("requestCode"),
                    triggerMillis = obj.optLong("triggerMillis"),
                    title = obj.optString("title"),
                    body = obj.optString("body"),
                    cardId = obj.optString("cardId"),
                    cardLabel = obj.optString("cardLabel")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveStoredAlarms(context: Context, entries: List<ScheduledAlarmEntry>) {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("requestCode", entry.requestCode)
                    put("triggerMillis", entry.triggerMillis)
                    put("title", entry.title)
                    put("body", entry.body)
                    put("cardId", entry.cardId)
                    put("cardLabel", entry.cardLabel)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ALARMS_JSON, arr.toString())
            .apply()
    }

    private fun buildSummary(entries: List<ScheduledAlarmEntry>): AlarmScheduleSummary {
        if (entries.isEmpty()) return AlarmScheduleSummary(scheduledCount = 0, nextReminderLabel = null)
        val earliest = entries.minByOrNull { it.triggerMillis } ?: return AlarmScheduleSummary(entries.size, null)
        val fmt = SimpleDateFormat("MMM d 'at' h:mm a", Locale.US)
        val dateText = fmt.format(Date(earliest.triggerMillis))
        return AlarmScheduleSummary(
            scheduledCount = entries.size,
            nextReminderLabel = "$dateText • ${earliest.cardLabel}"
        )
    }
}

class PaymentReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, (System.currentTimeMillis() and 0x7FFFFFFF).toInt())
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Credit Card Payment Reminder"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "You have an upcoming credit card due date in CardWise."
        PaymentReminderScheduler.sendPaymentNotificationNow(context, id, title, body)
    }
}

class PaymentReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            PaymentReminderScheduler.restoreAlarmsAfterBoot(context)
        }
    }
}
