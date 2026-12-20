package com.github.svbergmann.pictureguess

import org.w3c.dom.url.URL

// The Action API returns an array of pages with formatversion=2. Missing results
// omit "query"; files without a usable thumbnail must not become broken buttons.
internal external interface CommonsResponse {
    val error: CommonsError?
    val query: CommonsQuery?
}

internal external interface CommonsError {
    val code: String
}

internal external interface CommonsQuery {
    val pages: Array<CommonsPage>
}

internal external interface CommonsPage {
    val index: Int
    val title: String
    val imageinfo: Array<ImageInfo>?
}

internal external interface ImageInfo {
    val thumburl: String?
    val descriptionurl: String?
}

internal class SearchImage(
    val title: String,
    val thumbnail: String,
    val source: String?,
)

internal fun CommonsResponse.images(): List<SearchImage> {
    check(error == null)
    val pages = query?.pages ?: return emptyList()
    return pages.sortedBy { it.index }.mapNotNull { page ->
        val info = page.imageinfo?.firstOrNull() ?: return@mapNotNull null
        val thumbnail = info.thumburl ?: return@mapNotNull null
        val source = info.descriptionurl?.takeIf { it.startsWith("https://commons.wikimedia.org/") }
        SearchImage(page.title.removePrefix("File:"), thumbnail, source)
    }
}

internal fun commonsUrl(term: String): String {
    val url =
        URL(
            "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrlimit=24" +
                "&prop=imageinfo&iiprop=url&iiurlwidth=320&format=json&formatversion=2&origin=*",
        )
    url.searchParams.set("gsrsearch", "$term filetype:bitmap")
    return url.href
}
