package com.aha.wealth.core.navigation

object PlatformRoutes {
    const val ADD = "platform/new"
    const val ARG_ID = "platformId"
    const val DETAIL = "platform/{$ARG_ID}"
    const val EDIT = "platform/{$ARG_ID}/edit"

    fun detail(platformId: String) = "platform/$platformId"

    fun edit(platformId: String) = "platform/$platformId/edit"
}
