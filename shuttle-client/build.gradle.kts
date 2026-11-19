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
    alias(libs.plugins.android.multiplatformLibrary)
    alias(libs.plugins.conventions.kmp)
    alias(libs.plugins.shuttle)
    alias(konventionsLibs.plugins.common)
    alias(konventionsLibs.plugins.kmp)
}

local {
    name = "Shuttle Client"
    description = "The Shuttle client, which writes programs and runs them on a Shuttle server."
    namespace = "shuttle.client"
}

kotlin {
    allTargets()
    optInGeneratedApi()

    sourceSets {
        commonMain.dependencies {
            implementation(projects.shuttleInternal)
            implementation(projects.shuttleUtils)
            api(projects.shuttleStdlib)
            api(projects.shuttleTransport.shuttleTransportCore)
        }
    }
}

// The DSL keeps no lines of its own, so a failing program reports the lines of its user.
shuttle {
    sourcePositions = false
}
