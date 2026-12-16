package com.abdownloadmanager.android.storage

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.DataStore
import arrow.optics.Lens
import com.abdownloadmanager.shared.util.ConfigBaseSettingsByJson
import com.abdownloadmanager.shared.ui.theme.sk.SkPalette
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import kotlinx.serialization.Serializable

/**
 * 白い熊 取得管理 UI settings: per-attribute color overrides layered on top of the active
 * theme (null = follow the theme), plus the app-wide font and text-size scale.
 * Everything here is edited live from the 白い熊 取得管理 UI page.
 */
@Serializable
data class ShiroikumaUiModel(
    // one-time switch of existing installs over to the 白い熊 theme
    val defaultsSeeded: Boolean = false,
    // settings-export target directory; device-local, never part of an export itself
    val exportDir: String = "",
    // "" = system default, "@monospace" = built-in monospace, otherwise a file in the fonts dir
    val fontFile: String = "",
    val textSizeScale: Float = 1f,
    // vertical gap between download-list items on the main view, in dp (0 = items touch)
    val listItemSpacing: Int = 0,
    // color overrides (ARGB stored as Long; null = follow the theme)
    val background: Long? = null,
    val onBackground: Long? = null,
    val surface: Long? = null,
    val onSurface: Long? = null,
    val primary: Long? = null,
    val onPrimary: Long? = null,
    val secondary: Long? = null,
    val onSecondary: Long? = null,
    val success: Long? = null,
    val error: Long? = null,
    val warning: Long? = null,
    val info: Long? = null,
    // every other colour role of the role table, by the role's key (ARGB; absent = its default).
    // The twelve fields above are the older store of the foundation roles and are still read.
    val roles: Map<String, Long> = emptyMap(),
    // the UI page: the order of its sections (keys; empty = the default order) and the open ones
    val sectionOrder: List<String> = emptyList(),
    val sectionsOpen: List<String> = emptyList(),
    // the filters above the download list: fold-under open, all chips in view, what is pinned
    // to the row, and the order of the groups and of the chips in each (keys; empty = default)
    val homeFoldOpen: Boolean = false,
    val homeFoldAll: Boolean = false,
    val homePins: List<String>? = null,
    val homeGroupOrder: List<String> = emptyList(),
    val homeChipOrder: List<String> = emptyList(),
    // the EPUB and PDF chips were added to pins stored before they existed
    val homeTypePinsAdded: Boolean = false,
    // the in-app browser's history: recorded at all, and how many visits are kept
    val browserHistoryOn: Boolean = true,
    val browserHistoryLimit: Int = 1000,
    // measures set on the UI page (SkMeasure keys → steps); absent = the default
    val measures: Map<String, Int> = emptyMap(),
) {
    companion object {
        fun default() = ShiroikumaUiModel()
    }

    private fun legacy(key: String): Long? = when (key) {
        "background" -> background
        "onBackground" -> onBackground
        "surface" -> surface
        "onSurface" -> onSurface
        "primary" -> primary
        "onPrimary" -> onPrimary
        "secondary" -> secondary
        "onSecondary" -> onSecondary
        "success" -> success
        "error" -> error
        "warning" -> warning
        "info" -> info
        else -> null
    }

    private fun withoutLegacy(key: String): ShiroikumaUiModel = when (key) {
        "background" -> copy(background = null)
        "onBackground" -> copy(onBackground = null)
        "surface" -> copy(surface = null)
        "onSurface" -> copy(onSurface = null)
        "primary" -> copy(primary = null)
        "onPrimary" -> copy(onPrimary = null)
        "secondary" -> copy(secondary = null)
        "onSecondary" -> copy(onSecondary = null)
        "success" -> copy(success = null)
        "error" -> copy(error = null)
        "warning" -> copy(warning = null)
        "info" -> copy(info = null)
        else -> this
    }

    /** The stored colour of a role, or null while it follows its default. */
    fun roleOverride(role: SkRole): Long? = roles[role.key] ?: legacy(role.key)

    /** Set a role, or — with null — send it back to its default. */
    fun withRole(role: SkRole, argb: Long?): ShiroikumaUiModel {
        val cleared = withoutLegacy(role.key)
        return cleared.copy(roles = if (argb == null) roles - role.key else roles + (role.key to argb))
    }

    /** Every role back to its default. */
    fun withoutRoles(): ShiroikumaUiModel = SkRole.entries
        .fold(this) { model, role -> model.withoutLegacy(role.key) }
        .copy(roles = emptyMap())

    /** The colours in force: every stored override over the role table's defaults. */
    fun palette(): SkPalette = SkPalette(
        buildMap {
            for (role in SkRole.entries) roleOverride(role)?.let { put(role.key, it) }
        }
    )
}

