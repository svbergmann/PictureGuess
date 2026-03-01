package com.github.svbergmann.pictureguess

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.Element
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLDivElement
import org.w3c.dom.HTMLImageElement
import org.w3c.dom.HTMLInputElement
import org.w3c.fetch.Response
import org.w3c.files.File
import org.w3c.files.FileReader
import kotlin.js.Promise
import kotlin.math.pow
import kotlin.random.Random

private const val ROUTE_SETUP = "#/setup"
private const val ROUTE_PLAY = "#/play"

enum class Language {
    DE,
    EN,
}

data class GameState(
    var gridSize: Int = 8,
    var tileOpacityPercent: Int = 100,
    var tileCount: Int = 0,
    var imageUrl: String? = null,
    var language: Language = Language.DE,
    var darkMode: Boolean = true,
)

data class SearchImage(
    val title: String,
    val previewUrl: String,
    val fullUrl: String,
)

data class InputControl(
    val wrapper: Element,
    val label: Element,
    val input: HTMLInputElement,
)

data class UiRefs(
    val setupRoute: Element,
    val playRoute: Element,
    val title: Element,
    val subtitle: Element,
    val languageToggleButton: HTMLButtonElement,
    val darkModeButton: HTMLButtonElement,
    val imageControl: InputControl,
    val fileChooseButton: HTMLButtonElement,
    val fileNameText: Element,
    val tilesPerSideControl: InputControl,
    val opacityControl: InputControl,
    val applyTilesButton: HTMLButtonElement,
    val searchQueryControl: InputControl,
    val searchImagesButton: HTMLButtonElement,
    val searchResults: Element,
    val startPlayButton: HTMLButtonElement,
    val setupPreview: HTMLDivElement,
    val playImageLayer: HTMLDivElement,
    val tileLayer: HTMLDivElement,
    val dropRandomButton: HTMLButtonElement,
    val resetTilesButton: HTMLButtonElement,
    val backToSetupButton: HTMLButtonElement,
    val tileCountBadge: Element,
    val setupStatus: Element,
    val playStatus: Element,
)

/**
 * Starts the app, wires global event handlers, and renders the current route.
 */
fun main() {
    val state = GameState()
    val ui = buildUi()
    bindEvents(state, ui)
    updateLanguageUi(state, ui)
    applyTileOpacity(state, ui)
    applyTheme(state)

    window.onhashchange = {
        renderRoute(state, ui)
    }

    if (window.location.hash.isBlank()) {
        window.location.hash = ROUTE_SETUP.removePrefix("#")
    }
    renderRoute(state, ui)
}

/**
 * Creates and attaches the full UI structure, returning references to key elements.
 */
