package com.github.svbergmann.pictureguess

import kotlinx.html.FlowContent
import kotlinx.html.FlowOrPhrasingContent
import kotlinx.html.HTMLTag
import kotlinx.html.InputType
import kotlinx.html.TagConsumer
import kotlinx.html.a
import kotlinx.html.button
import kotlinx.html.dialog
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.header
import kotlinx.html.hidden
import kotlinx.html.hr
import kotlinx.html.id
import kotlinx.html.img
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.lang
import kotlinx.html.li
import kotlinx.html.main
import kotlinx.html.ol
import kotlinx.html.output
import kotlinx.html.p
import kotlinx.html.progress
import kotlinx.html.role
import kotlinx.html.section
import kotlinx.html.span
import kotlinx.html.svg
import kotlinx.html.visitTag
import org.w3c.dom.HTMLElement

private fun FlowOrPhrasingContent.caption(
    de: String,
    en: String,
) {
    span {
        lang = "de"
        +de
    }
    span {
        lang = "en"
        +en
    }
}

private fun FlowOrPhrasingContent.icon(
    name: String,
    classes: String? = null,
    iconId: String? = null,
) {
    svg(classes) {
        attributes["aria-hidden"] = "true"
        if (iconId != null) id = iconId
        val link = mapOf("href" to "assets/icons.svg#$name")
        HTMLTag("use", consumer, link, namespace, inlineTag = true, emptyTag = true).visitTag {}
    }
}

private fun FlowContent.action(
    key: String,
    symbol: String,
    de: String,
    en: String,
    classes: String? = null,
) {
    button(classes = classes) {
        id = key
        icon(symbol)
        caption(de, en)
    }
}

internal fun TagConsumer<HTMLElement>.renderApp() {
    div {
        id = "app"
        header {
            div("container bar") {
                a("#/setup", classes = "brand") {
                    img("", "assets/logo.svg") {
                        width = "38"
                        height = "38"
                    }
                    span {
                        +"Picture"
                        span { +"Guess" }
                    }
                }
                action("help", "circle-question-mark", "Spielanleitung", "How to play")
                span("divider") {}
                action("language-toggle", "globe", "DE", "EN")
                button(classes = "icon") {
                    id = "darkmode-toggle"
                    icon("sun")
                    icon("moon")
                }
            }
        }
        main("container") {
            div("setup") {
                h1 {
                    caption("Neues Spiel", "New game")
                    icon("rays", "rays")
                }
                p {
                    caption(
                        "Wähle ein Bild und passe die Kacheln für deine Runde an.",
                        "Pick a picture and adjust the tiles for your round.",
                    )
                }
            }
            a("#/setup", classes = "play") {
                id = "back-setup"
                icon("arrow-left")
                caption("Zurück zur Auswahl", "Back to setup")
            }
            div("stage") {
                preview()
                settings()
                playControls()
            }
        }
        dialogs()
    }
}

private fun FlowContent.preview() {
    div("preview") {
        div("board") {
            img("", "images/fox.webp") { id = "picture" }
            div { id = "tiles" }
            span("glass setup") {
                icon("eye")
                caption("Vorschau", "Preview")
            }
            button(classes = "glass icon") {
                id = "enlarge"
                icon("maximize")
            }
        }
        div("caption setup") {
            span {
                icon("layers")
                span { id = "tile-total" }
            }
            label {
                caption("Raster anzeigen", "Show grid")
                input(InputType.checkBox) {
                    id = "show-grid"
                    role = "switch"
                    checked = true
                }
            }
        }
        a(target = "_blank", classes = "setup") {
            id = "source"
            attributes["rel"] = "noopener noreferrer"
            hidden = true
            +"Wikimedia Commons"
            icon("external-link")
        }
    }
}

