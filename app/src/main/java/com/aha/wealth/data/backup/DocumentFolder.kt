package com.aha.wealth.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.aha.wealth.domain.backup.BackupFolder
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** [BackupFolder] over the Storage Access Framework: the URI comes from `ACTION_OPEN_DOCUMENT_TREE`. */
class DocumentFolder
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : BackupFolder {
        override fun release(treeUri: String) {
            try {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(treeUri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // The permission was already gone; there is nothing left to release.
            }
        }
    }
