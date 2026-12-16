package com.abdownloadmanager.android.pages.shiroikumaui

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.abdownloadmanager.android.ui.configurable.ConfigurableSheet
import com.abdownloadmanager.android.ui.page.FooterFade
import com.abdownloadmanager.android.ui.page.PageHeader
import com.abdownloadmanager.android.ui.page.PageTitle
import com.abdownloadmanager.android.ui.page.PageUi
import com.abdownloadmanager.android.ui.page.createAlphaForHeader
import com.abdownloadmanager.android.util.ShiroikumaFonts
import com.abdownloadmanager.android.util.SkS
import com.abdownloadmanager.resources.Res
import com.abdownloadmanager.shared.ui.theme.sk.LocalSkPalette
import com.abdownloadmanager.shared.ui.theme.sk.SK_FRAME_MAIN
import com.abdownloadmanager.shared.ui.theme.sk.SK_FRAME_REGULAR
import com.abdownloadmanager.shared.ui.theme.sk.SkIconRole
import com.abdownloadmanager.shared.ui.theme.sk.SkIcons
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import com.abdownloadmanager.shared.ui.theme.sk.SkSection
import com.abdownloadmanager.shared.ui.theme.sk.SkSwitchShape
import com.abdownloadmanager.shared.ui.theme.sk.SkText
import com.abdownloadmanager.shared.ui.theme.sk.skColor
import com.abdownloadmanager.shared.ui.widget.Text
import com.abdownloadmanager.shared.ui.widget.TransparentIconActionButton
import com.abdownloadmanager.shared.util.ui.VerticalScrollableContent
import com.abdownloadmanager.shared.util.ui.icon.MyIcons
import com.abdownloadmanager.shared.util.ui.theme.myTextSizes
import com.abdownloadmanager.shared.util.ui.widget.MyIcon
import ir.amirab.util.compose.IconSource
import ir.amirab.util.compose.asStringSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/*
 * The 白い熊 取得管理 UI page: a folding accordion with a draggable chip index on top.
 *
 *  - the link to the app's own settings, as the first, thick pill;
 *  - the index: one small chip per section, in the section's order (SkChipIndex.kt);
 *  - the sections, every one folded by default. A heading carries its section's icon in the
 *    section's colour — the same pair as its chip — and › when folded, ⌄ when open.
 *
 * Rows: one that does something is an outlined pill hugging its label, its explanation beneath;
 * one that holds a control stays plain. Every row has an icon coloured by what the row does and
 * sized by its label, and no more than 2 dp above and below.
 */

private val PAGE_INSET = 16.dp
private val LEVEL_STEP = 18.dp
private val ROW_PADDING = 2.dp

/** The icon of a section — on its heading and on its chip alike. */
internal fun SkSection.icon(): IconSource = when (this) {
    SkSection.LANGUAGE -> MyIcons.language
    SkSection.EXPORT -> MyIcons.share
    SkSection.FOUNDATION -> MyIcons.appearance
    SkSection.DOWNLOAD_LIST -> MyIcons.download
    SkSection.FILTERS -> MyIcons.search
    SkSection.BROWSER -> MyIcons.earth
    SkSection.BUTTONS -> SkIcons.pill
    SkSection.TEXT -> MyIcons.alphabet
    SkSection.BARS -> SkIcons.bar
    SkSection.DIALOGS -> SkIcons.dialog
    SkSection.SWITCHES -> SkIcons.toggle
    SkSection.FIELDS -> SkIcons.field
    SkSection.LAYOUT -> SkIcons.layout
    SkSection.MENUS -> MyIcons.menu
    SkSection.MARKS -> MyIcons.check
    SkSection.PAGE -> MyIcons.settings
    SkSection.TOASTS -> SkIcons.toast
    SkSection.MAINTENANCE -> SkIcons.spanner
}

/**
 * The sections in their stored order. One the stored order does not know keeps its default
 * place after the known ones — except "App language", which goes first: nothing dragged it
 * anywhere yet. Once it is in the stored order it stays where it was put.
 */
internal fun orderedSections(stored: List<String>): List<SkSection> {
    val known = stored.mapNotNull { SkSection.byKey(it) }.distinct()
    val unknown = SkSection.entries.filter { it !in known }
    val (language, rest) = unknown.partition { it == SkSection.LANGUAGE }
    return language + known + rest
}

