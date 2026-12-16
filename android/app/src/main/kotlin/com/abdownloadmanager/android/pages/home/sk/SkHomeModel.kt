package com.abdownloadmanager.android.pages.home.sk

import com.abdownloadmanager.android.pages.home.HomeComponent
import com.abdownloadmanager.android.pages.home.sections.sort.DownloadSortBy
import com.abdownloadmanager.android.storage.ShiroikumaUiSettings
import com.abdownloadmanager.android.util.SkS
import com.abdownloadmanager.shared.pages.home.category.DefinedStatusCategories
import com.abdownloadmanager.shared.pages.home.category.DownloadStatusCategoryFilter
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import com.abdownloadmanager.shared.ui.theme.sk.SkText
import com.abdownloadmanager.shared.ui.widget.sort.Sort
import com.abdownloadmanager.shared.util.category.Category
import com.abdownloadmanager.shared.util.ui.icon.MyIcons
import ir.amirab.downloader.db.QueueModel
import ir.amirab.downloader.downloaditem.DownloadJobStatus
import ir.amirab.downloader.monitor.CompletedDownloadItemState
import ir.amirab.downloader.monitor.IDownloadItemState
import ir.amirab.downloader.monitor.ProcessingDownloadItemState
import ir.amirab.downloader.utils.ExceptionUtils
import ir.amirab.util.compose.IconSource
import ir.amirab.util.compose.asStringSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/*
 * 白い熊: the model of the main screen's filters and rows — the four states a download is in,
 * the kind of file it is, and the chips of the filter row and the fold-under.
 */

/** The exclusive state of a download; every download is in exactly one. */
enum class SkDlState(val key: String, val role: SkRole, val label: SkText, val icon: IconSource) {
    DONE("done", SkRole.LIST_DONE, SkS.stateDone, MyIcons.check),
    ACTIVE("active", SkRole.LIST_ACTIVE, SkS.stateActive, MyIcons.download),
    WAITING("waiting", SkRole.LIST_WAITING, SkS.stateWaiting, MyIcons.clock),
    ERROR("error", SkRole.LIST_ERROR, SkS.stateError, MyIcons.info);

    /** The state as a filter of upstream's list. */
    val filter: DownloadStatusCategoryFilter = object : DownloadStatusCategoryFilter(label.en.asStringSource(), icon) {
        override fun accept(iDownloadStatus: IDownloadItemState) = of(iDownloadStatus) == this@SkDlState
    }

    companion object {
        fun of(item: IDownloadItemState): SkDlState = when (item) {
            is CompletedDownloadItemState -> DONE
            is ProcessingDownloadItemState -> when (val s = item.status) {
                DownloadJobStatus.Downloading, DownloadJobStatus.Resuming,
                is DownloadJobStatus.PreparingFile, is DownloadJobStatus.Retrying -> ACTIVE

                is DownloadJobStatus.Canceled -> if (ExceptionUtils.isNormalCancellation(s.e)) WAITING else ERROR
                DownloadJobStatus.IDLE -> WAITING
                DownloadJobStatus.Finished -> DONE
            }
        }

        fun ofFilter(filter: DownloadStatusCategoryFilter): SkDlState? = entries.firstOrNull { it.filter === filter }
    }
}

/** What kind of file a download is — by its extension; decides the tile's icon and colour. */
enum class SkFileKind(val role: SkRole, val icon: IconSource, val extensions: Set<String>) {
    VIDEO(SkRole.LIST_TYPE_VIDEO, MyIcons.videoFile, setOf("mp4", "mkv", "webm", "avi", "mov", "m4v", "ts", "flv", "wmv", "mpg", "mpeg", "3gp")),
    AUDIO(SkRole.LIST_TYPE_AUDIO, MyIcons.musicFile, setOf("mp3", "m4a", "aac", "flac", "ogg", "opus", "wav", "wma", "ape", "mka")),
    ARCHIVE(SkRole.LIST_TYPE_ARCHIVE, MyIcons.zipFile, setOf("zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz", "zst", "iso", "cab", "lz", "lzma")),
    DOCUMENT(SkRole.LIST_TYPE_DOCUMENT, MyIcons.documentFile, setOf("pdf", "epub", "mobi", "azw", "azw3", "djvu", "fb2", "doc", "docx", "odt", "txt", "rtf", "xls", "xlsx", "ods", "ppt", "pptx", "odp", "csv", "md")),
    IMAGE(SkRole.LIST_TYPE_IMAGE, MyIcons.pictureFile, setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "svg", "bmp", "tif", "tiff", "avif")),
    PROGRAM(SkRole.LIST_TYPE_PROGRAM, MyIcons.applicationFile, setOf("apk", "xapk", "apks", "exe", "msi", "deb", "rpm", "dmg", "appimage", "jar")),
    OTHER(SkRole.LIST_TYPE_OTHER, MyIcons.otherFile, emptySet());

    companion object {
        /** Archives split in parts (".part1.rar", ".r00", ".001") count as archives too. */
        fun of(name: String): SkFileKind {
            val ext = extension(name)
            if (Regex("r\\d\\d|\\d{3}").matches(ext)) return ARCHIVE
            return entries.firstOrNull { ext in it.extensions } ?: OTHER
        }

        fun extension(name: String): String =
            name.substringAfterLast('.', "").lowercase().takeIf { it.length in 1..5 } ?: ""
    }
}

