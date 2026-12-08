package com.aha.wealth.presentation.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.settings.UpdateReminderDays
import com.aha.wealth.presentation.platform.list.GroupedRow

/** What the "Nhắc cập nhật" row of S-S1 shows (F-019, F-021). */
data class ReminderRow(
    val days: Int,
    val notificationsAllowed: Boolean,
) {
    /** On, but Android does not let Aha notify (R3d). */
    val blocked: Boolean get() = days != UpdateReminderDays.OFF && !notificationsAllowed
}

/** Android's notification settings for Aha, where a refused permission can be given after all (F-021). */
internal fun notificationSettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)

@Composable
private fun daysLabel(days: Int): String =
    if (days == UpdateReminderDays.OFF) {
        stringResource(R.string.reminder_row_off)
    } else {
        stringResource(R.string.reminder_row_days, days)
    }

/** The "Nhắc nhở" group: one row, with the days on the right and a warning line when notifications are off. */
@Composable
internal fun ReminderSection(
    row: ReminderRow,
    onOpen: () -> Unit,
) {
    Section(stringResource(R.string.settings_section_reminders)) {
        GroupedRow(0, 1) {
            ListItem(
                modifier = Modifier.clickable(onClick = onOpen),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(stringResource(R.string.reminder_row)) },
                supportingContent =
                    if (row.blocked) {
                        {
                            Text(
                                text = stringResource(R.string.reminder_row_blocked),
                                color = AhaTheme.extendedColors.warning,
                            )
                        }
                    } else {
                        null
                    },
                trailingContent = {
                    Text(
                        text = daysLabel(row.days),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            )
        }
    }
}

/**
 * The "Nhắc cập nhật" dialog: 14 / 30 / 45 / 60 days or off, saved only with "Lưu". While notifications are off and
 * a number of days is picked, it says so and opens Android's notification settings for Aha.
 */
@Composable
internal fun ReminderDialog(
    current: Int,
    notificationsAllowed: Boolean,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    var picked by rememberSaveable(current) { mutableIntStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder_row)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
                Text(stringResource(R.string.reminder_dialog_body), style = MaterialTheme.typography.bodyMedium)
                Column(Modifier.selectableGroup()) {
                    (UpdateReminderDays.CHOICES + UpdateReminderDays.OFF).forEach { days ->
                        ReminderChoice(days, selected = days == picked) { picked = days }
                    }
                }
                if (picked != UpdateReminderDays.OFF && !notificationsAllowed) {
                    Text(
                        text = stringResource(R.string.reminder_dialog_blocked),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AhaTheme.extendedColors.warning,
                    )
                    TextButton(onClick = onOpenNotificationSettings) {
                        Text(stringResource(R.string.reminder_dialog_open_settings))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(picked) }) { Text(stringResource(R.string.reminder_dialog_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun ReminderChoice(
    days: Int,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = AhaSize.touchTarget)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
    ) {
        RadioButton(selected = selected, onClick = null)
        val label =
            if (days == UpdateReminderDays.OFF) {
                stringResource(R.string.reminder_row_off)
            } else {
                stringResource(R.string.reminder_dialog_days, days)
            }
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
