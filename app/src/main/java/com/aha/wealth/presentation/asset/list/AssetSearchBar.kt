package com.aha.wealth.presentation.asset.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaRadius
import com.aha.wealth.core.designsystem.AhaSpace

/** S4 of F-015: the search field (F2, F3) and the "Lọc" button with the number of sheet choices in use (F10). */
@Composable
internal fun AssetSearchBar(
    text: String,
    onTextChange: (String) -> Unit,
    filterCount: Int,
    onOpenFilters: () -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val label = stringResource(R.string.asset_search_label)
    val filterDescription = stringResource(R.string.asset_filter_description, filterCount)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AhaSpace.sm),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier.weight(1f).semantics { contentDescription = label },
            placeholder = { Text(stringResource(R.string.asset_search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon =
                if (text.isEmpty()) {
                    null
                } else {
                    {
                        IconButton(onClick = { onTextChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.asset_search_clear))
                        }
                    }
                },
            singleLine = true,
            shape = RoundedCornerShape(AhaRadius.input),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        )
        OutlinedButton(
            onClick = onOpenFilters,
            modifier = Modifier.semantics { contentDescription = filterDescription },
        ) {
            Icon(
                painterResource(R.drawable.ic_filter_list),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(
                if (filterCount == 0) {
                    stringResource(R.string.asset_filter_button)
                } else {
                    stringResource(R.string.asset_filter_button_count, filterCount)
                },
            )
        }
    }
}
