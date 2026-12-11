package com.aha.wealth.core.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import com.aha.wealth.domain.backup.AutoBackupError
import com.aha.wealth.domain.backup.AutoBackupPeriod
import com.aha.wealth.domain.backup.AutoBackupSettings
import com.aha.wealth.domain.backup.BackupSettings
import com.aha.wealth.domain.backup.RestoreNotice
import com.aha.wealth.domain.lock.AutoLock
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.PinRecord
import com.aha.wealth.domain.reminder.ReminderSettings
import com.aha.wealth.domain.settings.ThemeMode
import com.aha.wealth.domain.settings.ThemeSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [DeviceSettings] in a private `SharedPreferences` file, separate from the database so a backup never carries it.
 * Reads go to the preferences each time and writes use `commit()`: a lockout must still hold if the process dies
 * right after a wrong PIN.
 */
@Singleton
class DeviceSettingsStore @Inject constructor(
    @ApplicationContext context: Context,
) : DeviceSettings,
    BackupSettings,
    AutoBackupSettings,
    ReminderSettings,
    ThemeSettings {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override var pin: PinRecord?
        get() {
            val hash = prefs.getString(PIN_HASH, null) ?: return null
            val salt = prefs.getString(PIN_SALT, null) ?: return null
            return PinRecord(decode(hash), decode(salt), prefs.getInt(PIN_ITERATIONS, 0))
        }
        set(value) {
            prefs
                .edit()
                .apply {
                    if (value == null) {
                        remove(PIN_HASH).remove(PIN_SALT).remove(PIN_ITERATIONS)
                    } else {
                        putString(PIN_HASH, encode(value.hash))
                        putString(PIN_SALT, encode(value.salt))
                        putInt(PIN_ITERATIONS, value.iterations)
                    }
                }.commit()
        }

    override var biometricEnabled: Boolean
        get() = prefs.getBoolean(BIOMETRIC_ENABLED, false)
        set(value) =
            prefs
                .edit()
                .putBoolean(BIOMETRIC_ENABLED, value)
                .commit()
                .let {}

    override var autoLock: AutoLock
        get() =
            prefs.getString(AUTO_LOCK, null)?.let { name -> AutoLock.entries.firstOrNull { it.name == name } }
                ?: AutoLock.ONE_MINUTE
        set(value) =
            prefs
                .edit()
                .putString(AUTO_LOCK, value.name)
                .commit()
                .let {}

    override var failedAttempts: Int
        get() = prefs.getInt(FAILED_ATTEMPTS, 0)
        set(value) =
            prefs
                .edit()
                .putInt(FAILED_ATTEMPTS, value)
                .commit()
                .let {}

    override var lockoutUntil: Long
        get() = prefs.getLong(LOCKOUT_UNTIL, 0)
        set(value) =
            prefs
                .edit()
                .putLong(LOCKOUT_UNTIL, value)
                .commit()
                .let {}

    override var lockSetupAt: Long
        get() = prefs.getLong(LOCK_SETUP_AT, 0)
        set(value) =
            prefs
                .edit()
                .putLong(LOCK_SETUP_AT, value)
                .commit()
                .let {}

    override var lockEnabled: Boolean
        get() = prefs.getBoolean(LOCK_ENABLED, true)
        set(value) =
            prefs
                .edit()
                .putBoolean(LOCK_ENABLED, value)
                .commit()
                .let {}

    override var lastBackupAt: Long
        get() = prefs.getLong(LAST_BACKUP_AT, 0)
        set(value) =
            prefs
                .edit()
                .putLong(LAST_BACKUP_AT, value)
                .commit()
                .let {}

    override var preRestoreSnapshotAt: Long
        get() = prefs.getLong(PRE_RESTORE_SNAPSHOT_AT, 0)
        set(value) =
            prefs
                .edit()
                .putLong(PRE_RESTORE_SNAPSHOT_AT, value)
                .commit()
                .let {}

    override var restoreNotice: RestoreNotice?
        get() =
            when (val text = prefs.getString(RESTORE_NOTICE, null)) {
                null -> {
                    null
                }

                NOTICE_UNDONE -> {
                    RestoreNotice.Undone
                }

                else -> {
                    text
                        .removePrefix(NOTICE_RESTORED)
                        .takeIf {
                            text.startsWith(NOTICE_RESTORED)
                        }?.let { RestoreNotice.Restored(it) }
                }
            }
        set(value) {
            val text =
                when (value) {
                    null -> null
                    RestoreNotice.Undone -> NOTICE_UNDONE
                    is RestoreNotice.Restored -> NOTICE_RESTORED + value.fileName
                }
            prefs
                .edit()
                .apply {
                    if (text ==
                        null
                    ) {
                        remove(RESTORE_NOTICE)
                    } else {
                        putString(RESTORE_NOTICE, text)
                    }
                }.commit()
        }

    override var lastReminderAt: Long
        get() = prefs.getLong(LAST_REMINDER_AT, 0)
        set(value) =
            prefs
                .edit()
                .putLong(LAST_REMINDER_AT, value)
                .commit()
                .let {}

    override var notificationPromptShown: Boolean
        get() = prefs.getBoolean(NOTIFICATION_PROMPT_SHOWN, false)
        set(value) =
            prefs
                .edit()
                .putBoolean(NOTIFICATION_PROMPT_SHOWN, value)
                .commit()
                .let {}

    override var treeUri: String?
        get() = prefs.getString(AUTO_BACKUP_TREE_URI, null)
        set(value) = putOrRemove(AUTO_BACKUP_TREE_URI, value)

    override var period: AutoBackupPeriod
        get() =
            prefs.getString(AUTO_BACKUP_PERIOD, null)?.let { name ->
                AutoBackupPeriod.entries.firstOrNull {
                    it.name ==
                        name
                }
            }
                ?: AutoBackupPeriod.OFF
        set(value) = putOrRemove(AUTO_BACKUP_PERIOD, value.name)

    override var sealedPassword: String?
        get() = prefs.getString(AUTO_BACKUP_PASSWORD, null)
        set(value) = putOrRemove(AUTO_BACKUP_PASSWORD, value)

    override var lastAt: Long
        get() = prefs.getLong(AUTO_BACKUP_LAST_AT, 0)
        set(value) =
            prefs
                .edit()
                .putLong(AUTO_BACKUP_LAST_AT, value)
                .commit()
                .let {}

    override var lastError: AutoBackupError?
        get() =
            prefs.getString(AUTO_BACKUP_LAST_ERROR, null)?.let { name ->
                AutoBackupError.entries.firstOrNull { it.name == name }
            }
        set(value) = putOrRemove(AUTO_BACKUP_LAST_ERROR, value?.name)

    /** The job writes through its own instance, but one process shares the file, so the listener hears it. */
    override val lastRunChanges: Flow<Unit> =
        callbackFlow {
            val listener =
                SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    if (key == AUTO_BACKUP_LAST_AT || key == AUTO_BACKUP_LAST_ERROR) trySend(Unit)
                }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
        }

    private val _themeMode = MutableStateFlow(ThemeMode.fromKey(prefs.getString(THEME_MODE, null)))

    override val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    override fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(THEME_MODE, mode.key).commit()
        _themeMode.value = mode
    }

    private fun putOrRemove(
        key: String,
        value: String?,
    ) {
        val edit = prefs.edit()
        if (value == null) edit.remove(key) else edit.putString(key, value)
        edit.commit()
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)

    private companion object {
        const val FILE = "aha_device"
        const val PIN_HASH = "pin_hash"
        const val PIN_SALT = "pin_salt"
        const val PIN_ITERATIONS = "pin_iterations"
        const val BIOMETRIC_ENABLED = "biometric_enabled"
        const val AUTO_LOCK = "auto_lock"
        const val FAILED_ATTEMPTS = "failed_attempts"
        const val LOCKOUT_UNTIL = "lockout_until"
        const val LOCK_SETUP_AT = "lock_setup_at"
        const val LOCK_ENABLED = "lock_enabled"
        const val LAST_BACKUP_AT = "last_backup_at"
        const val PRE_RESTORE_SNAPSHOT_AT = "pre_restore_snapshot_at"
        const val AUTO_BACKUP_TREE_URI = "auto_backup_tree_uri"
        const val AUTO_BACKUP_PERIOD = "auto_backup_period"
        const val AUTO_BACKUP_PASSWORD = "auto_backup_password"
        const val AUTO_BACKUP_LAST_AT = "auto_backup_last_at"
        const val AUTO_BACKUP_LAST_ERROR = "auto_backup_last_error"
        const val LAST_REMINDER_AT = "last_reminder_at"
        const val NOTIFICATION_PROMPT_SHOWN = "notification_prompt_shown"
        const val RESTORE_NOTICE = "restore_notice"
        const val THEME_MODE = "theme_mode"
        const val NOTICE_UNDONE = "undone"
        const val NOTICE_RESTORED = "restored:"
    }
}
