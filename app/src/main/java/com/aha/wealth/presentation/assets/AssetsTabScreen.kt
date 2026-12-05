package com.aha.wealth.presentation.assets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aha.wealth.R
import com.aha.wealth.presentation.ComingSoonScreen
import com.aha.wealth.presentation.platform.list.PlatformListRoute

enum class AssetsSection(
    val labelRes: Int,
) {
    ASSETS(R.string.assets_section_assets),
    PLATFORMS(R.string.assets_section_platforms),
}

@Composable
fun AssetsTabScreen(
    onAddPlatform: () -> Unit,
    onOpenPlatform: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var section by rememberSaveable { mutableStateOf(AssetsSection.ASSETS) }

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            AssetsSection.entries.forEachIndexed { index, item ->
                SegmentedButton(
                    selected = section == item,
                    onClick = { section = item },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = AssetsSection.entries.size),
                    label = { Text(stringResource(item.labelRes)) },
                )
            }
        }
        when (section) {
            AssetsSection.ASSETS -> {
                ComingSoonScreen(modifier = Modifier.weight(1f))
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
}