private fun FlowContent.settings() {
    section("panel setup") {
        id = "route-setup"
        h2 {
            icon("image")
            caption("Bild auswählen", "Choose a picture")
        }
        div("samples") {
            sample("fox", "Fuchs", "Fox")
            sample("lake", "Bergsee", "Mountain lake")
            sample("pug", "Mops", "Pug")
            sample("paris", "Eiffelturm", "Eiffel Tower")
            sample("bird", "Vogel", "Bird")
            icon("check", iconId = "selected")
        }
        div("choices") {
            input(InputType.file) {
                id = "image-upload"
                accept = "image/*"
                hidden = true
            }
            action("file-choose", "upload", "Hochladen", "Upload")
            action("open-search", "search", "Suchen", "Search")
        }
        status("image-status")
        hr {}
        slider("tiles-per-side", "size", "grid-3x3", "Rastergröße", "Grid size", 2..20, 8)
        slider("tile-opacity", "opacity", "contrast", "Kacheldeckkraft", "Tile opacity", 0..100, 100)
        action("start-play", "play", "Spiel starten", "Start game", "primary")
        action("start-tab", "external-link", "In separatem Tab spielen", "Play in a separate tab")
        p("error") {
            id = "tab-error"
            role = "alert"
            hidden = true
            caption(
                "Der Spieltab konnte nicht geöffnet werden. Erlaube Pop-ups oder starte das Spiel hier.",
                "Could not open the play tab. Allow pop-ups or start the game here.",
            )
        }
    }
}

private fun FlowContent.sample(
    name: String,
    de: String,
    en: String,
) {
    button {
        img(de, "images/$name.webp") {
            attributes["data-de"] = de
            attributes["data-en"] = en
        }
    }
}

private fun FlowContent.slider(
    key: String,
    result: String,
    symbol: String,
    de: String,
    en: String,
    range: IntRange,
    initial: Int,
) {
    label {
        htmlFor = key
        icon(symbol)
        caption(de, en)
        output {
            id = result
            htmlFor = key
        }
    }
    input(InputType.range) {
        id = key
        min = range.first.toString()
        max = range.last.toString()
        value = initial.toString()
    }
}

private fun FlowContent.playControls() {
    section("panel play") {
        id = "route-play"
        h1 { caption("Was ist das?", "What is it?") }
        p { caption("Tippe auf eine Kachel oder lass den Zufall entscheiden.", "Tap a tile or reveal one at random.") }
        status("play-status")
        div {
            id = "tile-count"
            role = "status"
        }
        progress {
            id = "progress"
            attributes["aria-labelledby"] = "tile-count"
        }
        action("drop-random", "shuffle", "Zufällige Kachel", "Reveal random tile", "primary")
        action("reveal", "eye", "Alle aufdecken", "Reveal all")
        action("reset-tiles", "rotate-ccw", "Neu starten", "Restart")
    }
}

private fun FlowContent.status(key: String) {
    p {
        id = key
        role = "status"
    }
}

private fun FlowContent.closeButton(classes: String = "icon") {
    form {
        attributes["method"] = "dialog"
        button(classes = classes) { icon("x") }
    }
}

private fun FlowContent.dialogs() {
    dialog {
        id = "instructions"
        attributes["aria-labelledby"] = "help-title"
        closeButton()
        h2 {
            id = "help-title"
            caption("Spielanleitung", "How to play")
        }
        ol {
            li {
                caption(
                    "Wähle ein Bild aus, lade ein eigenes hoch oder suche auf Wikimedia Commons.",
                    "Pick a picture, upload your own or search Wikimedia Commons.",
                )
            }
            li {
                caption(
                    "Stelle Rastergröße und Deckkraft ein. Beim Start sind alle Kacheln geschlossen.",
                    "Set the grid size and opacity. All tiles are covered at the start.",
                )
            }
            li {
                caption(
                    "Mit „In separatem Tab spielen“ bleibt die Auswahl hier. Starte die nächste Runde genauso im selben Spieltab.",
                    "Choose “Play in a separate tab” to keep setup here. Use it again to start the next round in the same play tab.",
                )
            }
            li {
                caption(
                    "Zeige das Spielfeld erst nach dem Start. Decke einzelne Kacheln auf oder wähle eine zufällige. Wer errät das Bild zuerst?",
                    "Now show the board to the players. Tap tiles or reveal them at random. Who can guess the picture first?",
                )
            }
        }
    }
    dialog {
        id = "search"
        attributes["aria-labelledby"] = "search-title"
        closeButton()
        h2 {
            id = "search-title"
            caption("Bild suchen", "Find a picture")
        }
        p { +"Wikimedia Commons" }
        form {
            id = "search-form"
            role = "search"
            input(InputType.search) {
                id = "search-query"
                required = true
                autoFocus = true
                attributes["aria-labelledby"] = "search-title"
            }
            action("search-images", "search", "Suchen", "Search", "primary")
        }
        status("search-status")
        div { id = "search-results" }
    }
    dialog {
        id = "zoom"
        attributes["aria-labelledby"] = "enlarge"
        closeButton("glass icon")
        img(alt = "") {}
    }
}
