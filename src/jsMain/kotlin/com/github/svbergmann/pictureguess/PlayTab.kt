package com.github.svbergmann.pictureguess

import kotlinx.browser.window
import kotlinx.js.JsPlainObject
import org.w3c.dom.Window

private const val READY = "pictureguess:ready"

// The browser can clone these plain objects directly, including an uploaded File.
@JsPlainObject
internal external interface Round {
    val picture: Picture
    val side: Int
    val opacity: Int
    val language: String
    val light: Boolean
}

internal fun readRound(message: Any?): Round? {
    val round = message.unsafeCast<Round?>()
    val picture = round?.picture ?: return null
    if (picture.file == null && picture.url.isNullOrBlank()) return null
    if (round.side !in 2..20 || round.opacity !in 0..100) return null
    if (round.language != "de" && round.language != "en") return null
    return round
}

internal class PlayTab(
    start: (Round) -> Unit,
) {
    private val origin = window.location.origin
    private val appUrl = window.location.href.substringBefore('#')
    private val setup = window.opener.unsafeCast<Window?>()
    private var player: Window? = null
    private var round: Round? = null

    init {
        window.onmessage = { event ->
            if (event.origin == origin && event.source != null) {
                when {
                    event.source === gameTab(setup) -> readRound(event.data)?.let(start)
                    event.source === gameTab(player) && event.data == READY -> player?.postMessage(round, origin)
                }
            }
        }
        if (origin != "null" && window.location.hash == "#/play") gameTab(setup)?.postMessage(READY, origin)
    }

    // Don't send a local file to a tab that has navigated away, even on the same origin.
    private fun gameTab(tab: Window?): Window? =
        tab?.takeIf { !it.closed && runCatching { it.location.href.substringBefore('#') == appUrl }.getOrDefault(false) }

    fun open(snapshot: Round): Boolean {
        // A new or reloaded tab asks for the last submitted round, never the setup draft.
        if (origin == "null") return false
        val tab = gameTab(player)
        if (tab == null) {
            player = window.open("#/play", "_blank") ?: return false
        } else {
            tab.postMessage(snapshot, origin)
            tab.focus()
        }
        round = snapshot
        return true
    }
}
