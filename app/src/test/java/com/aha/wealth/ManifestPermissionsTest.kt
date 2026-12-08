package com.aha.wealth

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The merged manifest may request only the permissions in [ALLOWED] plus the app's own signature permission.
 * A new library that merges another permission fails here; adding one is an "ask first" decision (F-018 Boundaries).
 */
@RunWith(RobolectricTestRunner::class)
class ManifestPermissionsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun requestedPermissions(): List<String> {
        val packageInfo =
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val ownSignaturePermission = "${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
        return packageInfo.requestedPermissions.orEmpty().filterNot { it == ownSignaturePermission }
    }

    @Test
    fun mergedManifest_requestsExactlyTheAllowedPermissions() {
        assertEquals(ALLOWED.sorted(), requestedPermissions().sorted())
    }

    @Test
    fun mergedManifest_doesNotRequestInternet() {
        assertFalse(requestedPermissions().contains("android.permission.INTERNET"))
    }

    private companion object {
        /** Merged in by `androidx.biometric` (F-018). */
        val ALLOWED =
            listOf(
                "android.permission.USE_BIOMETRIC",
                "android.permission.USE_FINGERPRINT",
            )
    }
}
