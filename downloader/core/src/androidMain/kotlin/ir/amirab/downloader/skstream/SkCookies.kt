package ir.amirab.downloader.skstream

import android.webkit.CookieManager

/**
 * 白い熊: a stream's pieces often live on other hosts than its page, so the cookies are looked up
 * for every address on its own — from the in-app browser's store, where the password page and
 * the player left them — instead of sending one host's cookies everywhere.
 */
object SkCookies {
    fun withCookies(url: String, headers: Map<String, String>?): Map<String, String> {
        val base = headers.orEmpty().filterKeys { !it.equals("Cookie", ignoreCase = true) }
        val cookie = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: return base
        return base + ("Cookie" to cookie)
    }
}
