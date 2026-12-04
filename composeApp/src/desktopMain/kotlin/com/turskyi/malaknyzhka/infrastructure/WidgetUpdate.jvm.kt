package com.turskyi.malaknyzhka.infrastructure

import com.turskyi.malaknyzhka.createSettings
import com.turskyi.malaknyzhka.models.SettingsBookRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.nio.file.Files
import java.nio.file.StandardCopyOption

private const val appGroupIdentifier = "group.com.turskyi.malaknyzhka"
private const val appGroupContainerTeamIdentifier = "26QZ8BPZFL"
private const val widgetDataFileName = "continue-reading.json"

private val widgetUpdateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

actual fun updateWidgets() {
    if (!System.getProperty("os.name").startsWith("Mac", ignoreCase = true)) {
        return
    }

    widgetUpdateScope.launch {
        try {
            val groupContainer = resolveAppGroupContainer()
            val destination = groupContainer.resolve(widgetDataFileName)
            val temporaryFile = groupContainer.resolve("$widgetDataFileName.tmp")
            val repository = SettingsBookRepository(createSettings())
            val widgetData = WidgetDataProvider.getWidgetData(repository)

            if (widgetData == null) {
                Files.deleteIfExists(destination)
                return@launch
            }

            val json = """
                {
                  "pageNumber":${widgetData.pageNumber},
                  "excerpt":${widgetData.excerpt.toJsonString()},
                  "language":${widgetData.language.toJsonString()}
                }
            """.trimIndent()

            Files.createDirectories(groupContainer)
            Files.writeString(temporaryFile, json)
            try {
                Files.move(
                    temporaryFile,
                    destination,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                Files.move(
                    temporaryFile,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            }
        } catch (exception: Exception) {
            System.err.println("Failed to update macOS widget data: ${exception.message}")
            throw exception
        }
    }
}

private fun resolveAppGroupContainer(): java.nio.file.Path {
    return java.nio.file.Path.of(
        System.getProperty("user.home"),
        "Library",
        "Group Containers",
        "$appGroupContainerTeamIdentifier.$appGroupIdentifier",
    )
}

private fun String.toJsonString(): String = buildString {
    append('"')
    for (character in this@toJsonString) {
        when (character) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\b' -> append("\\b")
            '\u000C' -> append("\\f")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (character < ' ') {
                append("\\u%04x".format(character.code))
            } else {
                append(character)
            }
        }
    }
    append('"')
}
