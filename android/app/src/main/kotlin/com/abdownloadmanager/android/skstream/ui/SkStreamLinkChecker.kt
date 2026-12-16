package com.abdownloadmanager.android.skstream.ui

import com.abdownloadmanager.shared.downloaderinui.DownloadSize
import com.abdownloadmanager.shared.downloaderinui.LinkChecker
import com.abdownloadmanager.shared.util.FilenameFixer
import ir.amirab.downloader.connection.HttpDownloaderClient
import ir.amirab.downloader.connection.IResponseInfo
import ir.amirab.downloader.skstream.SkStreamDownloadCredentials
import ir.amirab.downloader.skstream.SkStreamLink
import ir.amirab.util.flow.mapStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 白い熊: what the picker chose is already in the link, so nothing has to be fetched here. */
class SkStreamResponseInfo(
    val name: String?,
    val duration: Double?,
) : IResponseInfo {
    override val isSuccessFul = true
    override val requiresAuth = false
    override val requireBasicAuth = false
    override val resumeSupport = true
    override val isWebPage = false
    override val unsuccessFullException: Throwable? = null
}

class SkStreamLinkChecker(
    credentials: SkStreamDownloadCredentials,
    @Suppress("unused") private val client: HttpDownloaderClient,
) : LinkChecker<SkStreamDownloadCredentials, SkStreamResponseInfo, DownloadSize.Duration>(
    initialCredentials = credentials
) {
    private val _suggestedName = MutableStateFlow<String?>(null)
    override val suggestedName: StateFlow<String?> = _suggestedName.asStateFlow()
    private val _duration = MutableStateFlow<Double?>(null)
    val duration: StateFlow<Double?> = _duration.asStateFlow()
    override val downloadSize: StateFlow<DownloadSize.Duration?> = _duration.mapStateFlow {
        it?.let(DownloadSize::Duration)
    }

    override fun infoUpdated(responseInfo: SkStreamResponseInfo?) {
        _suggestedName.value = responseInfo?.name
        _duration.value = responseInfo?.duration
    }

    override suspend fun actualCheck(credentials: SkStreamDownloadCredentials): SkStreamResponseInfo {
        val selection = SkStreamLink.decode(credentials.link)
            ?: error("This link carries no stream selection.")
        val title = selection.title?.let(FilenameFixer::fix)?.ifBlank { null } ?: "video"
        return SkStreamResponseInfo(
            name = if (title.endsWith(".mkv", ignoreCase = true)) title else "$title.mkv",
            duration = selection.durationSeconds,
        )
    }
}
