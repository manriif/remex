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
pluginManagement {
    includeBuild("build-logic")

    repositories {
        mavenCentral()
        gradlePluginPortal()
    }

    plugins {
        id("io.github.manriif.konventions") version file("konventions.version").readText().trim()
    }
}

plugins {
    id("io.github.manriif.konventions")
}

rootProject.name = "shuttle"

konventions {
    repository = "shuttle"
    inceptionYear = 2026
    license = Mit
}

includeBuild("shuttle-annotations")
includeBuild("shuttle-compiler-plugin")
includeBuild("shuttle-gradle-plugin")

includeProject("shuttle-core")
includeProject("shuttle-stdlib")
includeProject("shuttle-internal")
includeProject("shuttle-client")
includeProject("shuttle-server")
includeProject("shuttle-compiler-tests")
includeProject("shuttle-integration-tests")
includeProject("shuttle-utils")

includeProject("shuttle-transport", "core")
includeProject("shuttle-transport", "conformance")
includeProject("shuttle-transport", "memory")
includeProject("shuttle-transport", "worker")
includeProject("shuttle-transport", "ktor", "core")
includeProject("shuttle-transport", "ktor", "client")
includeProject("shuttle-transport", "ktor", "server")
