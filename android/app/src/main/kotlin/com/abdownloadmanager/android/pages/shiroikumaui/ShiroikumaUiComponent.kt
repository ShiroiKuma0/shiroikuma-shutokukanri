package com.abdownloadmanager.android.pages.shiroikumaui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.abdownloadmanager.android.automation.AutomationAuth
import com.abdownloadmanager.android.storage.AppSettingsStorage
import com.abdownloadmanager.android.storage.ShiroikumaUiSettings
import com.abdownloadmanager.android.util.SkS
import com.abdownloadmanager.shared.pagemanager.NotificationSender
import com.abdownloadmanager.shared.pagemanager.SettingsPageManager
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import com.abdownloadmanager.shared.ui.theme.sk.SkSection
import ir.amirab.util.compose.localizationmanager.LanguageManager
import com.abdownloadmanager.shared.ui.widget.NotificationType
import com.abdownloadmanager.shared.util.BaseComponent
import com.arkivanov.decompose.ComponentContext
import ir.amirab.util.compose.asStringSource
import ir.amirab.util.flow.mapStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.File

/** Opens / closes the 白い熊 取得管理 UI page (implemented by MainComponent). */
interface ShiroikumaUiPageManager {
    fun openShiroikumaUiPage()
    fun closeShiroikumaUiPage()
}

/**
 * The state behind the 白い熊 取得管理 UI page: the order and fold state of its sections, the
 * colour roles, font and sizes, the App language, and the settings Export/Import (Kōjiki flow).
 * What the page looks like is in ShiroikumaUiPage.kt.
 */
