package com.abdownloadmanager.android.pages.home.sk

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abdownloadmanager.android.pages.home.HomeComponent
import com.abdownloadmanager.android.pages.home.sections.sort.DownloadSortBy
import com.abdownloadmanager.android.storage.ShiroikumaUiSettings
import com.abdownloadmanager.android.util.SkS
import com.abdownloadmanager.resources.Res
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import com.abdownloadmanager.shared.ui.theme.sk.skColor
import com.abdownloadmanager.shared.ui.widget.Text
import ir.amirab.downloader.monitor.IDownloadItemState
import ir.amirab.downloader.queue.queueModelsFlow
import ir.amirab.util.compose.resources.myStringResource

/** Where a download sits in the list as drawn (headings and the fold-under included). */
class SkListIndex {
    var of: (Long) -> Int? = { null }
}

/**
 * 白い熊: the main screen's body — the fixed head (search, share bar, filter row), then the
 * list: the fold-under first (so it scrolls away with the list), the date headings while sorted
 * by date added, and the rows.
 */
@Composable
fun SkHomeBody(
    component: HomeComponent,
    downloadList: List<IDownloadItemState>,
    selectionList: List<Long>,
    lazyListState: LazyListState,
    topPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp,
    listIndex: SkListIndex,
    modifier: Modifier = Modifier,
) {
    val ui = remember { org.koin.java.KoinJavaComponent.get<ShiroikumaUiSettings>(ShiroikumaUiSettings::class.java) }
    val filters = remember(component) { SkHomeFilters(component, ui) }
    val drag = remember { SkDrag() }

    val active by component.activeDownloadList.collectAsState()
    val completed by component.completedList.collectAsState()
    val categories by component.categoryManager.categoriesFlow.collectAsState()
    val queues by component.queueManager.queueModelsFlow().collectAsState(emptyList())
    val sort by component.selectedSort.collectAsState()
    val errors by component.failedDownloads.collectAsState()
    val storedPins by ui.homePins.collectAsState()
    val foldOpen by ui.homeFoldOpen.collectAsState()
    val foldAll by ui.homeFoldAll.collectAsState()
    ui.homeChipOrder.collectAsState().value
    ui.homeGroupOrder.collectAsState().value

    // the counts: per state with the other filters applied, per category with the state applied
    val search = component.filterState.textToSearch
    val category = component.filterState.typeCategoryFilter
    val queue = component.filterState.queueFilter
    val state = filters.state
    val all = remember(active, completed) { (active + completed).distinctBy { it.id } }
    val type = filters.type
    LaunchedEffect(Unit) {
        filters.addTypePinsOnce()
        // 白い熊: upstream's default category "Programs" is called "Apps"
        component.categoryManager.getCategories().filter { it.name == "Programs" }.forEach { c ->
            component.categoryManager.updateCategory(c.id) { it.copy(name = "Apps") }
        }
    }
    // the component's list already has the file type applied
    val shown = downloadList
    val counts = remember(all, search, category, queue, state, type, shown) {
        val searchedAny = if (search.isBlank()) all else all.filter { it.name.contains(search, ignoreCase = true) }
        val searched = searchedAny.filter(filters::acceptsType)
        val allowed = (category?.items ?: queue?.queueItems)?.toSet()
        val inScope = if (allowed == null) searched else searched.filter { it.id in allowed }
        val perState = inScope.groupingBy { SkDlState.of(it) }.eachCount()
        val stateFiltered = if (state == null) searched else searched.filter { SkDlState.of(it) == state }
        val ids = stateFiltered.map { it.id }.toSet()
        val perCategory = categories.associate { c -> c.id to c.items.count { it in ids } }
        val allowed2 = (category?.items ?: queue?.queueItems)?.toSet()
        val typeScope = searchedAny.filter { (allowed2 == null || it.id in allowed2) && (state == null || SkDlState.of(it) == state) }
        val perType = SK_TYPE_CHIPS.associateWith { ext -> typeScope.count { SkFileKind.extension(it.name) == ext } }
        SkCounts(perState, perCategory, perType, shown.size, all.size)
    }
    val chips = rememberSkChips(filters, counts, categories, queues)
    val pins = filters.pins(storedPins, categories)

    val withHeadings = sort.cell == DownloadSortBy.DataAdded && queue == null
    val japanese = SkS.headingToday.text() == SkS.headingToday.ja
    val entries = remember(shown, withHeadings, japanese) { skListEntries(shown, withHeadings, japanese) }
    val offset = 1 // the fold-under's slot
    listIndex.of = { id -> entries.indexOfFirst { it is SkListEntry.Item && it.item.id == id }.takeIf { it >= 0 }?.plus(offset) }

    val isInSelectMode = selectionList.isNotEmpty()
    BackHandler(isInSelectMode) { component.newSelection(emptyList()) }

    Box(modifier) {
        Column(Modifier.fillMaxSize()) {
            SkHomeHead(
                filters = filters,
                drag = drag,
                counts = counts,
                chips = chips,
                pins = pins,
                foldOpen = foldOpen,
                onToggleFold = { ui.homeFoldOpen.value = !foldOpen },
                categories = categories,
                queues = queues,
                modifier = Modifier.padding(top = topPadding),
            )
            Box(Modifier.weight(1f)) {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                ) {
                    item(key = "sk-fold-under") {
                        if (foldOpen) {
                            SkFoldUnder(
                                filters = filters,
                                drag = drag,
                                chips = chips,
                                pins = pins,
                                allInView = foldAll,
                                onToggleAll = { ui.homeFoldAll.value = !foldAll },
                                categories = categories,
                                queues = queues,
                            )
                        }
                    }
                    items(entries, key = { it.key }) { entry ->
                        when (entry) {
                            is SkListEntry.Heading -> SkDateHeading(entry, Modifier.animateItem())
                            is SkListEntry.Item -> {
                                val item = entry.item
                                SkDownloadRow(
                                    item = item,
                                    errorReason = errors[item.id],
                                    checked = if (isInSelectMode) item.id in selectionList else null,
                                    showLine = !entry.firstInGroup,
                                    onClick = {
                                        if (isInSelectMode) {
                                            component.onItemSelectionChange(item.id, item.id !in selectionList)
                                        } else {
                                            component.onItemClicked(item)
                                        }
                                    },
                                    onLongClick = {
                                        component.onItemSelectionChange(item.id, item.id !in selectionList)
                                    },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
                if (shown.isEmpty()) {
                    Text(
                        myStringResource(Res.string.list_is_empty),
                        Modifier.align(Alignment.Center).padding(top = 40.dp),
                        color = skColor(SkRole.TEXT_NOTE),
                        maxLines = 1,
                    )
                }
            }
        }
        SkDragOverlay(drag)
        SkExplanationDialog(drag, onOpenUiPage = component::openShiroikumaUiPage)
    }
}
