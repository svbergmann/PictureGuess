package com.github.svbergmann.pictureguess

import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.html.ImgLoading
import kotlinx.html.button
import kotlinx.html.dom.append
import kotlinx.html.img
import kotlinx.html.js.onClickFunction
import kotlinx.html.title
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLDialogElement
import org.w3c.dom.HTMLImageElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.asList
import org.w3c.dom.url.URL
import org.w3c.fetch.Response
import kotlin.js.Promise

internal class Pictures {
    private val picture = element("picture") as HTMLImageElement
    private val samples = document.querySelectorAll(".samples button").asList().filterIsInstance<HTMLButtonElement>()
    private val upload = element("image-upload") as HTMLInputElement
    private val dialog = element("search") as HTMLDialogElement
    private val query = element("search-query") as HTMLInputElement
    private val searchButton = element("search-images") as HTMLButtonElement
    private val results = element("search-results")
    private val status = element("image-status")
    private val start = element("start-play") as HTMLButtonElement
    private val tick = requireNotNull(document.getElementById("selected"))
    private var pending: HTMLImageElement? = null

    init {
        samples.forEach { button ->
            val image = button.firstElementChild as HTMLImageElement
            button.onclick = { select(image.src, sample = button) }
        }
        markSample(samples.first())
        element("file-choose").onclick = { upload.click() }
        upload.onchange = {
            upload.files?.item(0)?.let { file ->
                select(URL.createObjectURL(file), file.name)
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
        if (status.classList.contains("error")) status.textContent = loadError()
        if (pending != null) status.textContent = loading()
        searchButton.describe(text("Suchen", "Search"))
    }

    private fun loading() = text("Bild wird geladen …", "Loading picture…")

    private fun loadError() = text("Bild konnte nicht geladen werden.", "Could not load picture.")

    private fun markSample(selected: HTMLButtonElement?) {
        samples.forEach { it.setAttribute("aria-pressed", (it == selected).toString()) }
        if (selected == null) tick.remove() else selected.appendChild(tick)
    }

    // Only switch after decoding succeeds. A slow previous request must not overwrite a newer choice.
    private fun select(
        url: String,
        name: String = "",
        sample: HTMLButtonElement? = null,
        source: String? = null,
    ) {
        val image = document.createElement("img") as HTMLImageElement
        pending = image
        start.disabled = true
        status.classList.remove("error")
        status.textContent = loading()
        image.onload = {
            if (pending == image) {
                if (picture.src.startsWith("blob:")) URL.revokeObjectURL(picture.src)
                picture.src = url
                picture.classList.toggle("custom", sample == null)
                markSample(sample)
                val attribution = element("source") as HTMLAnchorElement
                attribution.hidden = source == null
                attribution.href = source.orEmpty()
                status.textContent = name
                start.disabled = false
                pending = null
            } else if (url.startsWith("blob:")) {
                URL.revokeObjectURL(url)
            }
        }
        image.onerror = { _, _, _, _, _ ->
            if (url.startsWith("blob:")) URL.revokeObjectURL(url)
            if (pending == image) {
                status.classList.add("error")
                status.textContent = loadError()
                start.disabled = false
                pending = null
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
                        title = image.title
                        img(image.title, image.thumbnail, loading = ImgLoading.lazy) {}
                        onClickFunction = {
                            dialog.close()
                            select(image.thumbnail, image.title, source = image.source)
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
