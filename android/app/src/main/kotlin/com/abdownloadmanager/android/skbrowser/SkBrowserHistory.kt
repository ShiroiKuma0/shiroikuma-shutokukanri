package com.abdownloadmanager.android.skbrowser

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.time.Duration.Companion.seconds

/** One visited page: only the address, its title and when — never what was typed into it. */
@Serializable
data class SkHistoryEntry(
    val url: String,
    val title: String,
    val time: Long,
)

/**
 * 白い熊: the in-app browser's history — newest first, one entry per address (a revisit moves it
 * to the top), at most [limit] entries. Kept in its own file in the app's private storage,
 * written a moment after each change.
 */
class SkBrowserHistory private constructor(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _entries = MutableStateFlow(load())
    val entries: StateFlow<List<SkHistoryEntry>> = _entries.asStateFlow()

    init {
        @OptIn(FlowPreview::class)
        _entries.drop(1).debounce(1.seconds).onEach(::save).launchIn(scope)
    }

    /** Records a page that finished loading; a page without a real address is not recorded. */
    fun record(url: String?, title: String?, limit: Int) {
        val u = url?.trim().orEmpty()
        if (!u.startsWith("http://") && !u.startsWith("https://")) return
        val t = title?.trim().orEmpty().takeIf { it.isNotEmpty() && it != u } ?: ""
        _entries.value = _entries.value.let { list ->
            val old = list.firstOrNull { it.url == u }
            val entry = SkHistoryEntry(u, t.ifEmpty { old?.title.orEmpty() }, System.currentTimeMillis())
            (listOf(entry) + list.filter { it.url != u }).take(limit.coerceAtLeast(1))
        }
    }

    /** A title that arrives after the page finished updates its entry without moving it. */
    fun updateTitle(url: String?, title: String?) {
        val u = url?.trim() ?: return
        val t = title?.trim()?.takeIf { it.isNotEmpty() && it != u } ?: return
        if (_entries.value.none { it.url == u && it.title != t }) return
        _entries.value = _entries.value.map { if (it.url == u) it.copy(title = t) else it }
    }

    fun remove(entry: SkHistoryEntry) {
        _entries.value = _entries.value.filter { it.url != entry.url }
    }

    fun clear() {
        _entries.value = emptyList()
    }

    fun trim(limit: Int) {
        if (_entries.value.size > limit) _entries.value = _entries.value.take(limit.coerceAtLeast(1))
    }

    /** Merges entries from an export: by address, the newer visit wins. */
    fun merge(imported: List<SkHistoryEntry>, limit: Int) {
        val byUrl = LinkedHashMap<String, SkHistoryEntry>()
        (imported + _entries.value).forEach { e ->
            val have = byUrl[e.url]
            if (have == null || e.time > have.time) byUrl[e.url] = e
        }
        _entries.value = byUrl.values.sortedByDescending { it.time }.take(limit.coerceAtLeast(1))
    }

    fun encode(list: List<SkHistoryEntry> = _entries.value): String =
        json.encodeToString(ListSerializer(SkHistoryEntry.serializer()), list)

    fun decode(text: String): List<SkHistoryEntry> =
        json.decodeFromString(ListSerializer(SkHistoryEntry.serializer()), text)

    private fun load(): List<SkHistoryEntry> =
        runCatching { if (file.exists()) decode(file.readText()) else emptyList() }.getOrDefault(emptyList())

    private fun save(list: List<SkHistoryEntry>) {
        runCatching {
            val part = File(file.parentFile, file.name + ".part")
            part.writeText(encode(list))
            if (!part.renameTo(file)) {
                file.writeText(part.readText())
                part.delete()
            }
        }
    }

    companion object {
        @Volatile
        private var instance: SkBrowserHistory? = null

        fun get(context: Context): SkBrowserHistory =
            instance ?: synchronized(this) {
                instance ?: SkBrowserHistory(File(context.applicationContext.filesDir, "sk_browser_history.json"))
                    .also { instance = it }
            }
    }
}
