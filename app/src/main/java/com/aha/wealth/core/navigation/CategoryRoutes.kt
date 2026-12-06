package com.aha.wealth.core.navigation

/** F-004: S8 lists the owner's groups, S9 adds or edits one. */
object CategoryRoutes {
    const val MANAGE = "category/manage"
    const val ARG_PICK = "pick"
    const val NEW = "category/new"
    const val NEW_PATTERN = "category/new?$ARG_PICK={$ARG_PICK}"

    /** S9 opened from S5: once saved, the new group opens the asset form in S9's place. */
    const val NEW_TO_PICK = "category/new?$ARG_PICK=true"
    const val ARG_ID = "groupId"
    const val EDIT = "category/{$ARG_ID}/edit"

    fun edit(categoryId: String) = "category/$categoryId/edit"
}
