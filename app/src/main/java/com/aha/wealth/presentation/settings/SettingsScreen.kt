package com.aha.wealth.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aha.wealth.R
import com.aha.wealth.core.database.AHA_DATABASE_VERSION
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.presentation.platform.list.GroupedRow
import kotlinx.coroutines.launch

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onOpenStaleThresholds: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenChangePin: () -> Unit,
    pinChanged: Boolean,
    onPinChangedShown: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val versionName =
        remember(context) {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
                .orEmpty()
        }
    SettingsScreen(
        versionName = versionName,
        databaseVersion = AHA_DATABASE_VERSION,
        onBack = onBack,
        onOpenStaleThresholds = onOpenStaleThresholds,
        onOpenCategories = onOpenCategories,
        onOpenChangePin = onOpenChangePin,
        pinChanged = pinChanged,
        onPinChangedShown = onPinChangedShown,
        onHideAmounts = viewModel::setHideAmounts,
    )
}

/**
 * S-S1 of F-019: only the rows of features already built (F-009 display, F-008 and F-004 data, about). Every later
 * feature adds its own group or row. The "Ẩn số tiền" switch shows the one hide setting the app provides (F-009 H1).
 */
@Composable
fun SettingsScreen(
    versionName: String,
    databaseVersion: Int,
    onBack: () -> Unit,
    onOpenStaleThresholds: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenChangePin: () -> Unit,
    pinChanged: Boolean,
    onPinChangedShown: () -> Unit,
    onHideAmounts: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val pinChangedText = stringResource(R.string.lock_pin_changed)
    val scope = rememberCoroutineScope()
    LaunchedEffect(pinChanged) {
        if (pinChanged) {
            // Clear the flag at once: showSnackbar waits until the snackbar is gone, and leaving Settings in the
            // meantime must not bring the message back.
            scope.launch { snackbar.showSnackbar(pinChangedText) }
            onPinChangedShown()
        }
    }
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = { AhaTopAppBar(title = stringResource(R.string.settings_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = AhaSpace.screenPadding,
                        top = AhaSpace.sm,
                        end = AhaSpace.screenPadding,
                        bottom = AhaSpace.xl,
                    ),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.sectionGap),
        ) {
            Section(stringResource(R.string.settings_section_display)) {
                GroupedRow(0, 1) {
                    SwitchRow(
                        label = stringResource(R.string.settings_hide_amounts),
                        supporting = stringResource(R.string.settings_hide_amounts_supporting),
                        checked = LocalAmountVisibility.current == AmountVisibility.HIDDEN,
                        onCheckedChange = onHideAmounts,
                    )
                }
            }
            Section(stringResource(R.string.settings_section_security)) {
                GroupedRow(0, 1) { NavRow(stringResource(R.string.settings_change_pin), onOpenChangePin) }
            }
            Section(stringResource(R.string.settings_section_data)) {
                GroupedRow(0, 2) { NavRow(stringResource(R.string.stale_thresholds_title), onOpenStaleThresholds) }
                GroupedRow(1, 2) { NavRow(stringResource(R.string.category_list_title), onOpenCategories) }
            }
            Section(stringResource(R.string.settings_section_about)) {
                GroupedRow(0, 2) { InfoRow(stringResource(R.string.settings_version), versionName) }
                GroupedRow(1, 2) {
                    InfoRow(
                        stringResource(R.string.settings_database),
                        stringResource(R.string.settings_database_value, databaseVersion),
                    )
                }
            }
            Footer()
        }
    }
}

@Composable
private fun Footer() {
    Text(
        text =
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                    append(stringResource(R.string.settings_footer_lead))
                }
                append(" ")
                append(stringResource(R.string.settings_footer_rest))
            },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}
