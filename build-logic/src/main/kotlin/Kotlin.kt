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
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.kotlin.dsl.assign
import org.jetbrains.kotlin.gradle.dsl.HasConfigurableKotlinCompilerOptions
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

const val CONCURRENT_GROUP = "concurrent"
const val NON_CONCURRENT_GROUP = "nonConcurrent"
const val NATIVE_GROUP = "native"
const val WEB_GROUP = "web"

internal fun <E> E.applyKotlinConventions()
        where E : KotlinProjectExtension,
              E : HasConfigurableKotlinCompilerOptions<*> {

    explicitApi()

    compilerOptions.apply {
        languageVersion = KotlinVersion.KOTLIN_2_4
        apiVersion = KotlinVersion.KOTLIN_2_4
        allWarningsAsErrors = true
        progressiveMode = true

        freeCompilerArgs.run {
            add("-Xreturn-value-checker=full")
            add("-Xcontext-sensitive-resolution")
        }
    }

    jvmToolchain {
        languageVersion = JavaLanguageVersion.of(project.libs.versions.jvm.toolchain.get())
    }
}

fun KotlinMultiplatformExtension.optInGeneratedApi() {
    sourceSets.configureEach {
        languageSettings {
            optIn("shuttle.annotation.ShuttleGeneratedApi")
        }
    }
}