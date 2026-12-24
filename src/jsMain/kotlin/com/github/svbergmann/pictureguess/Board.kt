package com.github.svbergmann.pictureguess

import kotlinx.browser.document
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLProgressElement
import org.w3c.dom.events.KeyboardEvent
import kotlin.random.Random

internal class Board {
    private val grid = element("tiles")
    private val size = element("tiles-per-side") as HTMLInputElement
    private val opacity = element("tile-opacity") as HTMLInputElement
    private val preview = element("show-grid") as HTMLInputElement
    val side get() = size.value.toInt()
    val opacityPercent get() = opacity.value.toInt()
    private val total get() = side * side
    private val tiles = mutableListOf<HTMLButtonElement>()
    private val covered get() = tiles.filterNot { it.disabled }

    init {
        size.oninput = { reset(false) }
        opacity.oninput = { updateOpacity() }
        preview.onchange = { grid.hidden = !preview.checked }
        grid.onclick = { event ->
            (event.target as? HTMLButtonElement)?.let { reveal(it) }
        }
        grid.onkeydown = { navigate(it) }
        element("drop-random").onclick = { covered.randomOrNull()?.let { reveal(it) } }
        element("reveal").onclick = {
            tiles.forEach { it.disabled = true }
            updateCount()
            element("reset-tiles").focus()
        }
        element("reset-tiles").onclick = { reset(true) }
    }

    // One tab stop, even on a 20 × 20 board. Arrow keys skip already revealed cells.
    private fun navigate(event: KeyboardEvent) {
        val tile = event.target as? HTMLButtonElement ?: return
        val step =
            when (event.key) {
                "ArrowLeft" -> -1
                "ArrowRight" -> 1
                "ArrowUp" -> -side
                "ArrowDown" -> side
                else -> return
            }
        event.preventDefault()
        var index = tiles.indexOf(tile) + step
        while (tiles.getOrNull(index)?.disabled == true) index += step
        tiles.getOrNull(index)?.let { next ->
            tile.tabIndex = -1
            next.tabIndex = 0
            next.focus()
        }
    }

    private fun reveal(tile: HTMLButtonElement) {
        // Keep the cell in the grid, but exclude it from the next draw immediately.
        val focused = document.activeElement == tile
        tile.disabled = true
        val left = covered
        if (tile.tabIndex == 0) left.firstOrNull()?.tabIndex = 0
        if (left.isEmpty()) {
            element("reset-tiles").focus()
        } else if (focused && tile.tabIndex == 0) {
            left.first().focus()
        }
        updateCount()
    }

    private fun updateOpacity() {
        element("opacity").textContent = "${opacity.value} %"
        opacity.style.setProperty("--value", "${opacity.value}%")
        grid.style.setProperty("--opacity", (opacityPercent / 100.0).toString())
    }

    fun configure(round: Round) {
        size.value = round.side.toString()
        opacity.value = round.opacity.toString()
    }

    fun reset(play: Boolean) {
        grid.hidden = !play && !preview.checked
        grid.style.setProperty("--size", side.toString())
        size.style.setProperty("--value", "${(side - size.min.toInt()) * 100.0 / (size.max.toInt() - size.min.toInt())}%")
        element("size").textContent = "$side × $side"
        updateOpacity()
        grid.textContent = ""
        tiles.clear()
        // A reproducible mid-round preview leaves the subject visible in the center.
        val random = Random(483)
        repeat(total) { index ->
            val cell = document.createElement(if (play) "button" else "span")
            if (play) {
                val tile = cell as HTMLButtonElement
                tile.tabIndex = if (index == 0) 0 else -1
                tiles.add(tile)
                tile.className = "tile"
            } else {
                val x = (index % side + 0.5) / side
                val y = (index / side + 0.5) / side
                if ((x !in 0.26..0.74 || y !in 0.26..0.74) && random.nextDouble() < 0.30) cell.className = "tile"
            }
            grid.appendChild(cell)
        }
        translate()
    }

    fun translate() {
        element("tile-total").textContent = "$total " + text("Kacheln", "tiles")
        tiles.forEachIndexed { index, tile ->
            tile.setAttribute("aria-label", text("Kachel", "Tile") + " ${index + 1}")
        }
        updateCount()
    }

    private fun updateCount() {
        val left = covered.size
        element("enlarge").hidden = left > 0
        if (tiles.isEmpty()) return
        (element("drop-random") as HTMLButtonElement).disabled = left == 0
        (element("reveal") as HTMLButtonElement).disabled = left == 0
        element("tile-count").textContent =
            if (left == 0) {
                text("Bild aufgedeckt!", "Picture revealed!")
            } else {
                text("$left von $total Kacheln übrig", "$left of $total tiles left")
            }
        val progress = element("progress") as HTMLProgressElement
        progress.max = total.toDouble()
        progress.value = (total - left).toDouble()
    }
}
