package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstalledAppsRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    fun resolveSystemSettingsPackage(): String {
        return try {
            val intent = Intent(Settings.ACTION_SETTINGS)
            val resolved = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved?.activityInfo?.packageName ?: DEFAULT_SETTINGS_PACKAGE
        } catch (_: Exception) {
            DEFAULT_SETTINGS_PACKAGE
        }
    }

    suspend fun loadLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val ownPackage = context.packageName
        val settingsPackage = resolveSystemSettingsPackage()
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolvedList = packageManager.queryIntentActivities(mainIntent, 0)
        val seenPackages = HashSet<String>()
        val apps = ArrayList<InstalledAppInfo>(resolvedList.size)

        for (resolveInfo in resolvedList) {
            val pkg = resolveInfo.activityInfo?.packageName ?: continue
            if (pkg == ownPackage || !seenPackages.add(pkg)) continue

            val appInfo = resolveInfo.activityInfo.applicationInfo
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            val label = resolveInfo.loadLabel(packageManager)?.toString()?.trim()
                ?.ifBlank { pkg } ?: pkg

            apps.add(
                InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    isSystemApp = isSystem,
                    isSettingsApp = pkg == settingsPackage,
                )
            )
        }

        // Ensure system Settings app is always available to lock even if filtered differently
        if (settingsPackage !in seenPackages && settingsPackage != ownPackage) {
            try {
                val appInfo = packageManager.getApplicationInfo(settingsPackage, 0)
                val label = packageManager.getApplicationLabel(appInfo).toString().ifBlank { "Settings" }
                apps.add(
                    InstalledAppInfo(
                        packageName = settingsPackage,
                        label = label,
                        isSystemApp = true,
                        isSettingsApp = true,
                    )
                )
            } catch (_: Exception) {
                // Ignore if unavailable
            }
        }

        apps.sortedWith(
            compareBy<InstalledAppInfo> { !it.isSettingsApp }
                .thenBy { it.label.lowercase() }
        )
    }

    fun loadAppLabel(packageName: String): String {
        return try {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString().ifBlank { packageName }
        } catch (_: Exception) {
            packageName
        }
    }

    fun loadAppIcon(packageName: String): Drawable? {
        return try {
            packageManager.getApplicationIcon(packageName)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        const val DEFAULT_SETTINGS_PACKAGE = "com.android.settings"
    }
}
