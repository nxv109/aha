package com.aha.wealth.core.navigation

object AssetRoutes {
    const val ADD = "asset/new"
    const val ARG_ID = "assetId"
    const val DETAIL = "asset/{$ARG_ID}"

    fun detail(assetId: String) = "asset/$assetId"
}