private fun buildUi(): UiRefs {
    val app = requireNotNull(document.getElementById("app"))

    val topBar = create("div", "topbar")
    app.appendChild(topBar)

    val intro = create("header", "intro")
    topBar.appendChild(intro)

    val title = create("h1")
    intro.appendChild(title)

    val subtitle = create("p")
    intro.appendChild(subtitle)

    val langPicker = create("div", "lang-picker")
    topBar.appendChild(langPicker)

    val languageToggleButton = createButton(langPicker, "", "language-toggle")
    val darkModeButton = createButton(langPicker, "", "darkmode-toggle")

    val setupRoute = create("section", "route")
    setupRoute.id = "route-setup"
    app.appendChild(setupRoute)

    val setupControls = create("section", "controls")
    setupRoute.appendChild(setupControls)

    val imageControl =
        createInputControl(
            parent = setupControls,
            label = "",
            id = "image-upload",
            type = "file",
            placeholder = null,
        ).also { it.input.accept = "image/*" }
    imageControl.input.classList.add("visually-hidden")

    val filePickerRow = create("div", "file-picker-row")
    imageControl.wrapper.appendChild(filePickerRow)
    val fileChooseButton = createButton(filePickerRow, "", "file-choose")
    val fileNameText = create("span", "file-name")
    filePickerRow.appendChild(fileNameText)

    val tilesPerSideControl =
        createInputControl(
            parent = setupControls,
            label = "",
            id = "tiles-per-side",
            type = "number",
            placeholder = null,
            compact = true,
        ).also {
            it.input.min = "2"
            it.input.max = "20"
            it.input.step = "1"
            it.input.value = "8"
        }

    val opacityControl =
        createInputControl(
            parent = setupControls,
            label = "",
            id = "tile-opacity",
            type = "number",
            placeholder = null,
            compact = true,
        ).also {
            it.input.min = "0"
            it.input.max = "100"
            it.input.step = "1"
            it.input.value = "100"
        }

    val applyTilesButton = createButton(setupControls, "", "apply-tiles")

    val searchControls = create("section", "controls")
    setupRoute.appendChild(searchControls)

    val searchQueryControl =
        createInputControl(
            parent = searchControls,
            label = "",
            id = "search-query",
            type = "text",
            placeholder = "",
        )

    val searchImagesButton = createButton(searchControls, "", "search-images")
    searchQueryControl.wrapper.classList.add("with-action")
    val searchInputRow = create("div", "input-action-row")
    searchQueryControl.wrapper.removeChild(searchQueryControl.input)
    searchInputRow.appendChild(searchQueryControl.input)
    searchInputRow.appendChild(searchImagesButton)
    searchQueryControl.wrapper.appendChild(searchInputRow)

    val searchResults = create("section", "search-results hidden")
    searchResults.id = "search-results"
    setupRoute.appendChild(searchResults)

    val previewWrap = create("section", "board-wrap")
    setupRoute.appendChild(previewWrap)

    val setupPreview = create("div", "board setup-preview") as HTMLDivElement
    previewWrap.appendChild(setupPreview)

    val startRow = create("section", "actions")
    setupRoute.appendChild(startRow)
    val startPlayButton = createButton(startRow, "", "start-play")

    val setupStatus = create("p", "status")
    setupRoute.appendChild(setupStatus)

    val playRoute = create("section", "route")
    playRoute.id = "route-play"
    app.appendChild(playRoute)

    val boardWrap = create("section", "board-wrap")
    playRoute.appendChild(boardWrap)

    val board = create("div", "board")
    boardWrap.appendChild(board)

    val playImageLayer = create("div", "image-layer") as HTMLDivElement
    board.appendChild(playImageLayer)

    val tileLayer = create("div", "tile-layer") as HTMLDivElement
    board.appendChild(tileLayer)

    val actions = create("section", "actions")
    playRoute.appendChild(actions)

    val dropRandomButton = createButton(actions, "", "drop-random")
    val resetTilesButton = createButton(actions, "", "reset-tiles")
    val backToSetupButton = createButton(actions, "", "back-setup")

    val tileCountBadge = create("span", "pill")
    tileCountBadge.id = "tile-count"
    actions.appendChild(tileCountBadge)

    val playStatus = create("p", "status")
    playRoute.appendChild(playStatus)

    return UiRefs(
        setupRoute = setupRoute,
        playRoute = playRoute,
        title = title,
        subtitle = subtitle,
        languageToggleButton = languageToggleButton,
        darkModeButton = darkModeButton,
        imageControl = imageControl,
        fileChooseButton = fileChooseButton,
        fileNameText = fileNameText,
        tilesPerSideControl = tilesPerSideControl,
        opacityControl = opacityControl,
        applyTilesButton = applyTilesButton,
        searchQueryControl = searchQueryControl,
        searchImagesButton = searchImagesButton,
        searchResults = searchResults,
        startPlayButton = startPlayButton,
        setupPreview = setupPreview,
        playImageLayer = playImageLayer,
        tileLayer = tileLayer,
        dropRandomButton = dropRandomButton,
        resetTilesButton = resetTilesButton,
        backToSetupButton = backToSetupButton,
        tileCountBadge = tileCountBadge,
        setupStatus = setupStatus,
        playStatus = playStatus,
    )
}

/**
 * Binds all user interactions for setup and play mode to stateful handlers.
 */