class ShiroikumaUiComponent(
    ctx: ComponentContext,
    private val pageManager: ShiroikumaUiPageManager,
    private val settingsPageManager: SettingsPageManager,
    private val notificationSender: NotificationSender,
) : BaseComponent(ctx), KoinComponent {
    private val appSettings by inject<AppSettingsStorage>()
    private val uiSettings by inject<ShiroikumaUiSettings>()
    private val appContext by inject<Context>()
    val languageManager by inject<LanguageManager>()

    // ---- the page: sections ----

    /** The filters above the download list: groups, chips and pins back to their defaults. */
    fun resetFilterOrder() {
        uiSettings.resetFilterOrder()
    }

    val measures = uiSettings.measures
    val browserHistoryOn = uiSettings.browserHistoryOn
    val browserHistoryLimit = uiSettings.browserHistoryLimit

    fun setMeasure(m: com.abdownloadmanager.android.storage.SkMeasure, steps: Int?) {
        measures.value = if (steps == null) measures.value - m.key else measures.value + (m.key to steps)
    }

    val sectionOrder = uiSettings.sectionOrder
    val sectionsOpen = uiSettings.sectionsOpen

    fun setSectionOpen(section: SkSection, open: Boolean) {
        val now = sectionsOpen.value
        sectionsOpen.value = if (open) (now + section.key).distinct() else now - section.key
    }

    fun setSectionOrder(order: List<SkSection>) {
        sectionOrder.value = order.map { it.key }
    }

    fun resetSectionOrder() {
        sectionOrder.value = emptyList()
    }

    fun openAppSettings() = settingsPageManager.openSettings()

    // ---- the page: values ----

    val model = uiSettings.data
    val fontFile = uiSettings.fontFile
    val textSizeScale = uiSettings.textSizeScale
    val listItemSpacing = uiSettings.listItemSpacing
    val uiScale = appSettings.uiScale
    val automationEnabled = AutomationAuth.enabled
    val automationRequireToken = AutomationAuth.requireToken

    fun role(role: SkRole): MutableStateFlow<Color?> = uiSettings.role(role)

    fun askResetAllColours() {
        confirmDialog.value = ConfirmDialog(
            title = SkS.resetColoursAsk.get(),
            body = SkS.resetColoursAskBody.get(),
            confirmLabel = SkS.reset.get(),
            destructive = true,
            onConfirm = {
                uiSettings.resetAllRoles()
                confirmDialog.value = null
            },
        )
    }

    /** The acknowledged-info dialog above the Export/Import panel. */
    data class InfoDialog(
        val title: String,
        val body: String,
        val isImport: Boolean,
    )

    /** A yes/no dialog for the actions of this page that cannot be undone. */
    data class ConfirmDialog(
        val title: String,
        val body: String,
        val confirmLabel: String,
        val destructive: Boolean = false,
        val onConfirm: () -> Unit,
    )

    // ---- settings export / import (Kōjiki flow) ----

    val exportDir = uiSettings.exportDir
    val showExportImportPanel = MutableStateFlow(false)
    val infoDialog = MutableStateFlow<InfoDialog?>(null)
    val confirmDialog = MutableStateFlow<ConfirmDialog?>(null)

    /** (message, isWarning) for the "last export" line; refreshed on page open. */
    val latestExportStatus = MutableStateFlow("" to false)

    init {
        refreshLatestExport()
    }

    /** Query the settable directory for the newest export (page open, dir change, export). */
    fun refreshLatestExport() {
        scope.launch(Dispatchers.IO) {
            val dir = exportDir.value
            latestExportStatus.value = when {
                dir.isBlank() -> SkS.exportDirUnset.get() to true
                else -> {
                    val newest = ShiroikumaExport.latestExport(dir)
                    if (newest == null) SkS.exportNoneYet.get() to true
                    else SkS.exportLatest.format(ShiroikumaExport.formatTimestamp(newest.lastModified())) to false
                }
            }
        }
    }

    fun openExportImport() {
        refreshLatestExport()
        showExportImportPanel.value = true
    }

    fun closeExportImportPanel() {
        showExportImportPanel.value = false
    }

    fun setExportDir(path: String) {
        uiSettings.exportDir.value = path
        refreshLatestExport()
    }

    fun doExport(cats: Set<ShiroikumaExport.Cat>) {
        if (cats.isEmpty()) {
            notifyError(SkS.noCategory.get(), SkS.noCategoryDesc.get())
            return
        }
        val dir = exportDir.value
        if (dir.isBlank()) {
            notifyError(SkS.exportDirUnsetTitle.get(), SkS.exportDirUnsetDesc.get())
            return
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val name = ShiroikumaExport.exportFileName()
                    val target = File(dir, name)
                    target.parentFile?.mkdirs()
                    target.outputStream().use { out ->
                        ShiroikumaExport.export(appContext, cats, out)
                    }
                    name
                }
            }
            result.onSuccess { name ->
                refreshLatestExport()
                infoDialog.value = InfoDialog(
                    title = SkS.exportDone.get(),
                    body = SkS.exportDoneBody.format(cats.size, name),
                    isImport = false,
                )
            }.onFailure { e ->
                notifyError(SkS.exportFailed.get(), e.message ?: SkS.unknownError.get())
            }
        }
    }

    fun doImport(uri: Uri, cats: Set<ShiroikumaExport.Cat>) {
        if (cats.isEmpty()) {
            notifyError(SkS.noCategory.get(), SkS.noCategoryDesc.get())
            return
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error(SkS.importUnreadable.get())
                    require(ShiroikumaExport.categoriesIn(bytes).isNotEmpty()) {
                        SkS.importNotOurs.get()
                    }
                    ShiroikumaExport.import(appContext, bytes, cats)
                }
            }
            result.onSuccess { summary ->
                infoDialog.value = InfoDialog(
                    title = SkS.importDone.get(),
                    body = SkS.importDoneBody.format(summary),
                    isImport = true,
                )
            }.onFailure { e ->
                notifyError(SkS.importFailed.get(), e.message ?: SkS.unknownError.get())
            }
        }
    }

    /**
     * Acknowledge the info dialog (export OK / import 後で): close the whole chain —
     * the info dialog, the panel beneath it, and the UI settings page itself.
     */
    fun acknowledgeInfoDialog() {
        infoDialog.value = null
        showExportImportPanel.value = false
        pageManager.closeShiroikumaUiPage()
    }

    fun restartNow() {
        ShiroikumaExport.restartApp(appContext)
    }

    // ---- 保存復元 automation (token-gated headless export) ----

    /** The abbreviated token, shown on the token row. */
    val automationTokenStatus = AutomationAuth.token.mapStateFlow {
        AutomationAuth.abbreviate(it) to false
    }

    fun copyAutomationToken() {
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard == null) {
            notifyError(SkS.cannotCopy.get(), SkS.cannotCopyDesc.get())
            return
        }
        clipboard.setPrimaryClip(ClipData.newPlainText(SkS.tokenClipLabel.get(), AutomationAuth.token.value))
        notificationSender.sendNotification(
            tag = "shiroikuma-automation",
            title = SkS.tokenCopied.source(),
            description = SkS.tokenCopiedDesc.source(),
            type = NotificationType.Success,
        )
    }

    fun askRegenerateAutomationToken() {
        confirmDialog.value = ConfirmDialog(
            title = SkS.regenerateAsk.get(),
            body = SkS.regenerateAskBody.get(),
            confirmLabel = SkS.regenerate.get(),
            destructive = true,
            onConfirm = {
                AutomationAuth.regenerate()
                confirmDialog.value = null
                notificationSender.sendNotification(
                    tag = "shiroikuma-automation",
                    title = SkS.tokenRegenerated.source(),
                    description = SkS.tokenRegeneratedDesc.source(),
                    type = NotificationType.Warning,
                )
            },
        )
    }

    fun dismissConfirmDialog() {
        confirmDialog.value = null
    }

    private fun notifyError(title: String, description: String) {
        notificationSender.sendNotification(
            tag = "shiroikuma-eximport",
            title = title.asStringSource(),
            description = description.asStringSource(),
            type = NotificationType.Error,
        )
    }
}
