package com.github.svbergmann.pictureguess

import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.html.dom.append
import org.w3c.dom.HTMLDialogElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLImageElement
import org.w3c.dom.asList

internal fun element(id: String) = document.getElementById(id) as HTMLElement

internal fun text(
    de: String,
    en: String,
) = if (document.documentElement?.getAttribute("lang") == "en") en else de

internal fun HTMLElement.describe(description: String) {
    title = description
    setAttribute("aria-label", description)
}

fun main() {
    requireNotNull(document.body).append.renderApp()
    val root = requireNotNull(document.documentElement)
    val storage = runCatching { window.localStorage }.getOrNull()
    val board = Board()
    val images = Pictures()

    fun preferences(
        language: String,
        light: Boolean,
    ) {
        root.setAttribute("lang", language)
        root.classList.toggle("light", light)
        element("language-toggle").describe(text("Zu Englisch wechseln", "Switch to German"))
        element("darkmode-toggle").describe(if (light) text("Dunkelmodus", "Dark mode") else text("Hellmodus", "Light mode"))
        element("help").describe(text("Spielanleitung", "How to play"))
        element("enlarge").describe(text("Bild vergrößern", "Enlarge picture"))
        document.querySelectorAll("dialog .icon").asList().forEach {
            (it as HTMLElement).describe(text("Schließen", "Close"))
        }
        board.translate()
        images.translate()
    }

    preferences(if (storage?.getItem("language") == "en") "en" else "de", storage?.getItem("theme") == "light")
    element("language-toggle").onclick = {
        val language = text("en", "de")
        preferences(language, root.classList.contains("light"))
        storage?.setItem("language", language)
    }
    element("darkmode-toggle").onclick = {
        val light = root.classList.toggle("light")
        preferences(text("de", "en"), light)
        storage?.setItem("theme", if (light) "light" else "dark")
    }
    element("help").onclick = { (element("instructions") as HTMLDialogElement).showModal() }
    element("enlarge").onclick = {
        val dialog = element("zoom") as HTMLDialogElement
        (dialog.querySelector("img") as HTMLImageElement).src = (element("picture") as HTMLImageElement).src
        dialog.showModal()
    }

    fun renderRoute() {
        val playing = window.location.hash == "#/play"
        if (!playing && window.location.hash != "#/setup") {
            window.history.replaceState(null, "", "#/setup")
        }
        document.body?.classList?.toggle("playing", playing)
        board.reset(playing)
        if (playing) element("drop-random").focus()
        window.scrollTo(0.0, 0.0)
    }

    val playTab =
        PlayTab { round ->
            document.querySelectorAll("dialog[open]").asList().forEach { (it as HTMLDialogElement).close() }
            window.history.replaceState(null, "", "#/play")
            preferences(round.language, round.light)
            board.configure(round)
            images.startRound(round.picture)
            renderRoute()
        }
    element("start-tab").onclick = {
        val round = Round(images.selected, board.side, board.opacityPercent, text("de", "en"), root.classList.contains("light"))
        element("tab-error").hidden = playTab.open(round)
    }
    element("start-play").onclick = {
        element("tab-error").hidden = true
        window.location.hash = "/play"
    }
    window.onhashchange = { renderRoute() }
    renderRoute()
}
