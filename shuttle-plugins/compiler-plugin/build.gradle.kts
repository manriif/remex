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
    alias(libs.plugins.conventions.jvm)
    alias(libs.plugins.gmazzo.buildConfig)
    `java-test-fixtures`
}

kotlin {
    compilerOptions {
        optIn.add("org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi")
        optIn.add("org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI")
    }

    target.compilations.named("testFixtures") {
        associateWith(target.compilations.getByName("main"))
    }
}

buildConfig {
    packageName(localNamespace)
    className("ShuttleBuildConfig")

    buildConfigField("COMPILER_PLUGIN_ID", libs.plugins.shuttle.get().pluginId)
}

///////////////////////////////////////////////////////////////////////////
// Test
///////////////////////////////////////////////////////////////////////////

val testDataDirectory = layout.projectDirectory.dir("testData")
val testGenDirectory = layout.buildDirectory.dir("test-gen")

configurations.testFixturesApi {
    extendsFrom(configurations.compileOnly.get())
}

val testDataClasspath = configurations.create("testDataClasspath")

dependencies {
    compileOnly(libs.kotlin.compiler)

    testFixturesApi(libs.kotlin.compilerTestFramework)
    testFixturesApi(libs.kotlin.testJunit5)

    testDataClasspath(libs.kotlin.annotationsJvm)
    testDataClasspath(libs.kotlin.scriptRuntime)
    testDataClasspath(libs.kotlin.stdlib)

    testDataClasspath(libs.shuttle.annotations)
}

@Suppress("TaskMissingDescription")
val generateTests = tasks.register<JavaExec>("generateTests") {
    inputs.dir(testDataDirectory)
    outputs.dir(testGenDirectory)

    classpath = sourceSets.testFixtures.get().runtimeClasspath
    mainClass = "$localNamespace.GenerateTestsKt"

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

    inputs.files(classpath)
    inputs.dir(testDataDirectory)

    useJUnitPlatform()

    jvmArgumentProviders.add(CommandLineArgumentProvider {
        fun library(name: String): String = classpath.files
            .first { file -> file.name.matches(Regex("$name-\\d.*")) }
            .absolutePath

        listOf(
            "-Dorg.jetbrains.kotlin.test.kotlin-annotations-jvm=${library("kotlin-annotations-jvm")}",
            "-Dorg.jetbrains.kotlin.test.kotlin-script-runtime=${library("kotlin-script-runtime")}",
            "-Dorg.jetbrains.kotlin.test.kotlin-stdlib=${library("kotlin-stdlib")}",
            "-Dshuttle.annotations.classpath=${classpath.asPath}"
        )
    })
}