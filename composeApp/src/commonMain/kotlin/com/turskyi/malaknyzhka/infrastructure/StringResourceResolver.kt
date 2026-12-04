package com.turskyi.malaknyzhka.infrastructure

import com.turskyi.malaknyzhka.models.AppLang
import org.jetbrains.compose.resources.InternalResourceApi
import org.jetbrains.compose.resources.LanguageQualifier
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getSystemResourceEnvironment

/**
 * Utility to resolve string resources in a specific language, regardless of current app locale.
 */
@OptIn(InternalResourceApi::class)
object StringResourceResolver {
    /**
     * Retrieves a string resource for the Ukrainian language.
     * Uses @Suppress to access internal ResourceEnvironment constructor.
     */
    suspend fun getStringInUkrainian(resource: StringResource): String {
        return getStringForLanguage(resource, AppLang.Ukraine.code)
    }

    @Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")
    suspend fun getStringForLanguage(resource: StringResource, languageCode: String): String {
        val currentEnv = getSystemResourceEnvironment()
        val language = AppLang.fromLanguageTag(languageCode)
        val resourceEnv = ResourceEnvironment(
            language = LanguageQualifier(language.code),
            script = currentEnv.script,
            region = currentEnv.region,
            theme = currentEnv.theme,
            density = currentEnv.density
        )
        return getString(resourceEnv, resource).trimIndent().trim()
    }
}
