# PictureGuess

A picture guessing game for a shared screen. The host chooses a picture on `#/setup` and starts a round before showing the board to the players. On `#/play`, reveal tiles until someone guesses the picture.

- **Start game** plays here. **Play in a separate tab** opens a board you can share while preparing the next picture privately. Use the same button again to start a fresh round in that tab. Reloading the play tab restarts the last round while setup stays open.
- Use one of five built-in pictures, choose a local image, or search Wikimedia Commons. Local images stay in the browser. Search uses compact thumbnails and links to the original file page for credits and licensing.
- Adjust the grid from 2 × 2 to 20 × 20 and the tile opacity from 0 to 100%. The preview shows a round in progress. Starting or restarting covers every tile.
- Click or tap a tile, reveal one at random, or reveal the whole picture. With a keyboard, Tab to the board, move with the arrow keys and reveal with Enter or Space.
- The board and settings appear side by side or stack on small screens. German and dark mode are the defaults. Language and theme preferences are remembered locally when storage is available.

## Development

Use JDK 25 and the Gradle wrapper. Gradle installs Node.js and the JS tooling. No separate npm project is needed.

```sh
./gradlew jsBrowserDevelopmentRun
```

Open the URL printed by Gradle (usually `http://localhost:8080`).

The UI, interactions and tests are written in Kotlin. [View.kt](src/jsMain/kotlin/com/github/svbergmann/pictureguess/View.kt) builds the DOM with `kotlinx.html`. [index.html](src/jsMain/resources/index.html) loads the compiled bundle, [styles.css](src/jsMain/resources/styles.css) handles layout and themes, and native range inputs and dialogs handle validation and keyboard interaction.

[PlayTab.kt](src/jsMain/kotlin/com/github/svbergmann/pictureguess/PlayTab.kt) sends the submitted round with `postMessage`. Kotlin’s [JS plain objects plugin](https://kotlinlang.org/docs/js-plain-objects.html) lets the browser copy the picture and settings directly, including local files, without storing them in the URL or browser storage.

The [version catalog](gradle/libs.versions.toml) pins Kotlin, ktlint, the HTML DSL, Node.js, Webpack tooling and Mocha. After changing JS tool versions, run `./gradlew kotlinUpgradeYarnLock` and include the updated [lockfile](kotlin-js-store/yarn.lock). The wrapper uses Gradle 9.9.4, newer than the [fully supported range for Kotlin 2.5.0](https://kotlinlang.org/docs/gradle-configure-project.html#apply-the-plugin) (through 9.8.1).

## Checks and publishing

```sh
./gradlew ktlintCheck jsBrowserTest preparePages
```

- Add `--configuration-cache` to reuse Gradle configuration on repeated runs.
- ktlint uses the Kotlin style in [.editorconfig](.editorconfig).
- [Kotlin browser tests](src/jsTest/kotlin/com/github/svbergmann/pictureguess) run in headless Chrome. Set `CHROME_BIN` if Chrome or Chromium is not on the default path. Commons tests use fixtures, not a live service.
- `jsBrowserDistribution` builds the production site under `build/dist/js/productionExecutable`. `preparePages` runs it and syncs [docs](docs) without source maps. Edit the sources, not the generated site.
- The [Pages workflow](.github/workflows/deploy-pages.yml) runs checks and deploys on pushes to `main` or manual dispatch. Set the GitHub Pages source to **GitHub Actions**.

## Bundled assets

- [Plus Jakarta Sans](https://fontsource.org/fonts/plus-jakarta-sans) variable Latin font from Fontsource 5.3.1 ([OFL](src/jsMain/resources/assets/jakarta-license.txt)).
- Selected [Lucide](https://lucide.dev/) icons from `lucide-static` 1.94.0 ([ISC and MIT](src/jsMain/resources/assets/lucide-license.txt)).
- [Lake](https://images.unsplash.com/photo-1470770841072-f978cf4d019e), [pug](https://images.unsplash.com/photo-1517849845537-4d257902454a), [Paris](https://images.unsplash.com/photo-1502602898657-3e91760cbb34) and [bird](https://images.unsplash.com/photo-1535083783855-76ae62b2914e) photographs under the [Unsplash License](https://unsplash.com/license).

<details>
<summary>Starter fox image: generation details</summary>

[fox.webp](src/jsMain/resources/images/fox.webp) was created with the built-in OpenAI image generator and encoded as WebP. Prompt:

> Landscape 3:2 wildlife photograph for a picture guessing game. A curious red fox in a lush woodland, centered, gazing right into the camera, its amber eyes, long white whiskers and black nose in stunning razor sharp focus. Warm, vibrant burnt orange fur with white cheeks and chest, delicate rim light. Head and upper chest portrait, ears fully visible with space above, fox face occupies central 48% of frame width. Soft blurred deep emerald and teal woodland background with a few bright gold dappled sunlit bokeh spots, out-of-focus ferns near the lower edges. Natural, beautiful, real editorial photography. Full bleed photo only, no text, no marks, no border, no UI.

</details>