/** 1.25 × the label's text size, and never under 18 dp where [floor] is asked for. */
@Composable
internal fun skIconSize(fontSize: TextUnit, floor: Boolean = true): Dp {
    val scaled = with(LocalDensity.current) { (fontSize * 1.25f).toDp() }
    return if (floor && scaled < 18.dp) 18.dp else scaled
}

@Composable
fun ShiroikumaUiPage(
    component: ShiroikumaUiComponent,
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var pageContentPaddingValues by remember {
        mutableStateOf(PaddingValues())
    }
    val topPadding = pageContentPaddingValues.calculateTopPadding()
    val bottomPadding = pageContentPaddingValues.calculateBottomPadding()
    val density = LocalDensity.current
    val storedOrder by component.sectionOrder.collectAsState()
    val openKeys by component.sectionsOpen.collectAsState()
    val sections = remember(storedOrder) { orderedSections(storedOrder) }
    val headerTops = remember { HashMap<SkSection, Int>() }

    PageUi(
        header = {
            val backDispatcher = LocalOnBackPressedDispatcherOwner.current
            PageHeader(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        skColor(SkRole.BACKGROUND).copy(
                            createAlphaForHeader(
                                scrollState.value.toFloat(),
                                density.run { topPadding.toPx() },
                            ) * 0.75f
                        )
                    )
                    .statusBarsPadding(),
                leadingIcon = {
                    TransparentIconActionButton(
                        icon = MyIcons.back,
                        contentDescription = Res.string.back.asStringSource(),
                        onClick = {
                            backDispatcher?.onBackPressedDispatcher?.onBackPressed()
                        }
                    )
                },
                headerTitle = {
                    PageTitle(SkS.uiPageTitle.text())
                },
            )
        },
        footer = {
            Spacer(Modifier.navigationBarsPadding())
        }
    ) { params ->
        pageContentPaddingValues = params.paddingValues
        Box {
            VerticalScrollableContent(
                scrollState,
                Modifier.fillMaxSize()
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp),
                ) {
                    Spacer(Modifier.height(topPadding))
                    // the link to the app's own settings: the first, thick pill
                    ActionRow(
                        title = SkS.appSettings.text(),
                        description = SkS.appSettingsDesc.text(),
                        icon = MyIcons.settings,
                        role = SkIconRole.VIEW,
                        main = true,
                        opens = true,
                        onClick = component::openAppSettings,
                    )
                    SkChipIndex(
                        sections = sections,
                        onJump = { section ->
                            component.setSectionOpen(section, true)
                            scope.launch {
                                val top = headerTops[section] ?: 0
                                val bar = with(density) { topPadding.roundToPx() }
                                scrollState.animateScrollTo((top - bar).coerceAtLeast(0))
                            }
                        },
                        onReorder = component::setSectionOrder,
                    )
                    for (section in sections) {
                        key(section) {
                            val open = section.key in openKeys
                            SectionHeader(
                                section = section,
                                open = open,
                                modifier = Modifier.onGloballyPositioned {
                                    headerTops[section] = it.positionInParent().y.roundToInt()
                                },
                                onClick = { component.setSectionOpen(section, !open) },
                            )
                            // a folded section's rows are not built at all
                            if (open) SectionContent(section, component)
                        }
                    }
                }
            }
            FooterFade(bottomPadding)
        }
    }

    val showPanel by component.showExportImportPanel.collectAsState()
    if (showPanel) {
        ExportImportSheet(component)
    }
    val infoDialog by component.infoDialog.collectAsState()
    infoDialog?.let {
        ExportImportInfoDialog(it, component)
    }
    val confirmDialog by component.confirmDialog.collectAsState()
    confirmDialog?.let {
        ShiroikumaConfirmDialog(it, onDismiss = component::dismissConfirmDialog)
    }
}

// ------------------------------------------------------------------------ sections

@Composable
private fun SectionContent(section: SkSection, component: ShiroikumaUiComponent) {
    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        when (section) {
            SkSection.LANGUAGE -> LanguageRows(component)
            SkSection.EXPORT -> ExportRows(component)
            SkSection.TEXT -> TextRows(component)
            SkSection.LAYOUT -> LayoutRows(component)
            SkSection.MAINTENANCE -> MaintenanceRows(component)
            SkSection.FILTERS -> MeasureRows(component)
            SkSection.BROWSER -> BrowserRows(component)
            else -> {}
        }
        RoleRows(section, component)
    }
}

