package com.github.svbergmann.pictureguess

import org.w3c.files.File
import kotlin.js.json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Use the browser's structured clone algorithm, just like Window.postMessage.
private external fun structuredClone(round: Round): Round

class RoundTest {
    @Test
    fun preservesCommonsAttributionAndSettingsAcrossTabs() {
        val picture = Picture("https://upload.wikimedia.org/lake.jpg", "Lake", "https://commons.wikimedia.org/wiki/File:Lake.jpg")
        val round = Round(picture, 12, 55, "en", true)
        val received = assertNotNull(readRound(structuredClone(round)))
        assertEquals(picture.url, received.picture.url)
        assertEquals(picture.title, received.picture.title)
        assertEquals(picture.source, received.picture.source)
        assertEquals(12, received.side)
        assertEquals(55, received.opacity)
        assertEquals("en", received.language)
        assertTrue(received.light)
    }

    @Test
    fun sendsLocalFileInsteadOfTabScopedBlobUrl() {
        val file = File(arrayOf("picture data"), "clue.png")
        val round = Round(Picture(file = file), 2, 0, "de", false)
        val received = assertNotNull(readRound(structuredClone(round)))
        val copy = assertNotNull(received.picture.file)
        assertNotSame(file, copy)
        assertEquals(file.name, copy.name)
        assertEquals(file.size, copy.size)
    }

    @Test
    fun ignoresUnrelatedMessagesAndInvalidSettings() {
        assertNull(readRound(null))
        assertNull(readRound(json("type" to "other")))
        val picture = Picture("images/fox.webp")
        assertNull(readRound(Round(picture, 21, 100, "de", false)))
        assertNull(readRound(Round(picture, 8, -1, "de", false)))
    }
}