private fun bindEvents(
    state: GameState,
    ui: UiRefs,
) {
    setStatus(ui.setupStatus, t(state.language, "status_setup_initial"), isError = false)

    ui.fileChooseButton.addEventListener("click", {
        ui.imageControl.input.click()
    })

    ui.languageToggleButton.addEventListener("click", {
        state.language =
            if (state.language == Language.DE) {
                Language.EN
            } else {
                Language.DE
            }
        updateLanguageUi(state, ui)
    })

    ui.darkModeButton.addEventListener("click", {
        state.darkMode = !state.darkMode
        applyTheme(state)
        updateLanguageUi(state, ui)
    })

    ui.imageControl.input.addEventListener("change", {
        val selected = ui.imageControl.input.files?.item(0)
        if (selected == null) {
            ui.fileNameText.textContent = t(state.language, "file_none_selected")
            setStatus(ui.setupStatus, t(state.language, "status_select_image_first"), isError = true)
            return@addEventListener
        }
        ui.fileNameText.textContent = selected.name

        loadImageFile(selected) { dataUrl ->
            state.imageUrl = dataUrl
            applyImage(state, ui)
            setStatus(ui.setupStatus, t(state.language, "status_image_loaded"), isError = false)
        }
    })

    ui.applyTilesButton.addEventListener("click", {
        if (applySettingsFromInputs(state, ui, showSuccess = true)) {
            rebuildTiles(ui.tileLayer, state, ui.tileCountBadge)
        }
    })

    ui.searchImagesButton.addEventListener("click", {
        val query = ui.searchQueryControl.input.value.trim()
        if (query.isBlank()) {
            setStatus(ui.setupStatus, t(state.language, "status_search_term_required"), isError = true)
            return@addEventListener
        }

        ui.searchImagesButton.disabled = true
        ui.searchImagesButton.textContent = t(state.language, "btn_searching")
        setStatus(ui.setupStatus, t(state.language, "status_searching"), isError = false)

        searchCommonsImages(query)
            .then { images ->
                renderSearchResults(images, ui, state)
                if (images.isEmpty()) {
                    ui.searchResults.classList.add("hidden")
                    setStatus(ui.setupStatus, t(state.language, "status_no_results"), isError = true)
                } else {
                    ui.searchResults.classList.remove("hidden")
                    setStatus(ui.setupStatus, t(state.language, "status_select_result"), isError = false)
                }
                null
            }
            .catch {
                setStatus(ui.setupStatus, t(state.language, "status_search_failed"), isError = true)
                null
            }
            .finally {
                ui.searchImagesButton.disabled = false
                ui.searchImagesButton.textContent = t(state.language, "btn_search")
            }
    })
    ui.searchQueryControl.input.addEventListener("keydown", { event ->
        val key = event.asDynamic().key as? String
        if (key == "Enter") {
            event.preventDefault()
            ui.searchImagesButton.click()
        }
    })

    ui.startPlayButton.addEventListener("click", {
        if (!applySettingsFromInputs(state, ui, showSuccess = false)) {
            return@addEventListener
        }

        if (state.imageUrl == null) {
            setStatus(ui.setupStatus, t(state.language, "status_load_before_play"), isError = true)
            return@addEventListener
        }

        window.location.hash = ROUTE_PLAY.removePrefix("#")
    })

    ui.dropRandomButton.addEventListener("click", {
        val tiles = ui.tileLayer.getElementsByClassName("tile")
        if (tiles.length == 0) {
            setStatus(ui.playStatus, t(state.language, "status_all_tiles_dropped"), isError = true)
            return@addEventListener
        }

        val randomTile = tiles.item(Random.nextInt(tiles.length)) as HTMLButtonElement
        dropTile(randomTile, state, ui.tileCountBadge)
    })

    ui.resetTilesButton.addEventListener("click", {
        rebuildTiles(ui.tileLayer, state, ui.tileCountBadge)
        setStatus(ui.playStatus, t(state.language, "status_tiles_reset"), isError = false)
    })

    ui.backToSetupButton.addEventListener("click", {
        window.location.hash = ROUTE_SETUP.removePrefix("#")
    })
}

/**
 * Shows the requested hash route and enforces setup prerequisites before play mode.
 */