/** The groups of the fold-under, in their default order; "Sort by" stays last. */
enum class SkFilterGroup(val key: String, val role: SkRole, val label: SkText, val icon: IconSource) {
    STATE("state", SkRole.FILTER_GROUP_STATE, SkS.groupState, MyIcons.activeCount),
    CATEGORY("category", SkRole.FILTER_GROUP_CATEGORY, SkS.groupCategory, MyIcons.folder),
    TYPE("type", SkRole.LIST_TYPE_DOCUMENT, SkS.groupType, MyIcons.file),
    QUEUE("queue", SkRole.FILTER_GROUP_QUEUE, SkS.groupQueue, MyIcons.queue),
    SORT("sort", SkRole.FILTER_GROUP_SORT, SkS.groupSort, MyIcons.sortDown),
}

/** One chip of the fold-under (and, pinned, of the row). */
data class SkChip(
    val key: String,
    val group: SkFilterGroup,
    val label: String,
    val icon: IconSource?,
    val role: SkRole,
    val count: Int?,
    val isOn: Boolean,
    /** "All" of the states: always first, never moved or pinned. */
    val fixed: Boolean = false,
)

/** The file-type chips: one extension each, coloured and drawn as the rows draw that type. */
val SK_TYPE_CHIPS: List<String> = listOf("epub", "pdf")

/** A category's file type: the one most of its extensions belong to (null = mixed or none). */
fun Category.skKind(): SkFileKind? {
    val kinds = acceptedFileTypes.map { SkFileKind.of("x.$it") }.filter { it != SkFileKind.OTHER }
    if (kinds.isEmpty()) return null
    return kinds.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
}

/** A category's name as shown: upstream's default ones translated ("Programs" is "Apps"). */
fun Category.skLabel(): SkText? = when (name) {
    "Compressed" -> SkS.catCompressed
    "Programs", "Apps" -> SkS.catApps
    "Videos" -> SkS.catVideos
    "Music" -> SkS.catMusic
    "Pictures" -> SkS.catPictures
    "Documents" -> SkS.catDocuments
    else -> null
}

val SORTS: List<DownloadSortBy> = listOf(
    DownloadSortBy.DataAdded,
    DownloadSortBy.Name,
    DownloadSortBy.Size,
    DownloadSortBy.Status,
)

val DEFAULT_SORT = Sort<DownloadSortBy>(DownloadSortBy.DataAdded, Sort.DEFAULT_IS_DESCENDING)

fun sortKey(s: DownloadSortBy) = when (s) {
    DownloadSortBy.DataAdded -> "dateAdded"
    DownloadSortBy.Name -> "name"
    DownloadSortBy.Size -> "size"
    DownloadSortBy.Status -> "status"
}

fun sortLabel(s: DownloadSortBy): SkText = when (s) {
    DownloadSortBy.DataAdded -> SkS.sortDate
    DownloadSortBy.Name -> SkS.sortName
    DownloadSortBy.Size -> SkS.sortSize
    DownloadSortBy.Status -> SkS.sortStatus
}

/** The counts the head shows: per state (with the other filters applied), what is found, all. */
data class SkCounts(
    val perState: Map<SkDlState, Int>,
    val perCategory: Map<Long, Int>,
    val perType: Map<String, Int>,
    val found: Int,
    val total: Int,
)

/**
 * The filters' actions and their stored arrangement. Reads and writes upstream's own filter
 * state, so the list beneath narrows exactly as before.
 */
