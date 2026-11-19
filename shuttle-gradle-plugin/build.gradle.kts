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
    `java-gradle-plugin`
    alias(libs.plugins.gmazzo.buildConfig)
    alias(libs.plugins.kotlin.jvm)
    alias(konventionsLibs.plugins.common)
    alias(konventionsLibs.plugins.jvm)
}

local {
    name = "Shuttle Gradle Plugin"
    description = "The Gradle plugin that applies the Shuttle compiler plugin to a Kotlin project."
}

dependencies {
    compileOnly(libs.kotlin.gradlePluginApi)
}

gradlePlugin {
    plugins.register("shuttle") {
        id = libs.plugins.shuttle.get().pluginId
        implementationClass = "shuttle.gradle.ShuttleGradlePlugin"
    }
}

buildConfig {
    val compilerPlugin = libs.shuttle.compilerPlugin.get()

    packageName("shuttle.gradle")
    className("ShuttleBuildConfig")
    buildConfigField("COMPILER_PLUGIN_ID", libs.plugins.shuttle.get().pluginId)
    buildConfigField("COMPILER_PLUGIN_GROUP", compilerPlugin.module.group)
    buildConfigField("COMPILER_PLUGIN_NAME", compilerPlugin.module.name)
    buildConfigField("COMPILER_PLUGIN_VERSION", checkNotNull(compilerPlugin.version))
}