private fun renderRoute(
    state: GameState,
    ui: UiRefs,
) {
    when (window.location.hash) {
        ROUTE_PLAY -> {
            if (state.imageUrl == null) {
                window.location.hash = ROUTE_SETUP.removePrefix("#")
                setStatus(ui.setupStatus, t(state.language, "status_load_before_enter_play"), isError = true)
                return
            }

            ui.setupRoute.classList.add("hidden")
            ui.playRoute.classList.remove("hidden")
            applyTileOpacity(state, ui)
            rebuildTiles(ui.tileLayer, state, ui.tileCountBadge)
            setStatus(ui.playStatus, t(state.language, "status_play_ready"), isError = false)
        }

        else -> {
            if (window.location.hash != ROUTE_SETUP) {
                window.location.hash = ROUTE_SETUP.removePrefix("#")
            }
            ui.setupRoute.classList.remove("hidden")
            ui.playRoute.classList.add("hidden")
        }
    }
}

/**
 * Validates setup inputs, persists values to state, and applies immediate visual changes.
 */
private fun applySettingsFromInputs(
    state: GameState,
    ui: UiRefs,
    showSuccess: Boolean,
): Boolean {
    val gridSize = ui.tilesPerSideControl.input.value.trim().toIntOrNull()
    if (gridSize == null || gridSize !in 2..20) {
        setStatus(ui.setupStatus, t(state.language, "status_tiles_range_error"), isError = true)
        return false
    }

    val opacity = ui.opacityControl.input.value.trim().toIntOrNull()
    if (opacity == null || opacity !in 0..100) {
        setStatus(ui.setupStatus, t(state.language, "status_opacity_range_error"), isError = true)
        return false
    }

    state.gridSize = gridSize
    state.tileOpacityPercent = opacity
    applyTileOpacity(state, ui)

    if (showSuccess) {
        setStatus(ui.setupStatus, settingsSavedMessage(state.language, gridSize, opacity), isError = false)
    }
    return true
}

/**
 * Applies the configured tile opacity to the tile layer via a CSS variable.
 */
private fun applyTileOpacity(
    state: GameState,
    ui: UiRefs,
) {
    val opacity = (state.tileOpacityPercent.coerceIn(0, 100) / 100.0).toString()
    ui.tileLayer.style.setProperty("--tile-opacity", opacity)
}

/**
 * Applies the selected image URL to both setup preview and play board backgrounds.
 */
private fun applyImage(
    state: GameState,
    ui: UiRefs,
) {
    val imageUrl = state.imageUrl ?: return
    ui.setupPreview.style.backgroundImage = "url('$imageUrl')"
    ui.playImageLayer.style.backgroundImage = "url('$imageUrl')"
}

/**
 * Renders Wikimedia search results and handles selecting one as the active image.
 */
private fun renderSearchResults(
    images: Array<SearchImage>,
    ui: UiRefs,
    state: GameState,
) {
    ui.searchResults.innerHTML = ""
    ui.searchResults.classList.remove("hidden")

    images.forEach { image ->
        val card = create("button", "search-card") as HTMLButtonElement
        card.type = "button"

        val thumb = create("img", "search-thumb") as HTMLImageElement
        thumb.src = image.previewUrl
        thumb.alt = image.title
        card.appendChild(thumb)

        val title = create("span", "search-title")
        title.textContent = image.title
        card.appendChild(title)

        card.addEventListener("click", {
            state.imageUrl = image.fullUrl
            applyImage(state, ui)
            ui.searchResults.innerHTML = ""
            ui.searchResults.classList.add("hidden")
            setStatus(ui.setupStatus, t(state.language, "status_image_selected"), isError = false)
        })

        ui.searchResults.appendChild(card)
    }
}

/**
 * Queries Wikimedia Commons for matching images and returns normalized results.
 */
private fun searchCommonsImages(query: String): Promise<Array<SearchImage>> {
    val encoded = window.asDynamic().encodeURIComponent(query) as String
    val url =
        "https://commons.wikimedia.org/w/api.php" +
            "?action=query" +
            "&generator=search" +
            "&gsrsearch=$encoded" +
            "&gsrnamespace=6" +
            "&gsrlimit=24" +
            "&prop=imageinfo" +
            "&iiprop=url" +
            "&iiurlwidth=320" +
            "&format=json" +
            "&origin=*"

    return window.fetch(url)
        .then { response: Response ->
            if (!response.ok) {
                throw IllegalStateException("Image search request failed.")
            }
            response.json()
        }
        .then { payload ->
            parseCommonsResults(payload)
        }
}

