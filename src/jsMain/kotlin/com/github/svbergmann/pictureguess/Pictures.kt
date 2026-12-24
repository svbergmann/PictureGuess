package com.github.svbergmann.pictureguess

import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.html.ImgLoading
import kotlinx.html.button
import kotlinx.html.dom.append
import kotlinx.html.img
import kotlinx.html.js.onClickFunction
import kotlinx.html.title
import kotlinx.js.JsPlainObject
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLDialogElement
import org.w3c.dom.HTMLImageElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.asList
import org.w3c.dom.url.URL
import org.w3c.fetch.Response
import org.w3c.files.File
import kotlin.js.Promise

@JsPlainObject
internal external interface Picture {
    val url: String?
    val title: String?
    val source: String?
    val file: File?
}

internal class Pictures {
    private val picture = element("picture") as HTMLImageElement
    private val samples = document.querySelectorAll(".samples button").asList().filterIsInstance<HTMLButtonElement>()
    private val upload = element("image-upload") as HTMLInputElement
    private val dialog = element("search") as HTMLDialogElement
    private val query = element("search-query") as HTMLInputElement
    private val searchButton = element("search-images") as HTMLButtonElement
    private val results = element("search-results")
    private val status = element("image-status")
    private val playStatus = element("play-status")
    private val starts = listOf("start-play", "start-tab").map { element(it) as HTMLButtonElement }
    private val tick = requireNotNull(document.getElementById("selected"))
    private var pending: HTMLImageElement? = null
    var selected = Picture(picture.src)
        private set

    init {
        samples.forEach { button ->
            val image = button.firstElementChild as HTMLImageElement
            button.onclick = { select(Picture(image.src)) }
        }
        markSample(samples.first())
        element("file-choose").onclick = { upload.click() }
        upload.onchange = {
            upload.files?.item(0)?.let { file ->
                select(Picture(file = file))
                upload.value = ""
            }
        }
        element("open-search").onclick = { dialog.showModal() }
        element("search-form").onsubmit = { event ->
            event.preventDefault()
            search(query.value.trim())
        }
    }

    fun translate() {
        samples.forEach {
            val image = it.firstElementChild as HTMLImageElement
            image.alt = image.getAttribute(text("data-de", "data-en")).orEmpty()
        }
        query.placeholder = text("z. B. Pinguin", "e.g. penguin")
        updateStatus(status.classList.contains("error"))
        searchButton.describe(text("Suchen", "Search"))
    }

    private fun updateStatus(error: Boolean = false) {
        val message =
            when {
                pending != null -> text("Bild wird geladen …", "Loading picture…")
                error -> text("Bild konnte nicht geladen werden.", "Could not load picture.")
                else -> ""
            }
        starts.forEach { it.disabled = pending != null || picture.hidden }
        status.classList.toggle("error", error)
        status.textContent = message.ifEmpty { selected.file?.name ?: selected.title.orEmpty() }
        playStatus.classList.toggle("error", error)
        playStatus.textContent = if (picture.hidden) message else ""
    }

    private fun markSample(selected: HTMLButtonElement?) {
        samples.forEach { it.setAttribute("aria-pressed", (it == selected).toString()) }
        if (selected == null) tick.remove() else selected.appendChild(tick)
    }

    fun startRound(choice: Picture) {
        // Never expose the previous answer through a new round's partially transparent tiles.
        picture.hidden = true
        select(choice)
    }

    // Only switch after decoding succeeds. A slow previous request must not overwrite a newer choice.
    private fun select(choice: Picture) {
        // Each tab owns its blob URL, so changing the preview cannot revoke the play image.
        val url = choice.file?.let { URL.createObjectURL(it) } ?: requireNotNull(choice.url)
        val image = document.createElement("img") as HTMLImageElement
        pending = image
        updateStatus()
        image.onload = {
            if (pending == image) {
                if (picture.src.startsWith("blob:")) URL.revokeObjectURL(picture.src)
                selected = choice
                val sample = samples.find { (it.firstElementChild as HTMLImageElement).src == url }
                picture.src = url
                picture.hidden = false
                picture.classList.toggle("custom", sample == null)
                markSample(sample)
                val attribution = element("source") as HTMLAnchorElement
                attribution.hidden = choice.source == null
                attribution.href = choice.source.orEmpty()
                pending = null
                updateStatus()
                if (window.location.hash == "#/play") element("drop-random").focus()
            } else if (url.startsWith("blob:")) {
                URL.revokeObjectURL(url)
            }
        }
        image.onerror = { _, _, _, _, _ ->
            if (url.startsWith("blob:")) URL.revokeObjectURL(url)
            if (pending == image) {
                pending = null
                updateStatus(error = true)
            }
        }
        image.src = url
    }

    private fun search(term: String): Promise<Unit>? {
        val message = element("search-status")
        if (searchButton.disabled) return null
        if (term.isBlank()) {
            message.textContent = text("Gib einen Suchbegriff ein.", "Enter a search term.")
            return null
        }
        results.textContent = ""
        searchButton.disabled = true
        message.textContent = text("Suche läuft …", "Searching…")
        return window
            .fetch(commonsUrl(term))
            .then { response: Response ->
                check(response.ok)
                response.json()
            }.then { payload ->
                val data = payload.unsafeCast<CommonsResponse>()
                if (data.error?.code == "cirrussearch-too-busy-error") {
                    message.textContent =
                        text("Wikimedia ist überlastet. Versuche es später erneut.", "Wikimedia is busy. Please try again later.")
                    return@then
                }
                data.images().forEach { image ->
                    results.append.button {
                        title = image.title.orEmpty()
                        img(image.title, image.url, loading = ImgLoading.lazy) {}
                        onClickFunction = {
                            dialog.close()
                            select(image)
                        }
                    }
                }
                message.textContent = if (results.childElementCount == 0) text("Keine Treffer.", "No results.") else ""
            }.catch {
                message.textContent = text("Suche fehlgeschlagen. Bitte erneut versuchen.", "Search failed. Please try again.")
            }.finally {
                searchButton.disabled = false
            }
    }
}
