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
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(konventionsLibs.plugins.common) apply false
    alias(konventionsLibs.plugins.internal) apply false
    alias(konventionsLibs.plugins.jvm) apply false
    alias(konventionsLibs.plugins.kmp) apply false
    alias(konventionsLibs.plugins.root)
}

local {
    name = "Remex"
}

dependencies {
    dokka(projects.remexClient)
    dokka(projects.remexCore)
    dokka(projects.remexInternal)
    dokka(projects.remexServer)
    dokka(projects.remexStdlib)
    dokka(projects.remexUtils)
    dokka(projects.remexKotlinx.datetime.remexKotlinxDatetimeCore)
    dokka(projects.remexKotlinx.datetime.remexKotlinxDatetimeClient)
    dokka(projects.remexKotlinx.datetime.remexKotlinxDatetimeServer)
    dokka(projects.remexTransport.remexTransportCore)
    dokka(projects.remexTransport.remexTransportConformance)
    dokka(projects.remexTransport.remexTransportMemory)
    dokka(projects.remexTransport.remexTransportWorker)
    dokka(projects.remexTransport.ktor.remexTransportKtorInternal)
    dokka(projects.remexTransport.ktor.remexTransportKtorClient)
    dokka(projects.remexTransport.ktor.remexTransportKtorServer)
    dokka(libs.remex.annotations)
    dokka(libs.remex.gradlePlugin)
}

tasks.check {
    dependsOn(gradle.includedBuild("remex-annotations").task(":checkKotlinAbi"))
    dependsOn(gradle.includedBuild("remex-gradle-plugin").task(":check"))
}
