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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.aha.wealth.R
import com.aha.wealth.core.database.AHA_DATABASE_VERSION
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.presentation.platform.list.GroupedRow

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onOpenStaleThresholds: () -> Unit,
    onOpenCategories: () -> Unit,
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
    )
}

/**
 * S-S1 of F-019, as far as F-008 needs it: only the rows of features already built. Every later feature adds its own
 * group or row.
 */
@Composable
fun SettingsScreen(
    versionName: String,
    databaseVersion: Int,
    onBack: () -> Unit,
    onOpenStaleThresholds: () -> Unit,
    onOpenCategories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = { AhaTopAppBar(title = stringResource(R.string.settings_title), onBack = onBack) },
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

/** A small title over one card whose rows are split by dividers. */
@Composable
private fun Section(
    title: String,
    rows: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.sm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = AhaSpace.lg).semantics { heading() },
        )
        Column { rows() }
    }
}

@Composable
private fun NavRow(
    label: String,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(label) },
        trailingContent = {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
) {
    ListItem(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(label) },
        trailingContent = {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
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
