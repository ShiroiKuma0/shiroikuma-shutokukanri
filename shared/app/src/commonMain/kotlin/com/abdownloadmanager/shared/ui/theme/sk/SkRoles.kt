package com.abdownloadmanager.shared.ui.theme.sk

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.abdownloadmanager.shared.util.ui.MyColors

/*
 * 白い熊 取得管理 — the colour role table.
 *
 * Every colour the app shows is a role in this table. The two primaries are written here once,
 * as defaults; everything else either derives from another role or is a colour that carries a
 * meaning. A role follows its default until it is set on the UI page.
 */

// The two primaries.
private val YELLOW = Color(0xFFFFFF00)
private val BLACK = Color(0xFF000000)

// Colours that carry a meaning.
private val HEAVY_GREEN = Color(0xFF00A550)
private val HEAVY_BLUE = Color(0xFF0066FF)
private val LIGHT_BLUE = Color(0xFF00B0FF)
private val ORANGE = Color(0xFFFF8000)
private val ROSE = Color(0xFFFF3D7F)
private val RED = Color(0xFFFF0000)
private val DIM_GOLD = Color(0xFFC8C800)

/** What a section of the UI page is about, which decides the colour of its icon. */
enum class SkKind { BASE, CONTROLS, WORDS, FRAME, REACH, WARNING, FLASH }

/**
 * The top-level sections of the UI page. The order here is the default order: no two neighbours
 * share a [kind], and "App language" comes first.
 */
enum class SkSection(val key: String, val kind: SkKind, val title: SkText) {
    LANGUAGE("language", SkKind.WORDS, SkText("App language", "アプリの言語")),
    EXPORT("export", SkKind.REACH, SkText("Export / Import", "エクスポート / インポート")),
    FOUNDATION("foundation", SkKind.BASE, SkText("Foundation", "基本")),
    BUTTONS("buttons", SkKind.CONTROLS, SkText("Buttons", "ボタン")),
    TEXT("text", SkKind.WORDS, SkText("Text", "文字")),
    BARS("bars", SkKind.FRAME, SkText("Bars", "バー")),
    DIALOGS("dialogs", SkKind.REACH, SkText("Dialogs and sheets", "ダイアログとシート")),
    SWITCHES("switches", SkKind.CONTROLS, SkText("Switches", "スイッチ")),
    FIELDS("fields", SkKind.WORDS, SkText("Text fields", "入力欄")),
    LAYOUT("layout", SkKind.FRAME, SkText("Layout", "レイアウト")),
    MENUS("menus", SkKind.REACH, SkText("Menus", "メニュー")),
    MARKS("marks", SkKind.CONTROLS, SkText("Check boxes and radio buttons", "チェックボックスとラジオボタン")),
    PAGE("page", SkKind.BASE, SkText("This page", "このページ")),
    TOASTS("toasts", SkKind.FLASH, SkText("Messages and hints", "メッセージとヒント")),
    MAINTENANCE("maintenance", SkKind.WARNING, SkText("Maintenance", "保守"));

    val iconRole: SkRole
        get() = when (kind) {
            SkKind.BASE -> SkRole.SECTION_BASE
            SkKind.CONTROLS -> SkRole.SECTION_CONTROLS
            SkKind.WORDS -> SkRole.SECTION_WORDS
            SkKind.FRAME -> SkRole.SECTION_FRAME
            SkKind.REACH -> SkRole.SECTION_REACH
            SkKind.WARNING -> SkRole.SECTION_WARNING
            SkKind.FLASH -> SkRole.SECTION_FLASH
        }

    companion object {
        fun byKey(key: String) = entries.firstOrNull { it.key == key }
    }
}

/**
 * One colour role: where it is set ([section], under the optional sub-heading [group]), what it
 * is called, and what it shows until it is set.
 */
