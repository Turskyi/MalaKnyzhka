package com.turskyi.malaknyzhka

import com.turskyi.malaknyzhka.models.AppWidgetType
import com.turskyi.malaknyzhka.models.Experience
import com.turskyi.malaknyzhka.models.PlatformType

interface Platform {
    val type: PlatformType
    val isEmulator: Boolean
    val initialRoute: String?
    val hostname: String?
    val versionName: String
    val versionCode: String
    fun syncLauncherIcon(experience: Experience, immediate: Boolean = false)
    val isPinWidgetSupported: Boolean
        get() = false
    fun requestPinWidget(widgetType: AppWidgetType = AppWidgetType.CONTINUE_READING) {}
}

expect fun getPlatform(): Platform

expect fun getCurrentTimeMillis(): Long

expect fun formatTimestamp(timestamp: Long): String
