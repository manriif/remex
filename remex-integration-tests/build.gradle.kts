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
    alias(libs.plugins.remex)
    alias(konventionsLibs.plugins.kmp)
}

local {
    namespace = "remex.tests"
}

kotlin {
    allTargets()

    js {
        nodejs {
            testTask {
                useMocha { timeout = "5m" }
            }
        }
    }

    sourceSets {
        commonTest.dependencies {
            implementation(projects.remexTransport.remexTransportMemory)
            implementation(projects.remexClient)
            implementation(projects.remexServer)
            implementation(libs.kotlinx.coroutinesTest)
        }

        jvmTest.dependencies {
            implementation(projects.remexInternal)
            implementation(projects.remexTransport.ktor.remexTransportKtorClient)
            implementation(projects.remexTransport.ktor.remexTransportKtorServer)
            implementation(libs.ktor.serverTestHost)
        }

        webTest.dependencies {
            implementation(projects.remexTransport.remexTransportWorker)
        }
    }
}

// The JVM tests again, over the Ktor transports.
val jvmTest = tasks.named<Test>("jvmTest")

@Suppress("TaskMissingDescription")
val jvmKtorTest = tasks.register<Test>("jvmKtorTest") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    testClassesDirs = files(jvmTest.map { it.testClassesDirs })
    classpath = files(jvmTest.map { it.classpath })
    systemProperty("remex.transport", "ktor")
}

tasks.check { dependsOn(jvmKtorTest) }