@Composable
private fun LanguageRows(component: ShiroikumaUiComponent) {
    val manager = component.languageManager
    // re-read when the stored language changes
    val stored by manager.selectedLanguageInStorage.collectAsState()
    var showPicker by remember { mutableStateOf(false) }
    val current = remember(stored) { SkLanguage.currentName(manager) } ?: SkS.languageSystem.text()
    ActionRow(
        title = SkS.languageRow.text().format(current),
        description = SkS.languageRowDesc.text(),
        icon = MyIcons.language,
        role = SkIconRole.VIEW,
        main = true,
        opens = true,
        onClick = { showPicker = true },
    )
    if (showPicker) {
        SkLanguageDialog(manager, onDismiss = { showPicker = false })
    }
}

@Composable
private fun ExportRows(component: ShiroikumaUiComponent) {
    val status by component.latestExportStatus.collectAsState()
    ActionRow(
        title = SkS.exportImportOpen.text(),
        description = SkS.exportImportDesc.text(),
        status = status,
        icon = MyIcons.share,
        role = SkIconRole.SHARE,
        main = true,
        opens = true,
        onClick = component::openExportImport,
    )
    ToggleRow(
        title = SkS.autoExport.text(),
        description = SkS.autoExportDesc.text(),
        icon = MyIcons.refresh,
        role = SkIconRole.CONNECT,
        flow = component.automationEnabled,
    )
    ToggleRow(
        title = SkS.requireToken.text(),
        description = SkS.requireTokenDesc.text(),
        icon = MyIcons.lock,
        role = SkIconRole.BLOCK,
        flow = component.automationRequireToken,
    )
    // the token rows are shown only while a token is asked for at all
    val requireToken by component.automationRequireToken.collectAsState()
    if (requireToken) {
        val token by component.automationTokenStatus.collectAsState()
        ActionRow(
            title = SkS.copyToken.text(),
            description = SkS.copyTokenDesc.text(),
            status = token,
            icon = MyIcons.copy,
            role = SkIconRole.SHARE,
            onClick = component::copyAutomationToken,
        )
        ActionRow(
            title = SkS.regenerate.text(),
            description = SkS.regenerateDesc.text(),
            icon = MyIcons.refresh,
            role = SkIconRole.DELETE,
            destructive = true,
            onClick = component::askRegenerateAutomationToken,
        )
    }
}

@Composable
private fun TextRows(component: ShiroikumaUiComponent) {
    val fontFile by component.fontFile.collectAsState()
    var showFonts by remember { mutableStateOf(false) }
    ValueRow(
        title = SkS.font.text(),
        description = SkS.fontDesc.text(),
        value = ShiroikumaFonts.displayName(fontFile),
        icon = MyIcons.alphabet,
        onClick = { showFonts = true },
    )
    SkFontSheet(
        isOpened = showFonts,
        value = fontFile,
        onPick = { component.fontFile.value = it },
        onDismiss = { showFonts = false },
    )
    ChoiceRow(
        title = SkS.textSize.text(),
        description = SkS.textSizeDesc.text(),
        icon = MyIcons.alphabet,
        flow = component.textSizeScale,
        options = listOf(0.8f, 0.9f, 1f, 1.1f, 1.25f, 1.5f),
        label = { "${(it * 100).roundToInt()}%" },
    )
}

@Composable
private fun LayoutRows(component: ShiroikumaUiComponent) {
    ChoiceRow(
        title = SkS.uiScale.text(),
        description = SkS.uiScaleDesc.text(),
        icon = MyIcons.search,
        flow = component.uiScale,
        options = listOf(0.8f, 0.9f, 1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f),
        label = { "${(it * 100).roundToInt()}%" },
    )
    val spacing by component.listItemSpacing.collectAsState()
    ExplainedRow(
        title = SkS.itemSpacing.text(),
        description = SkS.itemSpacingDesc.text(),
        icon = SkIcons.layout,
        role = SkIconRole.VIEW,
        trailing = { ValueText("$spacing dp") },
    ) {
        SkValueSlider(
            value = spacing,
            min = 0,
            max = 32,
            onChange = { component.listItemSpacing.value = it },
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, end = 4.dp),
        )
    }
}

/** The browser's history: recorded or not, how many visits are kept. */
@Composable
private fun BrowserRows(component: ShiroikumaUiComponent) {
    ToggleRow(
        title = SkS.historyOn.text(),
        description = SkS.historyOnDesc.text(),
        icon = MyIcons.clock,
        role = SkIconRole.VIEW,
        flow = component.browserHistoryOn,
    )
    ChoiceRow(
        title = SkS.historyLimit.text(),
        description = SkS.historyLimitDesc.text(),
        icon = MyIcons.data,
        flow = component.browserHistoryLimit,
        options = listOf(100, 250, 500, 1000, 2500, 5000),
        label = { "$it" },
    )
}

