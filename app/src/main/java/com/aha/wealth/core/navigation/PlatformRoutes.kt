package com.aha.wealth.core.navigation

object PlatformRoutes {
    const val ADD = "platform/new"
    const val ARG_PICK = "pick"
    const val ADD_PATTERN = "platform/new?$ARG_PICK={$ARG_PICK}"
    const val ADD_TO_PICK = "platform/new?$ARG_PICK=true"

    /** Key under which a platform made in pick mode hands its id back to the screen that asked for it. */
    const val PICKED_ID = "pickedPlatformId"
    const val ARG_ID = "platformId"
    const val DETAIL = "platform/{$ARG_ID}"
    const val EDIT = "platform/{$ARG_ID}/edit"

    fun detail(platformId: String) = "platform/$platformId"

    fun edit(platformId: String) = "platform/$platformId/edit"
}
