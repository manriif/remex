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
    alias(libs.plugins.kotlin.multiplatform)
    alias(konventionsLibs.plugins.internal)
    alias(konventionsLibs.plugins.kmp)
    pluginDevKit("compiler-plugin")
}

local {
    name = "Remex Compiler Plugin"
    description = "The Kotlin compiler plugin that writes the code of Remex services and models."
}

pluginDevKit {
    pluginPackage = libs.plugins.remex.get().pluginId
    componentRegistrar = "remex.compiler.RemexCompilerPluginRegistrar"
    commandLineProcessor = "remex.compiler.RemexCommandLineProcessor"

    // The tests live in remex-compiler-tests, next to the Remex libraries their sources use.
    generateTestsEnabled = false

    // Kotlin 2.4 is the first that reads the Remex libraries.
    cliVersions("2.4.0")
    ideaVersions("262", includeRc = true, includeEap = true)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(libs.squareup.kotlinpoet)
    }
}
