/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
plugins {
    alias(libs.plugins.android.multiplatformLibrary) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.dokka) apply true
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.vanniktech.mavenPublish) apply false
}

allprojects {
    group = providers.gradleProperty("project.group").get()
    version = rootProject.libs.versions.shuttle.get()
}

dependencies {
    dokka(projects.shuttleTransport.shuttleTransportCore)
    dokka(projects.shuttleTransport.shuttleTransportMemory)
    dokka(projects.shuttleTransport.ktor.shuttleTransportKtorCore)
    dokka(projects.shuttleTransport.ktor.shuttleTransportKtorClient)
    dokka(projects.shuttleTransport.ktor.shuttleTransportKtorServer)
    dokka(projects.shuttleTransport.worker.shuttleTransportWorkerCore)
    dokka(projects.shuttleTransport.worker.shuttleTransportWorkerClient)
    dokka(projects.shuttleTransport.worker.shuttleTransportWorkerServer)
    dokka(projects.shuttleClient)
    dokka(projects.shuttleIntegrationTests)
    dokka(projects.shuttleInternal)
    dokka(projects.shuttleServer)
    dokka(projects.shuttleUtils)

    dokka(rootProject.libs.shuttle.annotations)
    dokka(rootProject.libs.shuttle.compilerPlugin)
    dokka(rootProject.libs.shuttle.gradlePlugin)
}

dokka {
    dokkaPublications.html {
        moduleName = providers.gradleProperty("project.name")
        moduleVersion = project.version.toString()
        outputDirectory = rootDir.resolve("docs/api")
        failOnWarning = true
        suppressInheritedMembers = false
        suppressObviousFunctions = true
        offlineMode = false
    }

    pluginsConfiguration.html {
        val interceptionYear = providers.gradleProperty("project.inceptionYear")
        val devName = providers.gradleProperty("project.dev.name")

        footerMessage = interceptionYear.zip(devName) { year, name ->
            "© $year $name"
        }
    }
}