package com.github.svbergmann.pictureguess

import kotlinx.browser.document
import kotlinx.html.IMG
import kotlinx.html.SVG
import kotlinx.html.consumers.filter
import kotlinx.html.dom.append
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.events.Event
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameTest {
    private val host = document.createElement("div") as HTMLElement
    private val remaining get() = document.querySelectorAll("#tiles button:enabled").length

    @BeforeTest
    fun mount() {
        document.body!!.appendChild(host)
        // Karma serves the test bundle, not the static pictures and icon sprite.
        host.append.filter { if (it is IMG || it is SVG) DROP else PASS }.renderApp()
    }

    @AfterTest
    fun cleanup() {
        host.remove()
    }

    private fun setRange(
        id: String,
        value: String,
    ) {
        val input = element(id) as HTMLInputElement
        input.value = value
        input.dispatchEvent(Event("input"))
    }

    @Test
    fun previewVisibilityNeverCarriesIntoPlay() {
        val board = Board()
        setRange("tiles-per-side", "2")
        setRange("tile-opacity", "55")
        element("show-grid").click()
        assertTrue(element("tiles").hidden)
        board.reset(true)
        assertFalse(element("tiles").hidden)
        assertTrue(element("enlarge").hidden)
        assertEquals(4, remaining)
        assertEquals("0.55", element("tiles").style.getPropertyValue("--opacity"))
        board.reset(false)
        assertTrue(element("tiles").hidden)
    }

    @Test
    fun directAndRandomRevealsDoNotRepeatOrChangeTheNextRound() {
        val board = Board()
        setRange("tiles-per-side", "2")
        board.reset(true)
        val first = element("tiles").firstElementChild as HTMLButtonElement
        first.click()
        first.click()
        assertEquals(3, remaining)
        repeat(3) { element("drop-random").click() }
        assertEquals(0, remaining)
        assertTrue((element("drop-random") as HTMLButtonElement).disabled)
        assertFalse(element("enlarge").hidden)
        element("reset-tiles").click()
        assertEquals(4, remaining)
        assertFalse((element("drop-random") as HTMLButtonElement).disabled)
    }

    @Test
    fun separateRoundStartsCoveredWithSubmittedSettingsNotLaterEdits() {
        val board = Board()
        setRange("tiles-per-side", "3")
        setRange("tile-opacity", "60")
        val round = Round(Picture("images/lake.webp"), board.side, board.opacityPercent, "de", false)
        setRange("tiles-per-side", "5")
        setRange("tile-opacity", "100")
        board.reset(true)
        element("reveal").click()
        board.configure(round)
        board.reset(true)
        assertEquals(9, remaining)
        assertEquals("0.6", element("tiles").style.getPropertyValue("--opacity"))
        assertTrue(element("enlarge").hidden)
    }

    @Test
    fun largestBoardHasOneTabStopAndCanBeRevealedAtOnce() {
        val board = Board()
        setRange("tiles-per-side", "20")
        board.reset(true)
        assertEquals(400, remaining)
        assertEquals(1, document.querySelectorAll("#tiles [tabindex='0']").length)
        element("reveal").click()
        assertEquals(0, remaining)
    }
}