/** The filters' measures: a slider each, ↺ back to the default when changed. */
@Composable
private fun MeasureRows(component: ShiroikumaUiComponent) {
    val stored by component.measures.collectAsState()
    SubHeader(SkS.measures.text())
    for (m in com.abdownloadmanager.android.storage.SkMeasure.entries) {
        key(m) {
            val steps = stored[m.key] ?: m.default
            ExplainedRow(
                title = m.label.text(),
                description = null,
                icon = SkIcons.layout,
                role = SkIconRole.VIEW,
                level = 1,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (m.key in stored) {
                            Text(
                                "↺",
                                color = skColor(SkRole.PAGE_VALUE),
                                modifier = Modifier
                                    .clickable(onClickLabel = SkS.resetOne.text()) { component.setMeasure(m, null) }
                                    .padding(horizontal = 8.dp),
                            )
                        }
                        ValueText(m.label(steps))
                    }
                },
            ) {
                SkValueSlider(
                    value = steps,
                    min = m.min,
                    max = m.max,
                    onChange = { component.setMeasure(m, it) },
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, end = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun MaintenanceRows(component: ShiroikumaUiComponent) {
    ActionRow(
        title = SkS.resetOrder.text(),
        description = SkS.resetOrderDesc.text(),
        icon = MyIcons.undo,
        role = SkIconRole.CONNECT,
        onClick = component::resetSectionOrder,
    )
    ActionRow(
        title = SkS.resetFilterOrder.text(),
        description = SkS.resetFilterOrderDesc.text(),
        icon = MyIcons.undo,
        role = SkIconRole.CONNECT,
        onClick = component::resetFilterOrder,
    )
    ActionRow(
        title = SkS.resetColours.text(),
        description = SkS.resetColoursDesc.text(),
        icon = MyIcons.clear,
        role = SkIconRole.DELETE,
        destructive = true,
        onClick = component::askResetAllColours,
    )
}

/** The colour roles that belong to [section], under their sub-headings. */
@Composable
private fun RoleRows(section: SkSection, component: ShiroikumaUiComponent) {
    val roles = remember(section) { SkRole.entries.filter { it.section == section } }
    var lastGroup: SkText? = null
    for (role in roles) {
        val group = role.group
        if (group != null && group.en != lastGroup?.en) {
            SubHeader(group.text())
        }
        lastGroup = group
        key(role) { RoleRow(role, component, level = if (group != null) 1 else 0) }
    }
}

// ------------------------------------------------------------------------ headings

/**
 * A section's heading: the line above it, its icon in the section's colour, the bold title with
 * an underline as wide as the words, and › folded or ⌄ open. A tap folds or unfolds; the line
 * and the heading stay either way.
 */
@Composable
private fun SectionHeader(
    section: SkSection,
    open: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val heading = skColor(SkRole.PAGE_HEADING)
    val fontSize = myTextSizes.xl
    val iconSize = skIconSize(fontSize)
    val hairline = with(LocalDensity.current) { 1.toDp() }
    val state = (if (open) SkS.sectionOpen else SkS.sectionFolded).text()
    Column(modifier.fillMaxWidth()) {
        Spacer(Modifier.fillMaxWidth().height(hairline).background(skColor(SkRole.PAGE_DIVIDER)))
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .semantics { stateDescription = state }
                .padding(horizontal = PAGE_INSET, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MyIcon(section.icon(), null, Modifier.size(iconSize), tint = skColor(section.iconRole))
            Spacer(Modifier.width(iconSize / 2))
            // IntrinsicSize.Max, never Min: Min measures Japanese at one character per line
            Column(Modifier.width(IntrinsicSize.Max)) {
                Text(
                    section.title.text(),
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    color = heading,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.fillMaxWidth().padding(top = 2.dp).height(2.5.dp).background(heading))
            }
            Spacer(Modifier.weight(1f))
            Text(
                if (open) "⌄" else "›",
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = heading,
            )
        }
    }
}

/** One level under a section: bold, underlined as wide as its words, its rows one step in. */
@Composable
private fun SubHeader(title: String) {
    val heading = skColor(SkRole.PAGE_HEADING)
    Column(
        Modifier
            .padding(start = PAGE_INSET + LEVEL_STEP, top = 6.dp, bottom = 2.dp)
            .width(IntrinsicSize.Max)
    ) {
        Text(title, fontSize = myTextSizes.base, fontWeight = FontWeight.Bold, color = heading, maxLines = 1, softWrap = false)
        Spacer(Modifier.fillMaxWidth().padding(top = 1.dp).height(1.5.dp).background(heading))
    }
}

// ------------------------------------------------------------------------ rows

private fun rowIndent(level: Int) = PAGE_INSET + LEVEL_STEP * (level + 1)

/** A row's icon, in a box as tall as the label's first line, with half its width as the gap. */
@Composable
private fun RowIcon(icon: IconSource, color: Color, fontSize: TextUnit) {
    val size = skIconSize(fontSize)
    val line = with(LocalDensity.current) { (fontSize * 1.4f).toDp() }
    Box(
        Modifier.padding(end = size / 2).size(width = size, height = if (line > size) line else size),
        contentAlignment = Alignment.Center,
    ) {
        MyIcon(icon, null, Modifier.size(size), tint = color)
    }
}

/** The width [RowIcon] takes with its gap — the indent of what sits under an icon row's label. */
@Composable
private fun rowIconGutter(fontSize: TextUnit) = skIconSize(fontSize) * 1.5f

/** The thin dim-gold rule down the left edge of a row that carries an explanation. */
@Composable
private fun Modifier.leftRule(): Modifier {
    val color = skColor(SkRole.PAGE_NOTE)
    return drawBehind { drawRect(color, size = Size(2.dp.toPx(), size.height)) }.padding(start = 10.dp)
}

@Composable
private fun Note(text: String, gutter: Dp, warning: Boolean = false) {
    Text(
        text,
        fontSize = myTextSizes.sm,
        color = if (warning) skColor(SkRole.ERROR) else skColor(SkRole.PAGE_NOTE),
        modifier = Modifier.padding(start = gutter, top = 2.dp),
    )
}

@Composable
private fun ValueText(text: String) {
    Text(text, fontSize = myTextSizes.base, color = skColor(SkRole.PAGE_VALUE), maxLines = 1)
}

/**
 * A row that does something when tapped: an outlined pill as wide as its label, never stretched
 * and never filled, its icon inside at the left, its explanation beneath. The pill alone is the
 * touch target.
 *
 * @param main The main action of its section: 3 dp frame and a bold label. Any other: 1.25 dp.
 * @param opens It opens a screen, a picker or a panel: a › inside the pill at its right end.
 * @param destructive It deletes or resets: frame, icon and label take the delete colour.
 * @param status A live line under the explanation, and whether it is a warning.
 */
@Composable
private fun ActionRow(
    title: String,
    description: String?,
    icon: IconSource,
    role: SkIconRole,
    level: Int = 0,
    main: Boolean = false,
    opens: Boolean = false,
    destructive: Boolean = false,
    status: Pair<String, Boolean>? = null,
    onClick: () -> Unit,
) {
    val delete = skColor(SkRole.BUTTON_DELETE)
    val frame = if (destructive) delete else skColor(SkRole.PAGE_PILL_FRAME)
    val label = if (destructive) delete else skColor(SkRole.PAGE_PILL_TEXT)
    val iconColor = if (destructive) delete else skColor(role.role)
    val fontSize = myTextSizes.base
    val weight = if (main) FontWeight.Bold else null
    val inset = 14.dp
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = rowIndent(level), end = PAGE_INSET, top = ROW_PADDING + 1.dp, bottom = ROW_PADDING + 1.dp)
            .then(if (description != null) Modifier.leftRule() else Modifier)
    ) {
        Row(
            Modifier
                .clip(CircleShape)
                .border(if (main) SK_FRAME_MAIN else SK_FRAME_REGULAR, frame, CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = inset, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowIcon(icon, iconColor, fontSize)
            Text(title, fontSize = fontSize, fontWeight = weight, color = label)
            if (opens) {
                Spacer(Modifier.width(8.dp))
                Text("›", fontSize = fontSize, fontWeight = weight, color = label)
            }
        }
        // aligned with the label's text, not with the pill's edge
        val gutter = inset + rowIconGutter(fontSize)
        if (description != null) Note(description, gutter)
        if (status != null && status.first.isNotEmpty()) Note(status.first, gutter, warning = status.second)
    }
}

/**
 * A row with an explanation that is not an action: bold label, dim-gold explanation, the left
 * rule down the whole item. [trailing] sits at the right of the label; [below] under the text.
 */
@Composable
private fun ExplainedRow(
    title: String,
    description: String?,
    icon: IconSource,
    role: SkIconRole,
    modifier: Modifier = Modifier,
    level: Int = 0,
    trailing: @Composable () -> Unit = {},
    below: @Composable ColumnScope.() -> Unit = {},
) {
    val fontSize = myTextSizes.base
    Column(
        modifier
            .fillMaxWidth()
            .padding(start = rowIndent(level), end = PAGE_INSET, top = ROW_PADDING, bottom = ROW_PADDING)
            .then(if (description != null) Modifier.leftRule() else Modifier)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowIcon(icon, skColor(role.role), fontSize)
            Text(
                title,
                Modifier.weight(1f).padding(end = 8.dp),
                fontSize = fontSize,
                fontWeight = if (description != null) FontWeight.Bold else null,
                color = skColor(SkRole.PAGE_LABEL),
            )
            trailing()
        }
        if (description != null) Note(description, rowIconGutter(fontSize))
        below()
    }
}

/** A switch row: plain, the whole row the touch target, the outlined switch at the right. */
@Composable
private fun ToggleRow(
    title: String,
    description: String?,
    icon: IconSource,
    role: SkIconRole,
    flow: MutableStateFlow<Boolean>,
) {
    val checked by flow.collectAsState()
    ExplainedRow(
        title = title,
        description = description,
        icon = icon,
        role = role,
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = { flow.value = it }),
        trailing = { SkSwitchShape(checked) },
    )
}