/**
 * Parses Wikimedia API payloads into internal search result models.
 */
private fun parseCommonsResults(payload: dynamic): Array<SearchImage> {
    val pages = payload?.query?.pages ?: return emptyArray()
    val values = js("Object.values")(pages) as Array<dynamic>

    return values.mapNotNull { page ->
        val info =
            try {
                (page.imageinfo as Array<dynamic>).getOrNull(0)
            } catch (_: Throwable) {
                null
            }

        val sourceUrl = info?.url as? String ?: return@mapNotNull null
        val previewUrl = (info.thumburl as? String) ?: sourceUrl
        val fullUrl = previewUrl
        val title = ((page.title as? String) ?: "Image").removePrefix("File:")
        SearchImage(title = title, previewUrl = previewUrl, fullUrl = fullUrl)
    }.toTypedArray()
}

/**
 * Recreates the overlay tile grid for the current grid size and resets tile counters.
 */
private fun rebuildTiles(
    tileLayer: HTMLDivElement,
    state: GameState,
    tileCountBadge: Element,
) {
    tileLayer.innerHTML = ""

    val width = 100.0 / state.gridSize
    val height = 100.0 / state.gridSize
    val totalTiles = state.gridSize.toDouble().pow(2.0).toInt()

    repeat(totalTiles) { index ->
        val row = index / state.gridSize
        val col = index % state.gridSize

        val tile = document.createElement("button") as HTMLButtonElement
        tile.className = "tile"
        tile.style.left = "${col * width}%"
        tile.style.top = "${row * height}%"
        tile.style.width = "$width%"
        tile.style.height = "$height%"
        tile.type = "button"
        tile.setAttribute("aria-label", "Tile ${index + 1}")
        tile.addEventListener("click", {
            dropTile(tile, state, tileCountBadge)
        })

        tileLayer.appendChild(tile)
    }

    state.tileCount = totalTiles
    updateTileCount(tileCountBadge, state)
}

/**
 * Animates and removes a single tile, then updates the remaining tile count.
 */
private fun dropTile(
    tile: HTMLButtonElement,
    state: GameState,
    tileCountBadge: Element,
) {
    if (tile.classList.contains("dropping")) {
        return
    }

    tile.disabled = true
    tile.classList.add("dropping")
    window.setTimeout({
        tile.remove()
        state.tileCount = (state.tileCount - 1).coerceAtLeast(0)
        updateTileCount(tileCountBadge, state)
    }, 220)
}

/**
 * Reads a local image file as a data URL and returns it through the callback.
 */
private fun loadImageFile(
    file: File,
    onDone: (String) -> Unit,
) {
    val reader = FileReader()
    reader.onload = {
        val dataUrl = reader.result?.toString()
        if (dataUrl != null) {
            onDone(dataUrl)
        }
        null
    }
    reader.readAsDataURL(file)
}

/**
 * Updates all translatable labels, button texts, and localized status outputs.
 */
private fun updateLanguageUi(
    state: GameState,
    ui: UiRefs,
) {
    ui.title.textContent = t(state.language, "title")
    ui.subtitle.textContent = t(state.language, "subtitle")

    ui.imageControl.label.textContent = t(state.language, "label_image")
    ui.fileChooseButton.textContent = t(state.language, "btn_choose_file")
    if ((ui.imageControl.input.files?.length ?: 0) == 0) {
        ui.fileNameText.textContent = t(state.language, "file_none_selected")
    }
    ui.tilesPerSideControl.label.textContent = t(state.language, "label_tiles_per_side")
    ui.opacityControl.label.textContent = t(state.language, "label_tile_opacity")
    ui.searchQueryControl.label.textContent = t(state.language, "label_search_images")

    ui.searchQueryControl.input.placeholder = t(state.language, "placeholder_search")

    ui.applyTilesButton.textContent = t(state.language, "btn_apply_settings")
    ui.searchImagesButton.textContent = t(state.language, "btn_search")
    ui.startPlayButton.textContent = t(state.language, "btn_start_play")
    ui.dropRandomButton.textContent = t(state.language, "btn_drop_random")
    ui.resetTilesButton.textContent = t(state.language, "btn_reset_tiles")
    ui.backToSetupButton.textContent = t(state.language, "btn_back_to_setup")

    ui.languageToggleButton.textContent = t(state.language, "lang_toggle")
    ui.languageToggleButton.title = t(state.language, "lang_toggle_title")
    ui.darkModeButton.textContent =
        if (state.darkMode) {
            "☀️"
        } else {
            "🌙"
        }
    ui.darkModeButton.title =
        if (state.darkMode) {
            t(state.language, "btn_light_mode")
        } else {
            t(state.language, "btn_dark_mode")
        }

    setStatus(ui.setupStatus, t(state.language, "status_setup_initial"), isError = false)
    setStatus(ui.playStatus, t(state.language, "status_play_ready"), isError = false)
    updateTileCount(ui.tileCountBadge, state)
}

