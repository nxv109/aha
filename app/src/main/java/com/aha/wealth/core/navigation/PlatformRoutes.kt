package com.aha.wealth.core.navigation

object PlatformRoutes {
    const val ADD = "platform/new"
    const val ARG_ID = "platformId"
    const val DETAIL = "platform/{$ARG_ID}"

    fun detail(platformId: String) = "platform/$platformId"
}
