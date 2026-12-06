package com.aha.wealth.presentation.asset.form

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.presentation.asset.categoryColor
import com.aha.wealth.presentation.asset.label
import com.aha.wealth.presentation.asset.labelRes

/** The "Loại: {nhóm}" line of the edit form, opening the list of groups A4 allows. */
@Composable
internal fun CategoryChooser(
    category: AssetCategory?,
    categories: List<AssetCategory>,
    onChoose: (String) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .heightIn(min = AhaSize.touchTarget)
                    .clickable(
                        role = Role.DropdownList,
                        onClickLabel = stringResource(R.string.asset_edit_choose_category),
                        onClick = { expanded = true },
                    ),
        ) {
            CategoryLine(category)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            categories.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label()) },
                    leadingIcon = {
                        Box(Modifier.size(AhaSize.iconSm / 2).background(categoryColor(option.id), CircleShape))
                    },
                    onClick = {
                        expanded = false
                        onChoose(option.id)
                    },
                )
            }
        }
    }
}

/** In edit mode the valuation is not edited here (A4): the method as text, and the unit while it may change. */
@Composable
internal fun EditValuationFields(
    state: AssetFormUiState,
    actions: AssetFormActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs), modifier = Modifier.padding(top = AhaSpace.sm)) {
        FieldLabel(stringResource(R.string.asset_form_method))
        Text(stringResource(state.draft.valuationMethod.labelRes), style = MaterialTheme.typography.bodyLarge)
    }
    when {
        state.units.size > 1 -> {
            UnitChips(state.units, state.draft.unit, actions.onUnitChange)
        }

        state.units.size == 1 -> {
            Column(verticalArrangement = Arrangement.spacedBy(AhaSpace.xxs)) {
                FieldLabel(stringResource(R.string.asset_form_unit))
                Text(stringResource(state.units.single().labelRes), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
