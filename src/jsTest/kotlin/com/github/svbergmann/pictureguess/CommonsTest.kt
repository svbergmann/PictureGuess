package com.github.svbergmann.pictureguess

import org.w3c.dom.url.URL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CommonsTest {
    @Test
    fun searchEncodesPunctuationAndDoesNotOverrideParameters() {
        val url = URL(commonsUrl("Bär & Fuchs&gsrlimit=500"))
        assertEquals("Bär & Fuchs&gsrlimit=500 filetype:bitmap", url.searchParams.get("gsrsearch"))
        assertEquals("24", url.searchParams.get("gsrlimit"))
    }

    @Test
    fun distinguishesEmptyResultsFromServiceErrors() {
        assertTrue(JSON.parse<CommonsResponse>("{}").images().isEmpty())
        val failure = JSON.parse<CommonsResponse>("""{"error":{"code":"cirrussearch-too-busy-error"}}""")
        assertFailsWith<IllegalStateException> { failure.images() }
    }

    @Test
    fun sortsByRelevanceAndSkipsMissingThumbnails() {
        val response =
            JSON.parse<CommonsResponse>(
                """
                {"query":{"pages":[
                  {"index":3,"title":"File:Lake.jpg","imageinfo":[{"thumburl":"lake"}]},
                  {"index":1,"title":"File:No preview","imageinfo":[]},
                  {"index":4,"title":"File:Missing info"},
                  {"index":2,"title":"File:Fox.jpg","imageinfo":[
                    {"thumburl":"fox","descriptionurl":"https://commons.wikimedia.org/wiki/File:Fox.jpg"}
                  ]}
                ]}}
                """.trimIndent(),
            )
        val images = response.images()
        assertEquals(listOf("Fox.jpg", "Lake.jpg"), images.map { it.title })
        assertEquals("fox", images.first().thumbnail)
        assertEquals("https://commons.wikimedia.org/wiki/File:Fox.jpg", images.first().source)
    }
}
