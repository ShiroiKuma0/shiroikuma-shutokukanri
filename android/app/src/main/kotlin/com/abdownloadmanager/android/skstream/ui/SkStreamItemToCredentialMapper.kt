package com.abdownloadmanager.android.skstream.ui

import ir.amirab.downloader.skstream.*

import com.abdownloadmanager.shared.downloaderinui.CredentialAndItemMapper



class SkStreamItemToCredentialMapper : CredentialAndItemMapper<
        SkStreamDownloadCredentials, SkStreamDownloadItem> {
    override fun itemToCredentials(item: SkStreamDownloadItem): SkStreamDownloadCredentials {
        return SkStreamDownloadCredentials(
            link = item.link,
            downloadPage = item.downloadPage,
            headers = item.headers,
            username = item.username,
            password = item.password,
            userAgent = item.userAgent,
        )
    }

    override fun appliedCredentialsToItem(
        item: SkStreamDownloadItem,
        credentials: SkStreamDownloadCredentials
    ): SkStreamDownloadItem {
        return item.copy().withCredentials(credentials)
    }

    override fun itemWithEditedName(
        item: SkStreamDownloadItem,
        name: String
    ): SkStreamDownloadItem {
        return item.copy(name = name)
    }

    override fun credentialsWithEditedLink(
        credentials: SkStreamDownloadCredentials,
        link: String
    ): SkStreamDownloadCredentials {
        return credentials.copy(link = link)
    }

}