enum class SkRole(
    val key: String,
    val section: SkSection,
    val label: SkText,
    val group: SkText? = null,
    private val default: (SkPalette) -> Color,
) {
    // ---- foundation: what upstream's screens read through the theme ----
    BACKGROUND("background", SkSection.FOUNDATION, SkText("Background", "背景"), G_BASE, { BLACK }),
    TEXT("onBackground", SkSection.FOUNDATION, SkText("Text and icons", "文字とアイコン"), G_BASE, { YELLOW }),
    SURFACE("surface", SkSection.FOUNDATION, SkText("Surface", "表面"), G_SURFACE, { it[BACKGROUND] }),
    SURFACE_TEXT("onSurface", SkSection.FOUNDATION, SkText("Text on surfaces", "表面上の文字"), G_SURFACE, { it[TEXT] }),
    ACCENT("primary", SkSection.FOUNDATION, SkText("Accent", "アクセント"), G_ACCENT, { YELLOW }),
    ON_ACCENT("onPrimary", SkSection.FOUNDATION, SkText("Text on the accent", "アクセント上の文字"), G_ACCENT, { it[BACKGROUND] }),
    ACCENT2("secondary", SkSection.FOUNDATION, SkText("Second accent", "第二アクセント"), G_ACCENT, { it[ACCENT] }),
    ON_ACCENT2("onSecondary", SkSection.FOUNDATION, SkText("Text on the second accent", "第二アクセント上の文字"), G_ACCENT, { it[ON_ACCENT] }),
    SUCCESS("success", SkSection.FOUNDATION, SkText("Success", "成功"), G_STATUS, { HEAVY_GREEN }),
    ON_SUCCESS("onSuccess", SkSection.FOUNDATION, SkText("Text on success", "成功の上の文字"), G_STATUS, { it[BACKGROUND] }),
    ERROR("error", SkSection.FOUNDATION, SkText("Error", "エラー"), G_STATUS, { RED }),
    ON_ERROR("onError", SkSection.FOUNDATION, SkText("Text on error", "エラーの上の文字"), G_STATUS, { it[BACKGROUND] }),
    WARNING("warning", SkSection.FOUNDATION, SkText("Warning", "警告"), G_STATUS, { ORANGE }),
    ON_WARNING("onWarning", SkSection.FOUNDATION, SkText("Text on warning", "警告の上の文字"), G_STATUS, { it[BACKGROUND] }),
    INFO("info", SkSection.FOUNDATION, SkText("Information", "情報"), G_STATUS, { LIGHT_BLUE }),
    ON_INFO("onInfo", SkSection.FOUNDATION, SkText("Text on information", "情報の上の文字"), G_STATUS, { it[BACKGROUND] }),

    // ---- buttons ----
    BUTTON_FRAME("button_frame", SkSection.BUTTONS, SkText("Frame", "枠"), default = { it[ACCENT] }),
    BUTTON_TEXT("button_text", SkSection.BUTTONS, SkText("Label", "ラベル"), default = { it[TEXT] }),
    BUTTON_GROUND("button_ground", SkSection.BUTTONS, SkText("Ground", "地"), default = { it[BACKGROUND] }),
    BUTTON_MAIN_FRAME("button_main_frame", SkSection.BUTTONS, SkText("Frame of a main button", "主ボタンの枠"), default = { it[BUTTON_FRAME] }),
    BUTTON_MAIN_TEXT("button_main_text", SkSection.BUTTONS, SkText("Label of a main button", "主ボタンのラベル"), default = { it[BUTTON_TEXT] }),
    BUTTON_DELETE("button_delete", SkSection.BUTTONS, SkText("Button that deletes", "削除するボタン"), default = { it[ERROR] }),

    // ---- text ----
    TEXT_NOTE("text_note", SkSection.TEXT, SkText("Explanations", "説明文"), default = { DIM_GOLD }),

    // ---- bars ----
    BAR_TITLE("bar_title", SkSection.BARS, SkText("Title of a page", "ページの題"), default = { it[TEXT] }),

    // ---- dialogs and sheets ----
    DIALOG_GROUND("dialog_ground", SkSection.DIALOGS, SkText("Ground", "地"), default = { it[SURFACE] }),
    DIALOG_FRAME("dialog_frame", SkSection.DIALOGS, SkText("Frame", "枠"), default = { it[ACCENT] }),
    DIALOG_TITLE("dialog_title", SkSection.DIALOGS, SkText("Title", "題"), default = { it[SURFACE_TEXT] }),
    DIALOG_TEXT("dialog_text", SkSection.DIALOGS, SkText("Text", "本文"), default = { it[SURFACE_TEXT] }),

    // ---- switches ----
    SWITCH_ON("switch_on", SkSection.SWITCHES, SkText("Switched on", "入のとき"), default = { it[ACCENT] }),
    SWITCH_OFF("switch_off", SkSection.SWITCHES, SkText("Switched off", "切のとき"), default = { lerp(it[BACKGROUND], it[TEXT], 0.55f) }),

    // ---- text fields ----
    FIELD_GROUND("field_ground", SkSection.FIELDS, SkText("Ground", "地"), default = { it[SURFACE] }),
    FIELD_TEXT("field_text", SkSection.FIELDS, SkText("Text", "文字"), default = { it[SURFACE_TEXT] }),
    FIELD_FRAME("field_frame", SkSection.FIELDS, SkText("Frame", "枠"), default = { lerp(it[BACKGROUND], it[ACCENT], 0.7f) }),
    FIELD_FOCUS("field_focus", SkSection.FIELDS, SkText("Frame while typing", "入力中の枠"), default = { it[ACCENT] }),
    FIELD_CURSOR("field_cursor", SkSection.FIELDS, SkText("Cursor", "カーソル"), default = { it[ACCENT] }),

    // ---- menus ----
    MENU_LABEL("menu_label", SkSection.MENUS, SkText("Label", "ラベル"), default = { it[SURFACE_TEXT] }),
    MENU_FRAME("menu_frame", SkSection.MENUS, SkText("Frame of a row", "行の枠"), default = { it[ACCENT] }),
    MENU_DIVIDER("menu_divider", SkSection.MENUS, SkText("Divider", "区切り線"), default = { lerp(it[BACKGROUND], it[ACCENT], 0.7f) }),
    ICON_VIEW("icon_view", SkSection.MENUS, SkText("Views, opens, settings", "見る・開く・設定"), G_ICONS, { it[ACCENT] }),
    ICON_CONNECT("icon_connect", SkSection.MENUS, SkText("Downloads, starts, refreshes", "取得・開始・更新"), G_ICONS, { HEAVY_GREEN }),
    ICON_WRITE("icon_write", SkSection.MENUS, SkText("Adds, edits", "追加・編集"), G_ICONS, { HEAVY_BLUE }),
    ICON_PLACE("icon_place", SkSection.MENUS, SkText("Files and places", "ファイルと場所"), G_ICONS, { LIGHT_BLUE }),
    ICON_SHARE("icon_share", SkSection.MENUS, SkText("Copies, shares, exports", "コピー・共有・書き出し"), G_ICONS, { ORANGE }),
    ICON_BLOCK("icon_block", SkSection.MENUS, SkText("Pauses, stops, locks", "一時停止・停止・ロック"), G_ICONS, { ROSE }),
    ICON_DELETE("icon_delete", SkSection.MENUS, SkText("Deletes, removes", "削除・取り除く"), G_ICONS, { RED }),

    // ---- check boxes and radio buttons ----
    CHECK_ON("check_on", SkSection.MARKS, SkText("Checked box", "チェックあり"), default = { it[ACCENT] }),
    CHECK_MARK("check_mark", SkSection.MARKS, SkText("Tick in the box", "チェック印"), default = { it[ON_ACCENT] }),
    CHECK_OFF("check_off", SkSection.MARKS, SkText("Empty box", "チェックなし"), default = { it[SWITCH_OFF] }),
    RADIO_ON("radio_on", SkSection.MARKS, SkText("Chosen radio button", "選択中のラジオボタン"), default = { it[ACCENT] }),
    RADIO_OFF("radio_off", SkSection.MARKS, SkText("Other radio buttons", "ほかのラジオボタン"), default = { it[SWITCH_OFF] }),

    // ---- this page ----
    PAGE_HEADING("page_heading", SkSection.PAGE, SkText("Headings", "見出し"), default = { it[ACCENT] }),
    PAGE_LABEL("page_label", SkSection.PAGE, SkText("Row labels", "行のラベル"), default = { it[TEXT] }),
    PAGE_NOTE("page_note", SkSection.PAGE, SkText("Explanations and the left rule", "説明文と左の罫線"), default = { it[TEXT_NOTE] }),
    PAGE_VALUE("page_value", SkSection.PAGE, SkText("Values", "値"), default = { it[TEXT] }),
    PAGE_DIVIDER("page_divider", SkSection.PAGE, SkText("Line between sections", "区分の間の線"), default = { lerp(it[BACKGROUND], it[ACCENT], 0.7f) }),
    PAGE_PILL_FRAME("page_pill_frame", SkSection.PAGE, SkText("Frame of an action", "操作の枠"), default = { it[BUTTON_FRAME] }),
    PAGE_PILL_TEXT("page_pill_text", SkSection.PAGE, SkText("Label of an action", "操作のラベル"), default = { it[BUTTON_TEXT] }),
    PAGE_CHIP_FRAME("page_chip_frame", SkSection.PAGE, SkText("Frame of an index chip", "索引チップの枠"), default = { it[ACCENT] }),
    PAGE_CHIP_TEXT("page_chip_text", SkSection.PAGE, SkText("Label of an index chip", "索引チップのラベル"), default = { it[TEXT] }),
    PAGE_SWATCH_FRAME("page_swatch_frame", SkSection.PAGE, SkText("Ring round a colour", "色見本の輪"), default = { lerp(it[BACKGROUND], it[TEXT], 0.55f) }),
    PAGE_SLIDER("page_slider", SkSection.PAGE, SkText("Slider", "スライダー"), default = { it[ACCENT] }),
    PAGE_SLIDER_TRACK("page_slider_track", SkSection.PAGE, SkText("Track of a slider", "スライダーの軌道"), default = { lerp(it[BACKGROUND], it[ACCENT], 0.35f) }),
    SECTION_BASE("section_base", SkSection.PAGE, SkText("The base and its settings", "基本とその設定"), G_SECTIONS, { it[ACCENT] }),
    SECTION_CONTROLS("section_controls", SkSection.PAGE, SkText("Controls", "操作するもの"), G_SECTIONS, { HEAVY_GREEN }),
    SECTION_WORDS("section_words", SkSection.PAGE, SkText("Words, written and read", "言葉（書く・読む）"), G_SECTIONS, { LIGHT_BLUE }),
    SECTION_FRAME("section_frame", SkSection.PAGE, SkText("The frame and its boxes", "枠組みと箱"), G_SECTIONS, { HEAVY_BLUE }),
    SECTION_REACH("section_reach", SkSection.PAGE, SkText("The app reaches out", "アプリからの働きかけ"), G_SECTIONS, { ORANGE }),
    SECTION_WARNING("section_warning", SkSection.PAGE, SkText("Warning", "警告"), G_SECTIONS, { RED }),
    SECTION_FLASH("section_flash", SkSection.PAGE, SkText("A brief flash", "一瞬の知らせ"), G_SECTIONS, { ROSE }),

    // ---- messages and hints ----
    TOAST_GROUND("toast_ground", SkSection.TOASTS, SkText("Ground", "地"), default = { it[SURFACE] }),
    TOAST_FRAME("toast_frame", SkSection.TOASTS, SkText("Frame", "枠"), default = { it[ACCENT] }),
    TOAST_TEXT("toast_text", SkSection.TOASTS, SkText("Text", "文字"), default = { it[SURFACE_TEXT] });

    fun defaultIn(palette: SkPalette): Color = default(palette)

    companion object {
        fun byKey(key: String) = entries.firstOrNull { it.key == key }
    }
}

