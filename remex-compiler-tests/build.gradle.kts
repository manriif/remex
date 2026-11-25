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
    `java-test-fixtures`
    alias(konventionsLibs.plugins.jvm)
}

kotlin {
    compilerOptions {
        optIn.add("org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi")
    }
}

val testDataDirectory = layout.projectDirectory.dir("testData")
val testGenDirectory = layout.buildDirectory.dir("test-gen")

val testDataClasspath = configurations.create("testDataClasspath")

// Resolves the plugin jar like the Kotlin Gradle plugin does, which gets the jar holding a build of
// the plugin for each Kotlin version.
val compilerPlugin = configurations.create("compilerPlugin") {
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
    }
}

dependencies {
    testFixturesApi(libs.kotlin.compiler)
    testFixturesApi(libs.kotlin.compilerTestFramework)
    testFixturesApi(libs.kotlin.testJunit5)

    compilerPlugin(libs.remex.compilerPlugin)

    testDataClasspath(libs.kotlin.annotationsJvm)
    testDataClasspath(libs.kotlin.reflect)
    testDataClasspath(libs.kotlin.scriptRuntime)
    testDataClasspath(libs.kotlin.stdlib)
    testDataClasspath(libs.kotlin.test)

    testDataClasspath(libs.remex.annotations)
    testDataClasspath(projects.remexCore)
    testDataClasspath(projects.remexStdlib)
    testDataClasspath(projects.remexClient)
    testDataClasspath(projects.remexServer)
}

@Suppress("TaskMissingDescription")
val generateTests = tasks.register<JavaExec>("generateTests") {
    inputs.dir(testDataDirectory)
    outputs.dir(testGenDirectory)

    classpath = sourceSets.testFixtures.get().runtimeClasspath
    mainClass = "remex.compiler.GenerateTestsKt"

    args(
        testGenDirectory.get().asFile.absolutePath,
        testDataDirectory.asFile.absolutePath
    )
}

sourceSets.test {
    java.srcDir(generateTests)
}

tasks.test {
    val classpath = files(testDataClasspath)
    val plugin = files(compilerPlugin)

    inputs.files(classpath)
    inputs.files(plugin)
    inputs.dir(testDataDirectory)

    // Each test runs the Kotlin compiler, which outgrows the default heap of a test worker.
    maxHeapSize = "2g"

    jvmArgumentProviders.add(CommandLineArgumentProvider {
        fun library(name: String): String = classpath.files
            .first { file -> file.name.matches(Regex("$name-\\d.*")) }
            .absolutePath

        listOf(
            "-Dorg.jetbrains.kotlin.test.kotlin-annotations-jvm=${library("kotlin-annotations-jvm")}",
            "-Dorg.jetbrains.kotlin.test.kotlin-reflect=${library("kotlin-reflect")}",
            "-Dorg.jetbrains.kotlin.test.kotlin-script-runtime=${library("kotlin-script-runtime")}",
            "-Dorg.jetbrains.kotlin.test.kotlin-stdlib=${library("kotlin-stdlib")}",
            "-Dorg.jetbrains.kotlin.test.kotlin-test=${library("kotlin-test")}",
            "-Dremex.testData.classpath=${classpath.asPath}",
            "-Dremex.compilerPlugin=${plugin.asPath}"
        )
    })
}
