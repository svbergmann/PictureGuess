import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsRootExtension

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.jsPlainObjects)
    alias(libs.plugins.ktlint)
}

kotlin {
    js {
        binaries.executable()
        browser {
            commonWebpackConfig {
                outputFileName = "pictureguess.js"
            }
        }
    }
    sourceSets {
        jsMain.dependencies { implementation(libs.kotlinx.html) }
        jsTest.dependencies { implementation(kotlin("test")) }
    }
    jvmToolchain(25)
}

extensions.configure<NodeJsEnvSpec> {
    version.set(libs.versions.node)
}

extensions.configure<NodeJsRootExtension> {
    versions.webpack.version = libs.versions.webpack.get()
    versions.webpackCli.version = libs.versions.webpackCli.get()
    versions.webpackDevServer.version = libs.versions.webpackDevServer.get()
    versions.mocha.version = libs.versions.mocha.get()
}

ktlint {
    version.set(libs.versions.ktlint.get())
    outputToConsole.set(true)
    ignoreFailures.set(false)
    filter {
        exclude("**/build/**")
    }
}

// Both Kotlin/JS variants stage their modules in the same npm package directory.
// When requested together, bundle development before replacing it with production.
tasks.named("jsProductionExecutableCompileSync") {
    mustRunAfter("jsBrowserDevelopmentWebpack")
}

tasks.register<Sync>("preparePages") {
    dependsOn(tasks.named("jsBrowserDistribution"))
    from(layout.buildDirectory.dir("dist/js/productionExecutable")) {
        exclude("**/*.map")
    }
    into(layout.projectDirectory.dir("docs"))
}