private fun <T> lensOf(
    get: (ShiroikumaUiModel) -> T,
    set: (ShiroikumaUiModel, T) -> ShiroikumaUiModel,
): Lens<ShiroikumaUiModel, T> = Lens(get, set)

class ShiroikumaUiSettings(
    dataStore: DataStore<ShiroikumaUiModel>,
) : ConfigBaseSettingsByJson<ShiroikumaUiModel>(dataStore) {
    val defaultsSeeded = from(lensOf({ it.defaultsSeeded }, { s, v -> s.copy(defaultsSeeded = v) }))
    val exportDir = from(lensOf({ it.exportDir }, { s, v -> s.copy(exportDir = v) }))
    val fontFile = from(lensOf({ it.fontFile }, { s, v -> s.copy(fontFile = v) }))
    val textSizeScale = from(lensOf({ it.textSizeScale }, { s, v -> s.copy(textSizeScale = v) }))
    val listItemSpacing = from(lensOf({ it.listItemSpacing }, { s, v -> s.copy(listItemSpacing = v) }))

    val sectionOrder = from(lensOf({ it.sectionOrder }, { s, v -> s.copy(sectionOrder = v) }))
    val sectionsOpen = from(lensOf({ it.sectionsOpen }, { s, v -> s.copy(sectionsOpen = v) }))

    val homeFoldOpen = from(lensOf({ it.homeFoldOpen }, { s, v -> s.copy(homeFoldOpen = v) }))
    val homeFoldAll = from(lensOf({ it.homeFoldAll }, { s, v -> s.copy(homeFoldAll = v) }))
    // null = never touched: the default pins apply
    val homePins = from(lensOf({ it.homePins }, { s, v -> s.copy(homePins = v) }))
    val homeGroupOrder = from(lensOf({ it.homeGroupOrder }, { s, v -> s.copy(homeGroupOrder = v) }))
    val homeChipOrder = from(lensOf({ it.homeChipOrder }, { s, v -> s.copy(homeChipOrder = v) }))
    val homeTypePinsAdded = from(lensOf({ it.homeTypePinsAdded }, { s, v -> s.copy(homeTypePinsAdded = v) }))

    val measures = from(lensOf({ it.measures }, { s, v -> s.copy(measures = v) }))
    val browserHistoryOn = from(lensOf({ it.browserHistoryOn }, { s, v -> s.copy(browserHistoryOn = v) }))
    val browserHistoryLimit = from(lensOf({ it.browserHistoryLimit }, { s, v -> s.copy(browserHistoryLimit = v) }))

    /** Back to the default order of groups and chips, and the default pins. */
    fun resetFilterOrder() {
        data.value = data.value.copy(homePins = null, homeGroupOrder = emptyList(), homeChipOrder = emptyList())
    }

    private val roleFlows = HashMap<SkRole, kotlinx.coroutines.flow.MutableStateFlow<Color?>>()

    /** The override of one role as a flow: null while the role follows its default. */
    fun role(role: SkRole) = roleFlows.getOrPut(role) {
        from(
            Lens(
                get = { model -> model.roleOverride(role)?.let { Color(it) } },
                set = { model, color -> model.withRole(role, color?.toArgb()?.toUInt()?.toLong()) },
            )
        )
    }

    fun resetAllRoles() {
        data.value = data.value.withoutRoles()
    }
}
