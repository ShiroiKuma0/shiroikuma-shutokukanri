package ir.amirab.downloader.skstream

import arrow.core.Option
import arrow.core.getOrElse
import ir.amirab.downloader.DownloadManager
import ir.amirab.downloader.Downloader
import ir.amirab.downloader.connection.HttpDownloaderClient
import ir.amirab.downloader.downloaditem.DownloadStatus
import ir.amirab.downloader.downloaditem.IDownloadCredentials
import ir.amirab.downloader.downloaditem.IDownloadItem
import ir.amirab.downloader.downloaditem.http.IHttpBasedDownloadCredentials
import ir.amirab.util.HttpUrlUtils
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

interface ISkStreamCredentials : IHttpBasedDownloadCredentials

/** 白い熊: the credentials of a stream download; the chosen tracks are in [link] (see [SkStreamLink]). */
@Serializable
@SerialName("skstream")
data class SkStreamDownloadCredentials(
    override val headers: Map<String, String>? = null,
    override val username: String? = null,
    override val password: String? = null,
    override val userAgent: String? = null,
    override val link: String,
    override val downloadPage: String? = null,
) : ISkStreamCredentials {
    override fun copy(link: Option<String>, downloadPage: Option<String?>): IDownloadCredentials {
        return copy(
            link = link.getOrElse { this.link },
            downloadPage = downloadPage.getOrElse { this.downloadPage },
        )
    }

    override fun validateCredentials() {
        HttpUrlUtils.isValidUrl(SkStreamLink.baseUrl(link))
    }

    companion object {
        fun from(c: ISkStreamCredentials): SkStreamDownloadCredentials = when (c) {
            is SkStreamDownloadCredentials -> c
            else -> SkStreamDownloadCredentials(c.headers, c.username, c.password, c.userAgent, c.link, c.downloadPage)
        }
    }
}

@Serializable
@SerialName("skstream")
data class SkStreamDownloadItem(
    override var id: Long,
    override var folder: String,
    override var name: String,
    override var link: String,
    override var contentLength: Long = -1,
    override var downloadPage: String? = null,
    override var dateAdded: Long,
    override var startTime: Long? = null,
    override var completeTime: Long? = null,
    override var status: DownloadStatus = DownloadStatus.Added,
    override var preferredConnectionCount: Int? = null,
    override var speedLimit: Long = 0,
    override var fileChecksum: String? = null,
    override var headers: Map<String, String>? = null,
    override var username: String? = null,
    override var password: String? = null,
    override var userAgent: String? = null,
    var duration: Double? = null,
) : IDownloadItem, ISkStreamCredentials {
    override fun copy(
        id: Option<Long>,
        folder: Option<String>,
        name: Option<String>,
        link: Option<String>,
        contentLength: Option<Long>,
        downloadPage: Option<String?>,
        dateAdded: Option<Long>,
        startTime: Option<Long?>,
        completeTime: Option<Long?>,
        status: Option<DownloadStatus>,
        preferredConnectionCount: Option<Int?>,
        speedLimit: Option<Long>,
        fileChecksum: Option<String?>,
    ): IDownloadItem {
        return copy(
            id = id.getOrElse { this.id },
            folder = folder.getOrElse { this.folder },
            name = name.getOrElse { this.name },
            link = link.getOrElse { this.link },
            contentLength = contentLength.getOrElse { this.contentLength },
            downloadPage = downloadPage.getOrElse { this.downloadPage },
            dateAdded = dateAdded.getOrElse { this.dateAdded },
            startTime = startTime.getOrElse { this.startTime },
            completeTime = completeTime.getOrElse { this.completeTime },
            status = status.getOrElse { this.status },
            preferredConnectionCount = preferredConnectionCount.getOrElse { this.preferredConnectionCount },
            speedLimit = speedLimit.getOrElse { this.speedLimit },
            fileChecksum = fileChecksum.getOrElse { this.fileChecksum },
        )
    }

    override fun copy(link: Option<String>, downloadPage: Option<String?>): SkStreamDownloadItem {
        return copy(
            link = link.getOrElse { this.link },
            downloadPage = downloadPage.getOrElse { this.downloadPage },
        )
    }

    override fun validateItem() = validateCredentials()

    override fun withCredentials(credentials: IDownloadCredentials): SkStreamDownloadItem {
        if (credentials is ISkStreamCredentials) {
            link = credentials.link
            headers = credentials.headers
            username = credentials.username
            password = credentials.password
            downloadPage = credentials.downloadPage
            userAgent = credentials.userAgent
        }
        return this
    }

    override fun validateCredentials() {
        HttpUrlUtils.isValidUrl(SkStreamLink.baseUrl(link))
    }

    fun applyFrom(other: SkStreamDownloadItem) {
        link = other.link; headers = other.headers; username = other.username; password = other.password
        downloadPage = other.downloadPage; userAgent = other.userAgent
        id = other.id; folder = other.folder; name = other.name; contentLength = other.contentLength
        dateAdded = other.dateAdded; startTime = other.startTime; completeTime = other.completeTime
        status = other.status; preferredConnectionCount = other.preferredConnectionCount
        speedLimit = other.speedLimit; fileChecksum = other.fileChecksum
    }

    companion object {
        fun createWithCredentials(
            credentials: ISkStreamCredentials,
            id: Long,
            folder: String,
            name: String,
            contentLength: Long = IDownloadItem.LENGTH_UNKNOWN,
            dateAdded: Long = 0,
            preferredConnectionCount: Int? = null,
            speedLimit: Long = 0,
            fileChecksum: String? = null,
            duration: Double? = null,
        ) = SkStreamDownloadItem(
            id = id, folder = folder, name = name, link = credentials.link, contentLength = contentLength,
            downloadPage = credentials.downloadPage, dateAdded = dateAdded,
            preferredConnectionCount = preferredConnectionCount, speedLimit = speedLimit,
            fileChecksum = fileChecksum, headers = credentials.headers, username = credentials.username,
            password = credentials.password, userAgent = credentials.userAgent, duration = duration,
        )
    }
}

class SkStreamDownloader(
    client: Lazy<HttpDownloaderClient>,
) : Downloader<SkStreamDownloadItem, SkStreamDownloadJob, SkStreamDownloadCredentials> {
    val client: HttpDownloaderClient by client

    override fun createJob(item: SkStreamDownloadItem, downloadManager: DownloadManager) =
        SkStreamDownloadJob(item, downloadManager, client)

    override fun accept(item: IDownloadItem) = item is SkStreamDownloadItem
    override val downloadItemClass: KClass<SkStreamDownloadItem> = SkStreamDownloadItem::class
    override val downloadCredentialsClass: KClass<SkStreamDownloadCredentials> = SkStreamDownloadCredentials::class
    override val downloadJobClass: KClass<SkStreamDownloadJob> = SkStreamDownloadJob::class
    override val downloadItemSerializer: KSerializer<SkStreamDownloadItem> = SkStreamDownloadItem.serializer()
    override val downloadCredentialsSerializer: KSerializer<SkStreamDownloadCredentials> = SkStreamDownloadCredentials.serializer()
    override fun convertToCredentials(item: SkStreamDownloadItem) = SkStreamDownloadCredentials.from(item)
}
