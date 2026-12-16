package com.abdownloadmanager.android.skstream.ui

import ir.amirab.downloader.skstream.*

import com.abdownloadmanager.shared.downloaderinui.BasicDownloadItem
import com.abdownloadmanager.shared.downloaderinui.DownloaderInUi
import com.abdownloadmanager.shared.downloaderinui.DownloadSize
import com.abdownloadmanager.shared.downloaderinui.edit.DownloadConflictDetector




import com.abdownloadmanager.shared.downloaderinui.edit.EditDownloadChecker
import com.abdownloadmanager.shared.util.SizeAndSpeedUnitProvider
import com.abdownloadmanager.shared.util.DownloadSystem
import ir.amirab.downloader.downloaditem.IDownloadCredentials






import ir.amirab.downloader.monitor.ProcessingDownloadItemFactoryInputs
import ir.amirab.downloader.monitor.ProcessingDownloadItemState
import ir.amirab.util.HttpUrlUtils
import ir.amirab.util.compose.StringSource
import ir.amirab.util.compose.asStringSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow

class SkStreamDownloaderInUi(
    downloader: SkStreamDownloader,
    private val sizeAndSpeedUnitProvider: SizeAndSpeedUnitProvider,
) : DownloaderInUi<
        SkStreamDownloadCredentials,
        SkStreamResponseInfo,
        DownloadSize.Duration,
        SkStreamLinkChecker,
        SkStreamDownloadItem,
        SkStreamNewDownloadInputs,
        SkStreamEditDownloadInputs,
        SkStreamItemToCredentialMapper,
        SkStreamDownloadJob,
        SkStreamDownloader
        >(downloader) {
    override fun newDownloadUiChecker(
        initialCredentials: SkStreamDownloadCredentials,
        initialFolder: String,
        initialName: String,
        downloadSystem: DownloadSystem,
        scope: CoroutineScope
    ): SkStreamNewDownloadUIChecker {
        return SkStreamNewDownloadUIChecker(
            initCredentials = initialCredentials,
            linkCheckerFactory = this,
            initialFolder = initialFolder,
            initialName = initialName,
            downloadSystem = downloadSystem,
            scope = scope,
        )
    }

    override fun acceptDownloadCredentials(item: IDownloadCredentials): Boolean {
        return item is ISkStreamCredentials
    }

    override fun supportsThisLink(link: String): Boolean {
        // only links made by the stream picker; a pasted link goes to upstream's downloaders
        return SkStreamLink.isStreamLink(link) && HttpUrlUtils.isValidUrl(link)
    }

    override fun createMinimumCredentials(link: String): SkStreamDownloadCredentials {
        return SkStreamDownloadCredentials(link = link)
    }

    override fun createBareDownloadItem(
        credentials: SkStreamDownloadCredentials,
        basicDownloadItem: BasicDownloadItem
    ): SkStreamDownloadItem {
        return SkStreamDownloadItem.createWithCredentials(
            id = -1,
            credentials = credentials,
            folder = basicDownloadItem.folder,
            name = basicDownloadItem.name,
            contentLength = basicDownloadItem.contentLength,
            preferredConnectionCount = basicDownloadItem.preferredConnectionCount,
            speedLimit = basicDownloadItem.speedLimit,
            fileChecksum = basicDownloadItem.fileChecksum,
        )
    }

    override fun createProcessingDownloadItemState(
        props: ProcessingDownloadItemFactoryInputs<SkStreamDownloadJob>
    ): ProcessingDownloadItemState {
        return SkUiProcessingItemFactory.create(
            props,
        )
    }

    override val name: StringSource = com.abdownloadmanager.shared.ui.theme.sk.SkText("Stream (MKV)", "ストリーム（MKV）").source()

    override fun createLinkChecker(initialCredentials: SkStreamDownloadCredentials): SkStreamLinkChecker {
        return SkStreamLinkChecker(
            credentials = initialCredentials,
            client = downloader.client
        )
    }

    override fun createEditDownloadChecker(
        currentDownloadItem: MutableStateFlow<SkStreamDownloadItem>,
        editedDownloadItem: MutableStateFlow<SkStreamDownloadItem>,
        linkChecker: SkStreamLinkChecker,
        conflictDetector: DownloadConflictDetector,
        scope: CoroutineScope
    ): EditDownloadChecker<SkStreamDownloadItem, SkStreamDownloadCredentials, SkStreamResponseInfo, DownloadSize.Duration, SkStreamLinkChecker> {
        return SkStreamEditDownloadChecker(
            currentDownloadItem = currentDownloadItem,
            editedDownloadItem = editedDownloadItem,
            linkChecker = linkChecker,
            conflictDetector = conflictDetector,
            scope = scope,
        )
    }

    override fun createNewDownloadInputs(
        initialCredentials: SkStreamDownloadCredentials,
        initialFolder: String,
        initialName: String,
        downloadSystem: DownloadSystem,
        scope: CoroutineScope
    ): SkStreamNewDownloadInputs {
        return SkStreamNewDownloadInputs(
            newDownloadUiChecker(
                initialCredentials = initialCredentials,
                initialFolder = initialFolder,
                initialName = initialName,
                downloadSystem = downloadSystem,
                scope = scope,
            ),
            sizeAndSpeedUnitProvider,
            scope,
        )
    }

    override fun createEditDownloadInputs(
        currentDownloadItem: MutableStateFlow<SkStreamDownloadItem>,
        editedDownloadItem: MutableStateFlow<SkStreamDownloadItem>,
        conflictDetector: DownloadConflictDetector,
        scope: CoroutineScope
    ): SkStreamEditDownloadInputs {
        return SkStreamEditDownloadInputs(
            currentDownloadItem = currentDownloadItem,
            editedDownloadItem = editedDownloadItem,
            mapper = SkStreamItemToCredentialMapper(),
            conflictDetector = conflictDetector,
            scope = scope,
            linkCheckerFactory = this,
            editDownloadCheckerFactory = this,
            sizeAndSpeedUnitProvider = sizeAndSpeedUnitProvider,
        )
    }
}

