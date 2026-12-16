package com.abdownloadmanager.android.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.widget.Toast
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.ContextCompat
import com.abdownloadmanager.android.pages.onboarding.permissions.PermissionManager
import com.abdownloadmanager.android.service.DownloadSystemService
import com.abdownloadmanager.android.service.KeepAliveServiceReason
import com.abdownloadmanager.android.storage.AppSettingsStorage
import com.abdownloadmanager.resources.Res
import com.abdownloadmanager.shared.ApplicationBackgroundTracker
import com.abdownloadmanager.shared.pagemanager.NotificationSender
import com.abdownloadmanager.shared.ui.widget.MessageDialogType
import com.abdownloadmanager.shared.ui.widget.NotificationManager
import com.abdownloadmanager.shared.ui.widget.NotificationType
import com.abdownloadmanager.shared.util.DownloadSystem
import com.abdownloadmanager.shared.util.category.CategorySelectionMode
import com.abdownloadmanager.shared.util.keepawake.KeepAwakeManager
import com.abdownloadmanager.shared.util.notification.platformNotificationSound
import ir.amirab.downloader.DownloadManagerEvents
import ir.amirab.downloader.NewDownloadItemProps
import ir.amirab.downloader.downloaditem.contexts.ResumedBy
import ir.amirab.downloader.downloaditem.contexts.User
import ir.amirab.downloader.queue.DefaultQueueInfo
import ir.amirab.downloader.queue.activeQueuesFlow
import ir.amirab.downloader.queue.queueModelsFlow
import ir.amirab.util.compose.StringSource
import ir.amirab.util.compose.asStringSource
import ir.amirab.util.coroutines.launchWithDeferred
import ir.amirab.util.guardedEntry
import ir.amirab.util.suspendGuardedEntry
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.koin.core.component.KoinComponent
import java.util.*
import kotlin.system.exitProcess
import kotlin.time.Duration.Companion.seconds