/** A row whose value opens a picker: plain, the value at the right. */
@Composable
private fun ValueRow(
    title: String,
    description: String?,
    value: String,
    icon: IconSource,
    onClick: () -> Unit,
) {
    ExplainedRow(
        title = title,
        description = description,
        icon = icon,
        role = SkIconRole.VIEW,
        modifier = Modifier.clickable(onClick = onClick),
        trailing = { ValueText(value) },
    )
}

/** A value row over a short list of choices, picked in a sheet. */
@Composable
private fun <T> ChoiceRow(
    title: String,
    description: String?,
    icon: IconSource,
    flow: MutableStateFlow<T>,
    options: List<T>,
    label: (T) -> String,
) {
    val current by flow.collectAsState()
    var opened by remember { mutableStateOf(false) }
    ValueRow(title, description, label(current), icon) { opened = true }
    ConfigurableSheet(
        title = title.asStringSource(),
        isOpened = opened,
        onDismiss = { opened = false },
    ) {
        // a list of pure choices: a mark and a label, no icons
        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            for (option in options) {
                val selected = option == current
                val ring = skColor(if (selected) SkRole.RADIO_ON else SkRole.RADIO_OFF)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            flow.value = option
                            opened = false
                        }
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(18.dp).border(2.dp, ring, CircleShape), contentAlignment = Alignment.Center) {
                        if (selected) Box(Modifier.size(8.dp).background(ring, CircleShape))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        label(option),
                        fontSize = myTextSizes.base,
                        fontWeight = if (selected) FontWeight.Bold else null,
                        color = skColor(SkRole.DIALOG_TEXT),
                    )
                }
            }
        }
    }
}

