package com.aha.wealth.presentation.asset

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aha.wealth.domain.asset.AssetCategory

/** The one way a group's name reaches the screen: a default group by its id, a custom group by its name (F-004). */
@Composable
fun AssetCategory.label(): String = if (isDefault) stringResource(categoryLabelRes(id)) else name.orEmpty()