/**
 * Toggles the global dark theme class on the document body.
 */
private fun applyTheme(state: GameState) {
    document.body?.classList?.toggle("dark", state.darkMode)
}

/**
 * Updates the tile counter badge text using the active language.
 */
private fun updateTileCount(
    tileCountBadge: Element,
    state: GameState,
) {
    tileCountBadge.textContent =
        when (state.language) {
            Language.DE -> "Verbleibende Kacheln: ${state.tileCount}"
            Language.EN -> "Tiles left: ${state.tileCount}"
        }
}

/**
 * Builds a localized summary message after applying setup settings.
 */
private fun settingsSavedMessage(
    language: Language,
    gridSize: Int,
    opacity: Int,
): String {
    return when (language) {
        Language.DE -> "Einstellungen gespeichert: ${gridSize}x$gridSize, Deckkraft $opacity%."
        Language.EN -> "Settings saved: ${gridSize}x$gridSize, opacity $opacity%."
    }
}

/**
 * Returns a localized string for the given key and language.
 */
private fun t(
    language: Language,
    key: String,
): String {
    return when (language) {
        Language.DE -> deTexts[key] ?: key
        Language.EN -> enTexts[key] ?: key
    }
}

private val deTexts =
    mapOf(
        "title" to "Picture Guess",
        "subtitle" to "Erst konfigurieren, dann in den Spielmodus wechseln und gemeinsam raten.",
        "label_image" to "Bild",
        "btn_choose_file" to "Datei wählen",
        "file_none_selected" to "Keine Datei ausgewählt",
        "label_tiles_per_side" to "Kacheln pro Seite",
        "label_tile_opacity" to "Kachel-Deckkraft (%)",
        "label_search_images" to "Freie Bilder suchen",
        "placeholder_search" to "z. B. bekannte Wahrzeichen",
        "btn_apply_settings" to "Einstellungen anwenden",
        "btn_search" to "Bilder suchen",
        "btn_searching" to "Suche...",
        "btn_start_play" to "Spielmodus starten",
        "btn_dark_mode" to "Dunkelmodus",
        "btn_light_mode" to "Hellmodus",
        "btn_drop_random" to "Zufällige Kachel entfernen",
        "btn_reset_tiles" to "Kacheln zurücksetzen",
        "btn_back_to_setup" to "Zurück zur Konfiguration",
        "lang_toggle" to "🇩🇪 DE",
        "lang_toggle_title" to "Zu Englisch wechseln",
        "status_setup_initial" to "Lade ein Bild hoch oder suche eines, um zu starten.",
        "status_play_ready" to "Bereit. Entferne zufällige Kacheln für den Raum.",
        "status_select_image_first" to "Bitte zuerst eine Bilddatei auswählen.",
        "status_tiles_range_error" to "Kacheln pro Seite müssen zwischen 2 und 20 liegen.",
        "status_opacity_range_error" to "Deckkraft muss zwischen 0 und 100 liegen.",
        "status_search_term_required" to "Bitte zuerst einen Suchbegriff eingeben.",
        "status_searching" to "Suche freie Bilder...",
        "status_no_results" to "Keine Treffer gefunden. Bitte anderen Begriff versuchen.",
        "status_search_failed" to "Suche fehlgeschlagen. Bitte erneut versuchen.",
        "status_select_result" to "Wähle ein Ergebnis aus.",
        "status_image_loaded" to "Bild geladen.",
        "status_image_selected" to "Bild ausgewählt.",
        "status_load_before_play" to "Lade ein Bild, bevor du den Spielmodus startest.",
        "status_load_before_enter_play" to "Lade ein Bild, bevor du den Spielmodus öffnest.",
        "status_all_tiles_dropped" to "Alle Kacheln sind bereits entfernt.",
        "status_tiles_reset" to "Kacheln zurückgesetzt.",
    )

