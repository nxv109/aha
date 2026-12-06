package com.aha.wealth.core.navigation

object AssetRoutes {
    const val ADD = "asset/new"
    const val ARG_ID = "assetId"
    const val DETAIL = "asset/{$ARG_ID}"
    const val EDIT = "asset/{$ARG_ID}/edit"
    const val ARG_CATEGORY = "categoryId"
    const val FORM = "asset/new/{$ARG_CATEGORY}"

    /** S8 of F-007: the tracked assets of one group. */
    const val CATEGORY = "asset/category/{$ARG_CATEGORY}"

    fun detail(assetId: String) = "asset/$assetId"

    fun edit(assetId: String) = "asset/$assetId/edit"

    fun form(categoryId: String) = "asset/new/$categoryId"

    fun category(categoryId: String) = "asset/category/$categoryId"
}
