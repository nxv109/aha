package com.aha.wealth.core.navigation

object AssetRoutes {
    const val ADD = "asset/new"
    const val ARG_ID = "assetId"
    const val DETAIL = "asset/{$ARG_ID}"
    const val ARG_CATEGORY = "categoryId"
    const val FORM = "asset/new/{$ARG_CATEGORY}"

    fun detail(assetId: String) = "asset/$assetId"

    fun form(categoryId: String) = "asset/new/$categoryId"
}
