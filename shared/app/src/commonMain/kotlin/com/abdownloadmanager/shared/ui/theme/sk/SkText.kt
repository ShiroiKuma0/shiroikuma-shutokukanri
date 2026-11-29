package com.abdownloadmanager.shared.ui.theme.sk

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import ir.amirab.util.compose.StringSource
import ir.amirab.util.compose.asStringSource
import ir.amirab.util.compose.localizationmanager.LanguageManager

/**
 * One string of the fork, in English and in Japanese. The fork's own text lives in Kotlin, not
 * in upstream's locale files, so that an upstream release never conflicts with it. Japanese is
 * shown when the app's language is Japanese; every other language gets the English.
 *
 * Both languages are constructor arguments, so a string cannot exist in one of them only.
 */
class SkText(val en: String, val ja: String) {
    /** In the app's language as it is now — for text that is sent, stored or built off-screen. */
    fun get(): String = if (skIsJapanese(currentLanguage())) ja else en

    /** In the app's language, following a change of it while shown. */
    @Composable
    fun text(): String {
        val manager = managerOrNull() ?: return en
        val language by manager.selectedLanguage.collectAsState()
        return if (skIsJapanese(language)) ja else en
    }

    fun source(): StringSource = get().asStringSource()

    fun format(vararg args: Any?): String = get().format(*args)

    private fun currentLanguage(): String? = managerOrNull()?.selectedLanguage?.value
}

private fun managerOrNull(): LanguageManager? = runCatching { LanguageManager.instance }.getOrNull()

private fun skIsJapanese(language: String?) = language?.startsWith("ja") == true