private val G_BASE get() = SkText("Ground and text", "地と文字")
private val G_SURFACE get() = SkText("Surfaces", "表面")
private val G_ACCENT get() = SkText("Accent", "アクセント")
private val G_STATUS get() = SkText("Status colours", "状態色")
private val G_ICONS get() = SkText("Icons, by what a row does", "アイコン（行の働き別）")
private val G_SECTIONS get() = SkText("Section icons of this page", "このページの区分アイコン")

/** What a row does — which decides the colour of its icon. */
enum class SkIconRole(val role: SkRole) {
    VIEW(SkRole.ICON_VIEW),
    CONNECT(SkRole.ICON_CONNECT),
    WRITE(SkRole.ICON_WRITE),
    PLACE(SkRole.ICON_PLACE),
    SHARE(SkRole.ICON_SHARE),
    BLOCK(SkRole.ICON_BLOCK),
    DELETE(SkRole.ICON_DELETE),
}

/**
 * The colours in force: every role's stored override, or its default. [overrides] maps a role's
 * key to ARGB.
 */
class SkPalette(val overrides: Map<String, Long> = emptyMap()) {
    private val resolved = HashMap<SkRole, Color>()

    operator fun get(role: SkRole): Color = resolved[role] ?: run {
        val color = overrides[role.key]?.let { Color(it) } ?: role.defaultIn(this)
        resolved[role] = color
        color
    }