private val enTexts =
    mapOf(
        "title" to "Picture Guess",
        "subtitle" to "Configure first, then switch to play mode for room guessing.",
        "label_image" to "Image",
        "btn_choose_file" to "Choose file",
        "file_none_selected" to "No file selected",
        "label_tiles_per_side" to "Tiles per side",
        "label_tile_opacity" to "Tile opacity (%)",
        "label_search_images" to "Search free images",
        "placeholder_search" to "e.g. famous landmarks",
        "btn_apply_settings" to "Apply settings",
        "btn_search" to "Search images",
        "btn_searching" to "Searching...",
        "btn_start_play" to "Start Play Mode",
        "btn_dark_mode" to "Dark mode",
        "btn_light_mode" to "Light mode",
        "btn_drop_random" to "Drop random tile",
        "btn_reset_tiles" to "Reset tiles",
        "btn_back_to_setup" to "Back to setup",
        "lang_toggle" to "🇬🇧 EN",
        "lang_toggle_title" to "Switch to German",
        "status_setup_initial" to "Upload an image or search for one to start.",
        "status_play_ready" to "Ready. Drop random tiles for the room.",
        "status_select_image_first" to "Select an image file first.",
        "status_tiles_range_error" to "Tiles per side must be between 2 and 20.",
        "status_opacity_range_error" to "Opacity must be between 0 and 100.",
        "status_search_term_required" to "Type a search term first.",
        "status_searching" to "Searching free images...",
        "status_no_results" to "No results found. Try another term.",
        "status_search_failed" to "Search failed. Please try again.",
        "status_select_result" to "Select one result to use it.",
        "status_image_loaded" to "Image loaded.",
        "status_image_selected" to "Image selected.",
        "status_load_before_play" to "Load an image before starting play mode.",
        "status_load_before_enter_play" to "Load an image before entering play mode.",
        "status_all_tiles_dropped" to "All tiles are already dropped.",
        "status_tiles_reset" to "Tiles reset.",
    )

/**
 * Sets status text and error styling for setup or play feedback messages.
 */
private fun setStatus(
    status: Element,
    message: String,
    isError: Boolean,
) {
    status.textContent = message
    status.classList.remove("error")
    if (isError) {
        status.classList.add("error")
    }
}

/**
 * Creates a DOM element with an optional class name.
 */
private fun create(
    tag: String,
    className: String? = null,
): Element {
    val element = document.createElement(tag)
    if (className != null) {
        element.className = className
    }
    return element
}

/**
 * Creates a button element, configures it, and appends it to the given parent.
 */
private fun createButton(
    parent: Element,
    text: String,
    id: String,
): HTMLButtonElement {
    val button = create("button") as HTMLButtonElement
    button.id = id
    button.type = "button"
    button.textContent = text
    parent.appendChild(button)
    return button
}

/**
 * Creates a labeled input control block and returns references to wrapper, label, and input.
 */
private fun createInputControl(
    parent: Element,
    label: String,
    id: String,
    type: String,
    placeholder: String?,
    compact: Boolean = false,
): InputControl {
    val wrapperClass = if (compact) "control compact" else "control"
    val wrapper = create("label", wrapperClass)

    val title = create("span")
    title.textContent = label
    wrapper.appendChild(title)

    val input = create("input") as HTMLInputElement
    input.id = id
    input.type = type
    if (placeholder != null) {
        input.placeholder = placeholder
    }
    wrapper.appendChild(input)

    parent.appendChild(wrapper)
    return InputControl(wrapper, title, input)
}
