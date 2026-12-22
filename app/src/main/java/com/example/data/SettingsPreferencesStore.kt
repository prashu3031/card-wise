package com.example.data

import android.content.Context

data class LocalSettingsPreferences(
    val paymentRemindersEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val mutedReminderCardIds: Set<String> = emptySet(),
    val largeTxAlertsEnabled: Boolean = true,
    val unusualSpendAlertsEnabled: Boolean = true,
    val duplicateAlertsEnabled: Boolean = true,
    val importNotificationsEnabled: Boolean = true,
    val rewardExpirationAlertsEnabled: Boolean = true,
    val welcomeBonusAlertsEnabled: Boolean = true,
    val rotatingCategoryAlertsEnabled: Boolean = true,
    val lastBackupTimestamp: String = ""
)

object SettingsPreferencesStore {
    private const val PREFS = "cardwise_settings_prefs"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): LocalSettingsPreferences {
        val p = prefs(context)
        return LocalSettingsPreferences(
            paymentRemindersEnabled = p.getBoolean("payment_reminders_enabled", true),
            reminderHour = p.getInt("reminder_hour", 9),
            reminderMinute = p.getInt("reminder_minute", 0),
            mutedReminderCardIds = p.getStringSet("muted_reminder_cards", emptySet())?.toSet() ?: emptySet(),
            largeTxAlertsEnabled = p.getBoolean("large_tx_alerts", true),
            unusualSpendAlertsEnabled = p.getBoolean("unusual_spend_alerts", true),
            duplicateAlertsEnabled = p.getBoolean("duplicate_alerts", true),
            importNotificationsEnabled = p.getBoolean("import_notifications", true),
            rewardExpirationAlertsEnabled = p.getBoolean("reward_exp_alerts", true),
            welcomeBonusAlertsEnabled = p.getBoolean("welcome_bonus_alerts", true),
            rotatingCategoryAlertsEnabled = p.getBoolean("rotating_cat_alerts", true),
            lastBackupTimestamp = p.getString("last_backup_ts", "").orEmpty()
        )
    }

    fun update(context: Context, transform: (LocalSettingsPreferences) -> LocalSettingsPreferences): LocalSettingsPreferences {
        val updated = transform(load(context))
        prefs(context).edit()
            .putBoolean("payment_reminders_enabled", updated.paymentRemindersEnabled)
            .putInt("reminder_hour", updated.reminderHour)
            .putInt("reminder_minute", updated.reminderMinute)
            .putStringSet("muted_reminder_cards", updated.mutedReminderCardIds)
            .putBoolean("large_tx_alerts", updated.largeTxAlertsEnabled)
            .putBoolean("unusual_spend_alerts", updated.unusualSpendAlertsEnabled)
            .putBoolean("duplicate_alerts", updated.duplicateAlertsEnabled)
            .putBoolean("import_notifications", updated.importNotificationsEnabled)
            .putBoolean("reward_exp_alerts", updated.rewardExpirationAlertsEnabled)
            .putBoolean("welcome_bonus_alerts", updated.welcomeBonusAlertsEnabled)
            .putBoolean("rotating_cat_alerts", updated.rotatingCategoryAlertsEnabled)
            .putString("last_backup_ts", updated.lastBackupTimestamp)
            .apply()
        return updated
    }
}
