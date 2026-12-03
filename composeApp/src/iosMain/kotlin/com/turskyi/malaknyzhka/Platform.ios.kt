package com.turskyi.malaknyzhka

import com.turskyi.malaknyzhka.models.Experience
import com.turskyi.malaknyzhka.models.PlatformType
import platform.Foundation.NSBundle
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970

class IOSPlatform(override val initialRoute: String? = null) : Platform {
    override val type: PlatformType = PlatformType.IOS
    override val isEmulator: Boolean = false
    override val hostname: String? = null
    override val versionName: String
        get() = NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String ?: "1.3.1"
    override val versionCode: String
        get() = NSBundle.mainBundle.infoDictionary?.get("CFBundleVersion") as? String ?: "31"
    override fun syncLauncherIcon(experience: Experience, immediate: Boolean) {
        // iOS does not support dynamic icons via activity aliases.
    }
}

actual fun getPlatform(): Platform = IOSPlatform()

actual fun getCurrentTimeMillis(): Long =
    (NSDate().timeIntervalSince1970 * 1000).toLong()

actual fun formatTimestamp(timestamp: Long): String {
    val date = NSDate.dateWithTimeIntervalSince1970(timestamp / 1000.0)
    val formatter = NSDateFormatter()
    formatter.dateFormat = "dd.MM.yyyy HH:mm"
    return formatter.stringFromDate(date)
}
