package com.abdownloadmanager.android.skstream.ui

import ir.amirab.downloader.skstream.*

import com.abdownloadmanager.shared.downloaderinui.DownloadSize
import com.abdownloadmanager.shared.downloaderinui.add.NewDownloadUiChecker
import com.abdownloadmanager.shared.downloaderinui.LinkCheckerFactory



import com.abdownloadmanager.shared.util.DownloadSystem
import kotlinx.coroutines.CoroutineScope

class SkStreamNewDownloadUIChecker(
    initCredentials: SkStreamDownloadCredentials,
    linkCheckerFactory: LinkCheckerFactory<SkStreamDownloadCredentials, SkStreamResponseInfo, DownloadSize.Duration, SkStreamLinkChecker>,
    initialFolder: String,
    initialName: String,
    downloadSystem: DownloadSystem,
    scope: CoroutineScope,
) : NewDownloadUiChecker<SkStreamDownloadCredentials, SkStreamResponseInfo, DownloadSize.Duration, SkStreamLinkChecker>(
    initialCredentials = initCredentials,
    linkCheckerFactory = linkCheckerFactory,
    initialFolder = initialFolder,
    initialName = initialName,
    downloadSystem = downloadSystem,
    scope = scope,
) {
}
