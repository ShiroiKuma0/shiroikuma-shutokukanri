package com.abdownloadmanager.shared.ui.theme.sk

import ir.amirab.util.compose.localizationmanager.LanguageInfo

/**
 * The languages the app offers: Japanese and English first, then only those in which upstream
 * is translated to four fifths or more (measured against en_US at 1.12.0), one row per language.
 * Written once here; the App language picker and upstream's own language setting both follow it.
 *
 * Not listed, with their share at 1.11.4: Thai 77 %, Lithuanian 73 %, Georgian 57 %,
 * Albanian 49 %. Their translations stay in the package.
 */
val SK_LISTED_LANGUAGES = listOf(
    "ja_JP", "en_US",
    "ar_SA", "bn_BD", "bqi_IR", "ckb_IR", "cs_CZ", "de_DE", "es_ES", "fa_IR", "fi_FI", "fr_FR",
    "hu_HU", "id_ID", "it_IT", "ko_KR", "pl_PL", "pt_BR", "ru_RU", "th_TH", "tr_TR", "uk_UA", "vi_VN",
    "zh_CN", "zh_TW",
)

const val SK_PINNED_LANGUAGES = 2

/**
 * [all] cut down to the listed languages: the pinned pair first and in their order, the rest by
 * their own name. A language chosen earlier that is no longer listed ([current]) stays offered.
 */
fun skOfferedLanguages(all: List<LanguageInfo>, current: String?): List<LanguageInfo> {
    val byTag = all.associateBy { it.toLocaleString() }
    val pinned = SK_LISTED_LANGUAGES.take(SK_PINNED_LANGUAGES).mapNotNull { byTag[it] }
    val rest = SK_LISTED_LANGUAGES.drop(SK_PINNED_LANGUAGES).mapNotNull { byTag[it] }
        .sortedBy { it.nativeName.lowercase() }
    val kept = current?.let { byTag[it] }?.takeIf { it !in pinned && it !in rest }
    return pinned + rest + listOfNotNull(kept)
}