    fun isSet(role: SkRole) = overrides.containsKey(role.key)

    /** The role's default with the other overrides in force. */
    fun defaultOf(role: SkRole): Color = role.defaultIn(this)

    /** Upstream's theme, every entry fed from a foundation role. */
    fun toMyColors() = MyColors(
        id = THEME_ID,
        name = "白い熊",
        primary = this[SkRole.ACCENT],
        primaryVariant = this[SkRole.ACCENT],
        onPrimary = this[SkRole.ON_ACCENT],
        secondary = this[SkRole.ACCENT2],
        secondaryVariant = this[SkRole.ACCENT2],
        onSecondary = this[SkRole.ON_ACCENT2],
        background = this[SkRole.BACKGROUND],
        onBackground = this[SkRole.TEXT],
        surface = this[SkRole.SURFACE],
        onSurface = this[SkRole.SURFACE_TEXT],
        error = this[SkRole.ERROR],
        onError = this[SkRole.ON_ERROR],
        success = this[SkRole.SUCCESS],
        onSuccess = this[SkRole.ON_SUCCESS],
        warning = this[SkRole.WARNING],
        onWarning = this[SkRole.ON_WARNING],
        info = this[SkRole.INFO],
        onInfo = this[SkRole.ON_INFO],
        isLight = this[SkRole.BACKGROUND].luminanceIsLight(),
    )

    companion object {
        const val THEME_ID = "shiroikuma"
        val Default = SkPalette()
    }
}

private fun Color.luminanceIsLight() = (0.299f * red + 0.587f * green + 0.114f * blue) > 0.5f

val LocalSkPalette = compositionLocalOf { SkPalette.Default }

/** The colour of [role] where this is composed. */
@Composable
@ReadOnlyComposable
fun skColor(role: SkRole): Color = LocalSkPalette.current[role]
