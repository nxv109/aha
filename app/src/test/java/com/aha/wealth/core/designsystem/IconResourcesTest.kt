package com.aha.wealth.core.designsystem

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The app's icons are the prototype's 24 × 24 stroke icons, drawn as vector drawables. */
@RunWith(RobolectricTestRunner::class)
class IconResourcesTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private val icons =
        mapOf(
            "ic_tab_overview" to R.drawable.ic_tab_overview,
            "ic_tab_assets" to R.drawable.ic_tab_assets,
            "ic_tab_goals" to R.drawable.ic_tab_goals,
            "ic_tab_history" to R.drawable.ic_tab_history,
            "ic_add" to R.drawable.ic_add,
            "ic_back" to R.drawable.ic_back,
            "ic_chevron_right" to R.drawable.ic_chevron_right,
            "ic_close" to R.drawable.ic_close,
            "ic_more_vert" to R.drawable.ic_more_vert,
            "ic_search" to R.drawable.ic_search,
            "ic_filter_list" to R.drawable.ic_filter_list,
            "ic_warning" to R.drawable.ic_warning,
            "ic_visibility" to R.drawable.ic_visibility,
            "ic_visibility_off" to R.drawable.ic_visibility_off,
            "ic_settings" to R.drawable.ic_settings,
            "ic_info" to R.drawable.ic_info,
            "ic_chevron_down" to R.drawable.ic_chevron_down,
            "ic_chevron_up" to R.drawable.ic_chevron_up,
            "ic_calendar" to R.drawable.ic_calendar,
            "ic_edit" to R.drawable.ic_edit,
            "ic_check" to R.drawable.ic_check,
            "ic_fingerprint" to R.drawable.ic_fingerprint,
            "ic_backspace" to R.drawable.ic_backspace,
            "ic_platform_bank" to R.drawable.ic_platform_bank,
            "ic_platform_securities" to R.drawable.ic_platform_securities,
            "ic_platform_fund" to R.drawable.ic_platform_fund,
            "ic_platform_e_wallet" to R.drawable.ic_platform_e_wallet,
            "ic_platform_cash" to R.drawable.ic_platform_cash,
            "ic_platform_gold_vault" to R.drawable.ic_platform_gold_vault,
            "ic_platform_other" to R.drawable.ic_platform_other,
        )

    private val directional = setOf("ic_back", "ic_chevron_right")

    private fun load(id: Int): ImageVector = ImageVector.vectorResource(context.theme, context.resources, id)

    @Test
    fun everyIconLoadsAt24dp() {
        icons.forEach { (name, id) ->
            val icon = load(id)
            assertEquals(name, 24.dp, icon.defaultWidth)
            assertEquals(name, 24.dp, icon.defaultHeight)
            assertEquals(name, 24f, icon.viewportWidth)
            assertEquals(name, 24f, icon.viewportHeight)
        }
    }

    @Test
    fun onlyDirectionalIconsMirrorInRightToLeft() {
        icons.forEach { (name, id) ->
            assertEquals(name, name in directional, load(id).autoMirror)
        }
    }
}
