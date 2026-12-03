package com.turskyi.malaknyzhka

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import com.turskyi.malaknyzhka.models.AppWidgetType
import com.turskyi.malaknyzhka.models.Experience
import com.turskyi.malaknyzhka.models.PlatformType
import com.turskyi.malaknyzhka.models.SettingsUserSettingsRepository
import com.turskyi.malaknyzhka.widget.ContinueReadingWidgetReceiver
import com.turskyi.malaknyzhka.widget.RandomVerseWidgetReceiver

class AndroidPlatform(override val initialRoute: String? = null) : Platform {
    override val type: PlatformType = PlatformType.ANDROID
    override val isEmulator: Boolean = (Build.FINGERPRINT.startsWith("generic")
            || Build.FINGERPRINT.startsWith("unknown")
            || Build.MODEL.contains("google_sdk")
            || Build.MODEL.contains("Emulator")
            || Build.MODEL.contains("Android SDK built for x86")
            || Build.MANUFACTURER.contains("Genymotion")
            || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
            || "google_sdk" == Build.PRODUCT)
    override val hostname: String? = null
    override val versionName: String
        get() {
            val context = AppContext.context ?: return BuildVersion.VERSION_NAME
            return try {
                val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        context.packageName,
                        PackageManager.PackageInfoFlags.of(0),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0)
                }
                packageInfo.versionName ?: BuildVersion.VERSION_NAME
            } catch (e: Exception) {
                e.printStackTrace()
                BuildVersion.VERSION_NAME
            }
        }

    override val versionCode: String
        get() {
            val context = AppContext.context ?: return BuildVersion.VERSION_CODE
            return try {
                val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        context.packageName,
                        PackageManager.PackageInfoFlags.of(0),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    packageInfo.longVersionCode.toString()
                } else {
                    @Suppress("DEPRECATION")
                    packageInfo.versionCode.toString()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                BuildVersion.VERSION_CODE
            }
        }

    override val isPinWidgetSupported: Boolean
        get() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val context = AppContext.context ?: return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            return appWidgetManager.isRequestPinAppWidgetSupported
        }

    override fun requestPinWidget(widgetType: AppWidgetType) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val context = AppContext.context ?: return
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (!appWidgetManager.isRequestPinAppWidgetSupported) return

        val receiverClass = when (widgetType) {
            AppWidgetType.CONTINUE_READING -> ContinueReadingWidgetReceiver::class.java
            AppWidgetType.RANDOM_VERSE -> RandomVerseWidgetReceiver::class.java
        }

        val provider = ComponentName(context, receiverClass)
        appWidgetManager.requestPinAppWidget(provider, null, null)
    }

    companion object {
        var pendingExperience: Experience? = null
    }

    override fun syncLauncherIcon(experience: Experience, immediate: Boolean) {
        if (!immediate) {
            pendingExperience = experience
            return
        }

        val context = AppContext.context ?: return
        val packageManager = context.packageManager
        val packageName = context.packageName

        val userSettingsRepository = SettingsUserSettingsRepository(createSettings(context))
        if (experience == Experience.TARAS) {
            userSettingsRepository.saveTarasSelected(true)
        }
        val hasTarasBeenSelected = userSettingsRepository.hasTarasBeenSelected()

        val bookAlias = ComponentName(packageName, "$packageName.MainActivityBook")
        val tarasAlias = ComponentName(packageName, "$packageName.MainActivityTaras")
        val bookReturnAlias = ComponentName(packageName, "$packageName.MainActivityBookReturn")

        val targetAlias = when (experience) {
            Experience.BOOK -> if (hasTarasBeenSelected) bookReturnAlias else bookAlias
            Experience.TARAS -> tarasAlias
        }

        val allAliases = listOf(bookAlias, tarasAlias, bookReturnAlias)

        // Only update if the target component is not already enabled
        val currentState = packageManager.getComponentEnabledSetting(targetAlias)
        if (currentState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            // Enable the new alias first to avoid having no launcher entry
            packageManager.setComponentEnabledSetting(
                targetAlias,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            // Disable all other aliases
            allAliases.filter { it != targetAlias }.forEach { alias ->
                packageManager.setComponentEnabledSetting(
                    alias,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            // Clear pending after immediate sync
            pendingExperience = null
        }
    }
}

actual fun getPlatform(): Platform = AndroidPlatform()

actual fun getCurrentTimeMillis(): Long = System.currentTimeMillis()

actual fun formatTimestamp(timestamp: Long): String {
    val date = java.util.Date(timestamp)
    val format = java.text.SimpleDateFormat(
        "dd.MM.yyyy HH:mm",
        java.util.Locale.getDefault(),
    )
    return format.format(date)
}
