plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.ktlint)
}

kotlin {
    js {
        binaries.executable()
        browser {
            commonWebpackConfig {
                outputFileName = "pictureguess.js"
                cssSupport {
                    enabled.set(true)
                }
            }
        }
    }
    jvmToolchain(25)
}

ktlint {
    android.set(true)
    outputToConsole.set(true)
    ignoreFailures.set(false)
    filter {
        exclude("**/build/**")
    }
}

tasks.register<Copy>("preparePages") {
    dependsOn(tasks.named("jsBrowserDistribution"))
    doFirst {
        delete(layout.projectDirectory.dir("docs"))
    }
    from(layout.buildDirectory.dir("dist/js/productionExecutable")) {
        exclude("**/*.map")
    }
    into(layout.projectDirectory.dir("docs"))
}