/**
 * One colour role: its label, a ↺ while it is set — which sends it back to its default — and
 * its swatch. A tap opens the colour picker.
 */
@Composable
private fun RoleRow(role: SkRole, component: ShiroikumaUiComponent, level: Int) {
    val flow = remember(role) { component.role(role) }
    val override by flow.collectAsState()
    val color = LocalSkPalette.current[role]
    var opened by remember { mutableStateOf(false) }
    val fontSize = myTextSizes.base
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { opened = true }
            .padding(start = rowIndent(level), end = PAGE_INSET, top = ROW_PADDING, bottom = ROW_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(SkIcons.drop, skColor(SkRole.ICON_VIEW), fontSize)
        Text(
            role.label.text(),
            Modifier.weight(1f).padding(end = 8.dp),
            fontSize = fontSize,
            color = skColor(SkRole.PAGE_LABEL),
        )
        if (override != null) {
            Text(
                "↺",
                fontSize = myTextSizes.lg,
                color = skColor(SkRole.PAGE_LABEL),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = SkS.colourResetOne.text()) { flow.value = null }
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
        SkColorSwatch(color, 28.dp)
    }
    if (opened) {
        SkColorSheet(
            title = role.label.text(),
            isOpened = true,
            initial = color,
            onPick = { flow.value = it },
            onReset = { flow.value = null },
            onDismiss = { opened = false },
        )
    }
}
