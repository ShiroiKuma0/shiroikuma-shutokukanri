package com.abdownloadmanager.android.pages.shiroikumaui

import com.abdownloadmanager.android.R
import com.abdownloadmanager.shared.ui.theme.sk.SK_PINNED_LANGUAGES
import com.abdownloadmanager.shared.ui.theme.sk.skOfferedLanguages
import ir.amirab.util.compose.localizationmanager.LanguageInfo
import ir.amirab.util.compose.localizationmanager.LanguageManager
import java.util.Locale

/**
 * The App language picker's view of upstream's languages. There is one stored value — upstream's
 * own, which its language setting writes too and which it applies at every start.
 */
object SkLanguage {
    /** One row of the picker. [info] is null for "System default". */
    data class Entry(
        val info: LanguageInfo?,
        val name: String,
        val country: String,
        val shownTag: String,
        val flag: Int,
    ) {
        val tag: String get() = info?.toLocaleString().orEmpty()
    }

    private val FLAGS = mapOf(
        "JP" to R.drawable.sk_flag_jp, "US" to R.drawable.sk_flag_us, "SA" to R.drawable.sk_flag_sa,
        "BD" to R.drawable.sk_flag_bd, "IR" to R.drawable.sk_flag_ir, "CZ" to R.drawable.sk_flag_cz,
        "DE" to R.drawable.sk_flag_de, "ES" to R.drawable.sk_flag_es, "FI" to R.drawable.sk_flag_fi,
        "FR" to R.drawable.sk_flag_fr, "HU" to R.drawable.sk_flag_hu, "ID" to R.drawable.sk_flag_id,
        "IT" to R.drawable.sk_flag_it, "KR" to R.drawable.sk_flag_kr, "PL" to R.drawable.sk_flag_pl,
        "BR" to R.drawable.sk_flag_br, "RU" to R.drawable.sk_flag_ru, "TR" to R.drawable.sk_flag_tr,
        "UA" to R.drawable.sk_flag_ua, "VN" to R.drawable.sk_flag_vn, "CN" to R.drawable.sk_flag_cn,
        "TW" to R.drawable.sk_flag_tw, "TH" to R.drawable.sk_flag_th,
    )

    val systemDefault = Entry(null, "", "", "", R.drawable.sk_flag_globe)

    /** The stored tag; empty while the app follows the phone. */
    fun tag(manager: LanguageManager): String = manager.selectedLanguageInStorage.value.orEmpty()

    private fun offered(manager: LanguageManager): List<Entry> =
        skOfferedLanguages(manager.languageList.value, manager.selectedLanguageInStorage.value).map(::entry)

    /** 日本語, then English: the pair that never scrolls. */
    fun pinned(manager: LanguageManager): List<Entry> = offered(manager).take(SK_PINNED_LANGUAGES)

    /** "System default" first, then every other listed language by its own name. */
    fun boxed(manager: LanguageManager): List<Entry> =
        listOf(systemDefault) + offered(manager).drop(SK_PINNED_LANGUAGES)

    /** The name of the chosen language in its own words; null while the app follows the phone. */
    fun currentName(manager: LanguageManager): String? {
        val tag = tag(manager).takeIf { it.isNotEmpty() } ?: return null
        return manager.languageList.value.firstOrNull { it.toLocaleString() == tag }?.nativeName ?: tag
    }

    fun set(manager: LanguageManager, entry: Entry) = manager.selectLanguage(entry.info)

    private fun entry(info: LanguageInfo): Entry {
        val language = info.locale.languageCode
        val country = info.locale.countryCode.orEmpty()
        val locale = Locale(language, country)
        return Entry(
            info = info,
            name = info.nativeName,
            // the country in the language's own words, as the explanation line
            country = if (country.isEmpty()) "" else locale.getDisplayCountry(locale),
            shownTag = if (country.isEmpty()) language else "$language-$country",
            flag = FLAGS[country] ?: R.drawable.sk_flag_globe,
        )
    }
}
