package com.aha.wealth

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NoPermissionsManifestTest {
    @Test
    fun mergedManifest_requestsNoPermissionBeyondTheAppsOwnSignaturePermission() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val packageInfo =
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val ownSignaturePermission = "${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"

        val requested = packageInfo.requestedPermissions.orEmpty().filterNot { it == ownSignaturePermission }

        assertEquals(emptyList<String>(), requested)
    }
}