class SkHomeFilters(
    val component: HomeComponent,
    val ui: ShiroikumaUiSettings,
) {
    val state get() = component.filterState.statusFilter.let { SkDlState.ofFilter(it) }

    /** The chosen file type (an extension of [SK_TYPE_CHIPS]), applied over upstream's list. */
    var type: String?
        get() = component.skTypeFilter.value
        set(v) {
            component.skTypeFilter.value = v
        }

    fun toggleType(ext: String) {
        type = if (type == ext) null else ext
    }

    fun acceptsType(item: IDownloadItemState): Boolean =
        type?.let { SkFileKind.extension(item.name) == it } ?: true

    fun chooseState(s: SkDlState?) {
        val filter = s?.filter ?: DefinedStatusCategories.All
        if (component.filterState.queueFilter != null) {
            component.onCategoryFilterChange(filter, null)
        } else {
            component.filterState.statusFilter = filter
        }
    }

    fun toggleState(s: SkDlState) = chooseState(if (state == s) null else s)

    fun chooseCategory(c: Category?) {
        component.onCategoryFilterChange(component.filterState.statusFilter, c)
    }

    fun toggleCategory(c: Category) =
        chooseCategory(if (component.filterState.typeCategoryFilter?.id == c.id) null else c)

    fun toggleQueue(q: QueueModel) {
        if (component.filterState.queueFilter?.id == q.id) {
            component.onCategoryFilterChange(DefinedStatusCategories.All, null)
        } else {
            component.onQueueFilterChange(q)
        }
    }

    fun clearQueue() = component.onCategoryFilterChange(DefinedStatusCategories.All, null)

    fun tapSort(s: DownloadSortBy) {
        val current = component.selectedSort.value
        component.setSelectedSort(
            if (current.cell == s) current.reverse() else Sort(s, Sort.DEFAULT_IS_DESCENDING)
        )
    }

    fun resetSort() = component.setSelectedSort(DEFAULT_SORT)

    /** Everything off: state, category, queue, sort, and the search text. */
    fun clearAll() {
        component.onCategoryFilterChange(DefinedStatusCategories.All, null)
        component.filterState.textToSearch = ""
        type = null
        resetSort()
    }

    // ---- arrangement

    fun defaultPins(categories: List<Category>): List<String> =
        categories.take(3).map { "cat:${it.id}" } + SK_TYPE_CHIPS.map { "type:$it" }

    /** Pins stored before the file-type chips existed get them once. */
    fun addTypePinsOnce() {
        if (ui.homeTypePinsAdded.value) return
        ui.homePins.value?.let { stored ->
            ui.homePins.value = stored + SK_TYPE_CHIPS.map { "type:$it" }.filter { it !in stored }
        }
        ui.homeTypePinsAdded.value = true
    }

    fun pins(stored: List<String>?, categories: List<Category>) = stored ?: defaultPins(categories)

    fun setPins(list: List<String>) {
        ui.homePins.value = list.distinct()
    }

    fun groupOrder(stored: List<String>): List<SkFilterGroup> {
        val known = stored.mapNotNull { k -> SkFilterGroup.entries.firstOrNull { it.key == k } }
            .filter { it != SkFilterGroup.SORT }.distinct()
        val rest = SkFilterGroup.entries.filter { it !in known && it != SkFilterGroup.SORT }
        return known + rest + SkFilterGroup.SORT
    }

    fun moveGroup(stored: List<String>, group: SkFilterGroup, toIndex: Int) {
        val order = groupOrder(stored).filter { it != SkFilterGroup.SORT }.toMutableList()
        if (group == SkFilterGroup.SORT) return
        order.remove(group)
        order.add(toIndex.coerceIn(0, order.size), group)
        ui.homeGroupOrder.value = order.map { it.key }
    }

    /** Chips in their stored order; ones the order does not know keep their default place after. */
    fun ordered(chips: List<SkChip>, stored: List<String>): List<SkChip> {
        val fixed = chips.filter { it.fixed }
        val movable = chips.filter { !it.fixed }
        val index = stored.withIndex().associate { it.value to it.index }
        val known = movable.filter { it.key in index }.sortedBy { index[it.key] }
        return fixed + known + movable.filter { it.key !in index }
    }

    fun moveChip(stored: List<String>, groupChips: List<SkChip>, key: String, toIndex: Int) {
        val movable = ordered(groupChips, stored).filter { !it.fixed }.map { it.key }.toMutableList()
        if (key !in movable) return
        movable.remove(key)
        movable.add(toIndex.coerceIn(0, movable.size), key)
        // keep the other groups' keys, replace this group's
        val others = stored.filter { k -> groupChips.none { it.key == k } }
        ui.homeChipOrder.value = others + movable
    }
}
