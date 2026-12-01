package com.repforge.app

import android.content.pm.PackageManager

internal fun healthSourceAppLabel(packageManager: PackageManager, packageName: String): String {
    return try {
        val app = packageManager.getApplicationInfo(packageName, 0)
        packageManager.getApplicationLabel(app).toString().ifBlank { packageName }
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    } catch (_: SecurityException) {
        packageName
    }
}
