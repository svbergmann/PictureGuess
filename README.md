# PictureGuess

Picture guessing web app built with Kotlin/JS and published via GitHub Pages.

## Features

- Two-route game flow: `#/setup` and `#/play`
- Local image upload with a localized custom file picker
- In-app free image search via Wikimedia Commons API
- Wikimedia image loading uses compact thumbnails to reduce bandwidth
- Search input tied to action button (`Enter` also triggers search)
- Configurable tile grid (`2..20` per side)
- Configurable tile opacity (`0..100%`)
- Random tile drop gameplay with reset
- Language toggle button (`DE/EN`, German default)
- Dark mode toggle button (dark default)

## Tech stack

- Kotlin Multiplatform (JS target, IR)
- Gradle with version catalog (`gradle/libs.versions.toml`)
- Gradle wrapper `9.3.1`
- Kotlin `2.3.10`
- JVM toolchain `25`

## Local development

```bash
./gradlew jsBrowserDevelopmentRun
```

Open the URL printed by Gradle (usually `http://localhost:8080`).

## Quality checks

```bash
./gradlew ktlintCheck
```

`Checkstyle` is Java-oriented and not applicable for Kotlin sources in this project.
Kotlin style checks are enforced with `ktlint` (Android profile + `.editorconfig`).

## Production build

```bash
./gradlew jsBrowserDistribution
```

Output directory:

- `build/dist/js/productionExecutable`

## GitHub Pages output

```bash
./gradlew preparePages
```

This task refreshes `docs/` from the production bundle and excludes source maps.
Configure GitHub Pages to serve from the default branch with **GitHub Actions**.

## GitHub Actions deploy

This repository includes:

- `.github/workflows/deploy-pages.yml`

It builds and deploys on every push to `main` (and supports manual `workflow_dispatch`).
