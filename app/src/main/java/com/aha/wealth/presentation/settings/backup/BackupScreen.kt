package com.aha.wealth.presentation.settings.backup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.AhaTopAppBar
import com.aha.wealth.domain.backup.BackupCounts
import com.aha.wealth.domain.backup.BackupOverview
import com.aha.wealth.presentation.asset.AssetFormat
import kotlinx.coroutines.launch

@Composable
fun BackupRoute(
    onBack: () -> Unit,
    viewModel: BackupViewModel = hiltViewModel(),
) {
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    var exporting by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    BackupScreen(overview = overview, onBack = onBack, onExport = { exporting = true }, snackbar = snackbar)
    if (exporting) {
        val scope = rememberCoroutineScope()
        val resources = LocalResources.current
        ExportBackupSheet(
            onSaved = { name ->
                exporting = false
                viewModel.refresh()
                scope.launch { snackbar.showSnackbar(resources.getString(R.string.export_saved, name)) }
            },
            onDismiss = { exporting = false },
        )
    }
}

/** S-B1 of F-017. The restore, undo and auto-backup rows come with their own tasks. */
@Composable
fun BackupScreen(
    overview: BackupOverview?,
    onBack: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        topBar = { AhaTopAppBar(title = stringResource(R.string.backup_title), onBack = onBack) },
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
            verticalArrangement = Arrangement.spacedBy(AhaSpace.cardGap),
        ) {
            if (overview != null) LastBackupCard(overview)
            WarningStrip()
            if (overview != null) ExportRow(overview.counts, onExport)
            Text(
                text = stringResource(R.string.backup_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = AhaSpace.xs),
            )
        }
    }
}

@Composable
private fun LastBackupCard(overview: BackupOverview) {
    Card(
        shape =
            androidx.compose.foundation.shape
                .RoundedCornerShape(AhaRadius.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(AhaSpace.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AhaSpace.xs),
        ) {
            Text(
                text = stringResource(R.string.backup_last_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val date = overview.lastBackupDate
            if (date != null) {
                Text(AssetFormat.date(date), style = MaterialTheme.typography.titleLarge)
                val days = overview.daysAgo ?: 0
                Text(
                    text =
                        if (days == 0) {
                            stringResource(R.string.backup_today)
                        } else {
                            stringResource(R.string.backup_days_ago, days)
                        },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = AhaTheme.extendedColors.gain,
                )
            } else {
                Text(
                    text = stringResource(R.string.backup_never),
                    style = MaterialTheme.typography.titleLarge,
                    color = AhaTheme.extendedColors.warning,
                )
            }
        }
    }
}

@Composable
private fun WarningStrip() {
    Card(
        shape =
            androidx.compose.foundation.shape
                .RoundedCornerShape(AhaRadius.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AhaSpace.lg, vertical = AhaSpace.md),
            horizontalArrangement = Arrangement.spacedBy(AhaSpace.md),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_warning),
                contentDescription = null,
                tint = AhaTheme.extendedColors.warning,
                modifier = Modifier.padding(top = AhaSpace.xxs),
            )
            Text(stringResource(R.string.backup_warning), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ExportRow(
    counts: BackupCounts,
    onClick: () -> Unit,
) {
    Card(
        shape =
            androidx.compose.foundation.shape
                .RoundedCornerShape(AhaRadius.card),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text(stringResource(R.string.backup_export_row)) },
            supportingContent = { Text(summary(counts)) },
        )
    }
}

@Composable
private fun summary(counts: BackupCounts): String =
    buildString {
        append(stringResource(R.string.backup_summary, counts.assets, counts.platforms, counts.valuations))
        if (counts.transactions > 0) append(stringResource(R.string.backup_summary_transactions, counts.transactions))
        if (counts.goals > 0) append(stringResource(R.string.backup_summary_goals, counts.goals))
    }
