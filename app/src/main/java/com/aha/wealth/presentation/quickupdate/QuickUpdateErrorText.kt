package com.aha.wealth.presentation.quickupdate

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.presentation.asset.form.AssetField
import com.aha.wealth.presentation.asset.form.field
import com.aha.wealth.presentation.asset.form.messageFor

/**
 * The error under one field of S8. A blank price field here means "keep the last price", so S6's
 * "Nhập giá để tính giá trị hiện tại." does not fit; every other error reads as on S6.
 */
@Composable
internal fun Set<AssetError>.quickUpdateMessageFor(field: AssetField): String? =
    if (field == AssetField.PRICE && AssetError.PriceInvalid in this) {
        stringResource(R.string.quick_update_error_price)
    } else {
        messageFor(field)
    }

internal fun Set<AssetError>.hasErrorOn(field: AssetField): Boolean = any { it.field == field }