class ABDMAppManager(
    private val context: Context,
    private val scope: CoroutineScope,
    val downloadSystem: DownloadSystem,
    val keepAwakeManager: KeepAwakeManager,
    val permissionManager: PermissionManager,
    val notificationManager: NotificationManager,
    val serviceNotificationManager: ABDMServiceNotificationManager,
    private val appSettingsStorage: AppSettingsStorage,
) : KoinComponent, NotificationSender {
    private var booted = guardedEntry()
    private var downloadSystemBooted = suspendGuardedEntry()
    fun isSoundAllowed(): Boolean {
        return appSettingsStorage.notificationSound.value
    }

    private val notificationVibrator by lazy { NotificationVibrator(context) }

    /**
     * Buzzes when a download finishes, wherever we are — on an app screen or in another app
     * entirely — as long as the setting is on.
     */
    private fun vibrateOnFinish() {
        if (!appSettingsStorage.notificationVibration.value) {
            return
        }
        notificationVibrator.vibrate()
    }

    fun boot() {
        booted.action {
            registerAsFallbackNotification()
        }
    }

    fun canStartDownloadEngine(): Boolean {
        return permissionManager.isReady()
    }

    fun isDownloadSystemBooted(): Boolean {
        return downloadSystemBooted.isDone()
    }

    fun isBackgroundServiceRunning(): Boolean {
        return DownloadSystemService.isServiceRunning()
    }

    suspend fun startDownloadSystem() {
        downloadSystemBooted.action {
            downloadSystem.boot()
            keepAwakeManager.boot()
            registerReceivers()
            registerDownloadEventNotifications()
        }
    }

    // number of visible app screens currently rendering flash notifications in-UI;
    // the system-toast fallback fires only when none of them is visible
    private val uiNotificationHandlers = MutableStateFlow(0)
    fun onNotificationUiVisible() {
        uiNotificationHandlers.update { it + 1 }
    }

    fun onNotificationUiHidden() {
        uiNotificationHandlers.update { (it - 1).coerceAtLeast(0) }
    }

    private val overlayNotificationWindow by lazy { OverlayNotificationWindow(context) }

    private fun setOverlayNotificationVisible(visible: Boolean) {
        // deliberately the app scope and not the composition's: the window must still come
        // down even if the fallback composition itself is torn down in the meantime
        scope.launch(Dispatchers.Main) {
            if (visible) {
                overlayNotificationWindow.show()
            } else {
                overlayNotificationWindow.hide()
            }
        }
    }

    private fun registerAsFallbackNotification(): () -> Unit {
        val context = context
        var lastNotificationSound = 0L
        val job = scope.headlessComposeRuntime {
            val scope = rememberCoroutineScope()
            val notifications by notificationManager.activeNotificationList.collectAsState()
            val uiHandlers by uiNotificationHandlers.collectAsState()
            if (uiHandlers > 0) {
                return@headlessComposeRuntime
            }
            // outside the app we float the themed box in an overlay window whenever we are
            // allowed to draw over other apps, and only otherwise fall back to the system toast
            val useOverlay = notifications.isNotEmpty() && overlayNotificationWindow.canShow()
            DisposableEffect(useOverlay) {
                if (useOverlay) {
                    setOverlayNotificationVisible(true)
                    onDispose { setOverlayNotificationVisible(false) }
                } else {
                    onDispose { }
                }
            }
            notifications
                .firstOrNull()?.let { notification ->
                    DisposableEffect(notification) {
                        val title = notification.title.getString()
                        val description = notification.description.getString()
                        val iconText = when (notification.notificationType) {
                            NotificationType.Error -> "❌"
                            NotificationType.Info -> "ℹ\uFE0F"
                            is NotificationType.Loading -> "⏳"
                            NotificationType.Success -> "✔\uFE0F"
                            NotificationType.Warning -> "⚠\uFE0F"
                        }
                        val fullTitle = "$iconText $title - $description"
                        val toastJob = scope.launch(Dispatchers.Main) {
                            // the overlay window went up (or failed to) before this runs,
                            // so it decides whether a toast is still needed
                            val toast = if (overlayNotificationWindow.isShowing()) {
                                null
                            } else {
                                // 白い熊: black-yellow, as every flash of the app
                                SkToast.make(
                                    context,
                                    fullTitle,
                                )
                            }
                            val now = System.currentTimeMillis()
                            val sinceLastSoundMillis = now - lastNotificationSound
                            // don't repeatedly play notification!
                            if (sinceLastSoundMillis > 5_000) {
                                runCatching {
                                    platformNotificationSound().play(notification.notificationType)
                                    lastNotificationSound = now
                                }.onFailure {
                                    it.printStackTrace()
                                }
                            }
                            toast?.show()
                            currentCoroutineContext().job.invokeOnCompletion {
                                it?.let {
                                    toast?.cancel()
                                }
                            }
                        }
                        onDispose {
                            scope.launch(Dispatchers.Main) {
                                toastJob.cancel()
                            }
                        }
                    }
                }
        }
        return { job.cancel() }
    }

    private fun registerDownloadEventNotifications() {
        downloadSystem.downloadEvents.onEach {
            onNewDownloadEvent(it)
        }.launchIn(scope)
    }

    private fun onNewDownloadEvent(it: DownloadManagerEvents) {
        if (it.context[ResumedBy]?.by !is User) {
            //only notify events that is started by user
            return
        }
        if (it is DownloadManagerEvents.OnJobCanceled) {
            val reason = downloadSystem.errorMapperRegistry.getReason(it.e)
            reason?.let { reason ->
                sendNotification(
                    "downloadId=${it.downloadItem.id}",
                    description = it.downloadItem.name.asStringSource(),
                    title = reason.title.asStringSource(),
                    type = NotificationType.Error,
                )
            }
        }
        if (it is DownloadManagerEvents.OnJobCompleted) {
            vibrateOnFinish()
            sendNotification(
                tag = "downloadId=${it.downloadItem.id}",
                description = it.downloadItem.name.asStringSource(),
                title = Res.string.finished.asStringSource(),
                type = NotificationType.Success,
            )
        }
    }

    suspend fun awaitDownloadEngineBoot() {
        downloadSystemBooted.awaitDone()
    }

    private fun registerReceivers(): () -> Unit {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    AndroidConstants.Intents.STOP_ACTION -> {
                        intent
                            .getLongExtra(AndroidConstants.Intents.TOGGLE_DOWNLOAD_ACTION_DOWNLOAD_ID, -1)
                            .takeIf { it > -1 }
                            ?.let {
                                scope.launch {
                                    downloadSystem.manualPause(it)
                                }
                            }
                    }

                    AndroidConstants.Intents.RESUME_ACTION -> {
                        intent
                            .getLongExtra(AndroidConstants.Intents.TOGGLE_DOWNLOAD_ACTION_DOWNLOAD_ID, -1)
                            .takeIf { it > -1 }
                            ?.let {
                                scope.launch {
                                    downloadSystem.userManualResume(it)
                                }
                            }
                    }

                    AndroidConstants.Intents.TOGGLE_ACTION -> {
                        intent
                            .getLongExtra(AndroidConstants.Intents.TOGGLE_DOWNLOAD_ACTION_DOWNLOAD_ID, -1)
                            .takeIf { it > -1 }
                            ?.let {
                                scope.launch {
                                    TODO("Toggle action not implemented yet")
                                }
                            }
                    }

                    AndroidConstants.Intents.STOP_ALL_ACTION -> {
                        scope.launch {
                            downloadSystem.stopAnything()
                        }
                    }

                    AndroidConstants.Intents.EXIT_ACTION -> {
                        val job = scope.launch {
                            downloadSystem.stopAnything()
                            stopOurService()
                        }
                        job.invokeOnCompletion {
                            exitProcess(0)
                        }
                    }
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter().apply {
                addAction(AndroidConstants.Intents.TOGGLE_ACTION)
                addAction(AndroidConstants.Intents.RESUME_ACTION)
                addAction(AndroidConstants.Intents.STOP_ACTION)
                addAction(AndroidConstants.Intents.STOP_ALL_ACTION)
                addAction(AndroidConstants.Intents.EXIT_ACTION)
            },
            ContextCompat.RECEIVER_EXPORTED,
        )
        return {
            for (receiver in listOf(receiver)) {
                context.unregisterReceiver(receiver)
            }
        }
    }

    suspend fun startOurService() {
        awaitDownloadEngineBoot()
        val intent = Intent(context, DownloadSystemService::class.java)
        withContext(Dispatchers.Main) {
            ContextCompat.startForegroundService(context, intent)
        }
        DownloadSystemService.awaitStart()
        autoStopService()
    }

    suspend fun stopOurService() {
        awaitDownloadEngineBoot()
        val intent = Intent(context, DownloadSystemService::class.java)
        withContext(Dispatchers.Main) {
            context.stopService(intent)
        }
    }

    fun startNewDownload(
        item: NewDownloadItemProps,
        categoryId: Long?,
    ): Deferred<Long> {
        return scope.launchWithDeferred {
            downloadSystem.addDownload(
                newDownload = item,
                queueId = DefaultQueueInfo.ID,
                categoryId = categoryId,
            ).also {
                downloadSystem.userManualResume(it)
            }
        }
    }

    fun startNewDownloads(
        items: List<NewDownloadItemProps>,
        categorySelectionMode: CategorySelectionMode?,
    ): Deferred<List<Long>> {
        return scope.launchWithDeferred {
            downloadSystem.addDownload(
                newItemsToAdd = items,
                categorySelectionMode = categorySelectionMode,
            ).also {
                it.forEach {
                    downloadSystem.userManualResume(it)
                }
            }
        }
    }

    fun addDownload(
        item: NewDownloadItemProps,
        queueId: Long?,
        categoryId: Long?,
    ): Deferred<Long> {
        return scope.launchWithDeferred {
            downloadSystem.addDownload(
                newDownload = item,
                queueId = queueId,
                categoryId = categoryId,
            )
        }
    }

    fun addDownloads(
        items: List<NewDownloadItemProps>,
        categorySelectionMode: CategorySelectionMode?,
        queueId: Long?,
    ): Deferred<List<Long>> {
        return scope.launchWithDeferred {
            downloadSystem.addDownload(
                newItemsToAdd = items,
                queueId = queueId,
                categorySelectionMode = categorySelectionMode,
            )
        }
    }

    override fun sendDialogNotification(
        title: StringSource,
        description: StringSource,
        type: MessageDialogType
    ) {
        sendNotification(
            title = title,
            description = description,
            type = when (type) {
                MessageDialogType.Info -> NotificationType.Info
                MessageDialogType.Error -> NotificationType.Error
                MessageDialogType.Success -> NotificationType.Success
                MessageDialogType.Warning -> NotificationType.Warning
            },
            tag = UUID.randomUUID(),
        )
    }

    override fun sendNotification(
        tag: Any,
        title: StringSource,
        description: StringSource,
        type: NotificationType
    ) {
        scope.launch {
            notificationManager.showNotification(
                title,
                description,
                delay = 5_000,
                type = type,
            )
        }
    }

    /**
     * in case of the notification permission is granted recently
     * we ask service notification manager to repost the notification
     */
    fun repostServiceNotification() {
        serviceNotificationManager.updateNotificationWithDefaultValue()
    }

    fun bootDownloadSystemAndService(): Boolean {
        if (isDownloadSystemBooted() && isBackgroundServiceRunning()) {
            return true
        }
        if (canStartDownloadEngine()) {
            scope.launch {
                startDownloadSystem()
                if (!isBackgroundServiceRunning()) {
                    startOurService()
                }
            }
            return true
        }
        return false
    }

    private val mustStayAliveFlow = combine(
        downloadSystem.downloadMonitor.activeDownloadCount,
        downloadSystem.queueManager.activeQueuesFlow(),
        downloadSystem.queueManager.queueModelsFlow(),
        ApplicationBackgroundTracker.isInBackgroundFlow,
    ) { activeDownloads, activeQueues, queueModels, isInBackground ->
        if (activeQueues.isNotEmpty()) {
            return@combine KeepAliveServiceReason.ActiveQueue(activeQueues.map { it.getQueueModel() })
        }
        if (activeDownloads > 0) {
            return@combine KeepAliveServiceReason.ActiveDownloads(activeDownloads)
        }
        val scheduledTimeQueue = queueModels.filter { it.scheduledTimes.enabledStartTime }
        if (scheduledTimeQueue.isNotEmpty()) {
            return@combine KeepAliveServiceReason.ScheduledQueues(scheduledTimeQueue)
        }
        if (!isInBackground) {
            return@combine KeepAliveServiceReason.AppIsInForeground
        }
        return@combine null
    }

    private var autoStopServiceJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun autoStopService() {
        synchronized(this) {
            autoStopServiceJob?.cancel()
            autoStopServiceJob = scope.launch {
                mustStayAliveFlow
                    .distinctUntilChanged()
                    .onEach {
                        serviceNotificationManager.setKeepAliveServiceReason(it)
                    }
                    .flatMapLatest {
                        if (it == null) flow {
                            // let it be null for 10 seconds
                            delay(10.seconds)
                            emit(Unit)
                        }
                        else emptyFlow()
                    }.first()
                stopOurService()
            }
        }
    }
}

