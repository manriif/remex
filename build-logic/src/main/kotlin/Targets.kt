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
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.getByName
import org.gradle.kotlin.dsl.invoke
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTargetWithHostTests
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinJsTargetDsl
import org.jetbrains.kotlin.gradle.targets.js.dsl.KotlinWasmJsTargetDsl
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget

/**
 * Adds Android JVM targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
fun KotlinMultiplatformExtension.androidJvmTargets(): List<KotlinMultiplatformAndroidLibraryTarget> {
    val libs = project.libs

    val android = extensions.getByName<KotlinMultiplatformAndroidLibraryTarget>("android").apply {
        namespace = project.localNamespace

        compilerOptions {
            jvmTarget = JvmTarget.fromTarget(libs.versions.jvm.toolchain.get())
        }

        compileSdk {
            version = release(libs.versions.android.sdk.compile.get().toInt())
        }

        minSdk {
            version = release(libs.versions.android.sdk.min.get().toInt())
        }

        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            execution = "HOST"

            targetSdk {
                version = release(libs.versions.android.sdk.compile.get().toInt())
            }

            @Suppress("UnstableApiUsage")
            managedDevices {
                localDevices {
                    create("pixel2api30") {
                        device = "Pixel 2"
                        apiLevel = 30
                        systemImageSource = "aosp"
                    }
                }
            }
        }
    }

    sourceSets.named("androidDeviceTest").configure {
        dependencies {
            implementation(libs.androidx.testRunner)
        }
    }

    return listOf(android)
}

/**
 * Adds Android Native targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
fun KotlinMultiplatformExtension.androidNativeTargets(): List<KotlinNativeTarget> = listOf(
    androidNativeArm32(),
    androidNativeArm64(),
    androidNativeX86(),
    androidNativeX64()
)

/**
 * Adds Apple targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
@Suppress("DEPRECATION")
fun KotlinMultiplatformExtension.appleTargets(): List<KotlinNativeTarget> = buildList {
    add(macosX64())
    add(macosArm64())

    add(iosX64())
    add(iosArm64())
    add(iosSimulatorArm64())

    add(tvosX64())
    add(tvosArm64())
    add(tvosSimulatorArm64())

    add(watchosX64())
    add(watchosArm64())
    add(watchosSimulatorArm64())
    add(watchosArm32())
    add(watchosDeviceArm64())
}

/**
 * Adds Jvm targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
fun KotlinMultiplatformExtension.jvmTargets(): List<KotlinJvmTarget> = listOf(jvm())

/**
 * Adds Linux targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
fun KotlinMultiplatformExtension.linuxTargets(): List<KotlinNativeTarget> = listOf(
    linuxX64(),
    linuxArm64()
)

/**
 * Adds Windows targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
fun KotlinMultiplatformExtension.windowsTargets(): List<KotlinNativeTargetWithHostTests> =
    listOf(mingwX64())

/**
 * Adds Js targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
fun KotlinMultiplatformExtension.jsTargets(): List<KotlinJsTargetDsl> = listOf(js {
    nodejs()
    browser()
})

/**
 * Adds WasmJs targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
@OptIn(ExperimentalWasmDsl::class)
fun KotlinMultiplatformExtension.wasmJsTargets(): List<KotlinWasmJsTargetDsl> = listOf(wasmJs {
    nodejs()
    browser()
})

/**
 * Adds WasmJs targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
@OptIn(ExperimentalWasmDsl::class)
fun KotlinMultiplatformExtension.wasmWasiTargets() = listOf(wasmWasi {
    wasmtime()
    nodejs()
})

/**
 * Adds Web targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
fun KotlinMultiplatformExtension.webTargets() = buildList {
    addAll(jsTargets())
    addAll(wasmJsTargets())
}

/**
 * Adds Native targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
fun KotlinMultiplatformExtension.nativeTargets(): List<KotlinNativeTarget> = buildList {
    addAll(androidNativeTargets())
    addAll(appleTargets())
    addAll(linuxTargets())
    addAll(windowsTargets())
}

/**
 * Adds all supported targets to `this` [KotlinMultiplatformExtension] and returns them.
 */
fun KotlinMultiplatformExtension.allTargets(): List<KotlinTarget> = buildList {
    addAll(androidJvmTargets())
    addAll(jvmTargets())
    addAll(webTargets())
    addAll(nativeTargets())
    addAll(wasmWasiTargets())
}
