package com.aha.wealth.presentation.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.backup.PasswordProblem

/** The sheet "Mật khẩu sao lưu tự động" of S-B4: two boxes as in S-B2, a note on the Keystore, and "Lưu". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AutoBackupPasswordSheet(
    state: AutoBackupPasswordState,
    onPasswordChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onToggleShow: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val saving by rememberUpdatedState(state.isSaving)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !saving })
    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = AhaRadius.bottomSheet, topEnd = AhaRadius.bottomSheet),
    ) {
        Column(
            modifier =
                Modifier
                    .imePadding()
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = AhaSpace.screenPadding, end = AhaSpace.screenPadding, bottom = AhaSpace.lg),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.md),
        ) {
            Text(
                text = stringResource(R.string.auto_password_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            PasswordField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = stringResource(R.string.export_password_label),
                shown = state.showPasswords,
                enabled = !saving,
                error =
                    if (state.problem ==
                        PasswordProblem.TooShort
                    ) {
                        stringResource(R.string.export_error_short)
                    } else {
                        null
                    },
                onToggleShow = onToggleShow,
            )
            PasswordField(
                value = state.confirmation,
                onValueChange = onConfirmationChange,
                label = stringResource(R.string.export_confirm_label),
                shown = state.showPasswords,
                enabled = !saving,
                error =
                    if (state.problem ==
                        PasswordProblem.Mismatch
                    ) {
                        stringResource(R.string.export_error_mismatch)
                    } else {
                        null
                    },
            )
            Text(
                text = stringResource(R.string.auto_password_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (saving) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(AhaSize.buttonHeight),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(AhaSize.icon), strokeWidth = AhaSize.chartStroke)
                }
            } else {
                Button(onClick = onSave, modifier = Modifier.fillMaxWidth().height(AhaSize.buttonHeight)) {
                    Text(stringResource(R.string.auto_password_save))
                }
            }
        }
    }
}
