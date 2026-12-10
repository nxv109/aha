package com.aha.wealth.presentation.assets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.presentation.asset.list.AssetListRoute
import com.aha.wealth.presentation.platform.list.PlatformListRoute
import kotlinx.coroutines.launch

enum class AssetsSection(
    val labelRes: Int,
) {
    ASSETS(R.string.assets_section_assets),
    PLATFORMS(R.string.assets_section_platforms),
}

/** [section] lives with the caller, so the overview can ask for the assets section (F-007). */
@Composable
fun AssetsTabScreen(
    section: AssetsSection,
    onSectionChange: (AssetsSection) -> Unit,
    onAddPlatform: () -> Unit,
    onOpenPlatform: (String) -> Unit,
    onAddAsset: () -> Unit,
    onOpenAsset: (String) -> Unit,
    modifier: Modifier = Modifier,
    onQuickUpdate: () -> Unit = {},
    onImportCsv: () -> Unit = {},
    importedCount: Int? = null,
    onImportedShown: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    LaunchedEffect(importedCount) {
        if (importedCount != null) {
            // Cleared at once, as S-S1 does for "Đã đổi mã PIN": coming back to the tab must not show it again.
            scope.launch { snackbar.showSnackbar(resources.getString(R.string.import_done, importedCount)) }
            onImportedShown()
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            AssetsTabTopBar(onQuickUpdate, onImportCsv)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AssetsSection.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = section == item,
                        onClick = { onSectionChange(item) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = AssetsSection.entries.size),
                        label = { Text(stringResource(item.labelRes)) },
                    )
                }
            }
            when (section) {
                AssetsSection.ASSETS -> {
                    AssetListRoute(
                        onAddAsset = onAddAsset,
                        onOpenAsset = onOpenAsset,
                        modifier = Modifier.weight(1f),
                        onImportCsv = onImportCsv,
                    )
                }

                AssetsSection.PLATFORMS -> {
                    PlatformListRoute(
                        onAddPlatform = onAddPlatform,
                        onOpenPlatform = onOpenPlatform,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (section == AssetsSection.ASSETS) {
            FloatingActionButton(
                onClick = onAddAsset,
                modifier = Modifier.align(Alignment.BottomEnd).padding(AhaSpace.lg),
            ) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.asset_add))
            }
        }
        // Above the add button, which the snackbar would otherwise cover.
        SnackbarHost(
            snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = AhaSize.fab + AhaSpace.lg),
        )
    }
}

/** F-005: the tab's title and the way into the quick update, on both sections; F-016 adds the CSV import. */
@Composable
private fun AssetsTabTopBar(
    onQuickUpdate: () -> Unit,
    onImportCsv: () -> Unit,
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = AhaSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.assets_tab_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        FilledTonalButton(onClick = onQuickUpdate) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.quick_update_open))
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    painterResource(R.drawable.ic_more_vert),
                    contentDescription = stringResource(R.string.more_options),
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.import_title)) },
                    onClick = {
                        menuOpen = false
                        onImportCsv()
                    },
                )
            }
        }
    }
}
