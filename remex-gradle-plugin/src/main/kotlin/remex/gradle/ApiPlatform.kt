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
package remex.gradle

import java.io.File

private const val WASM_COMPILER = "org.jetbrains.kotlin.cli.js.KotlinWasmCompiler"

/**
 * The compiler that analyzes the sources of a platform for a [RemexApiTask], with the arguments
 * that it needs.
 *
 * Native sources are analyzed as metadata, since the native compiler is not on the compiler
 * classpath.
 */
public enum class ApiPlatform(
    internal val compiler: String,
    internal val librariesOption: String
) {

    Jvm(compiler = "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler", librariesOption = "-classpath"),

    Metadata(
        compiler = "org.jetbrains.kotlin.cli.metadata.KotlinMetadataCompiler",
        librariesOption = "-classpath"
    ),

    Js(compiler = "org.jetbrains.kotlin.cli.js.K2JSCompiler", librariesOption = "-libraries"),
    WasmJs(compiler = WASM_COMPILER, librariesOption = "-libraries"),
    WasmWasi(compiler = WASM_COMPILER, librariesOption = "-libraries");

    internal fun arguments(moduleName: String, output: File): List<String> = when (this) {
        Jvm -> listOf("-module-name", moduleName, "-no-stdlib", "-no-reflect", "-d", output.path)
        Metadata -> listOf("-module-name", moduleName, "-Xmetadata-klib", "-d", output.path)
        Js -> js(moduleName, output)
        WasmJs -> js(moduleName, output) + "-Xwasm-target=wasm-js"
        WasmWasi -> js(moduleName, output) + "-Xwasm-target=wasm-wasi"
    }

    private fun js(moduleName: String, output: File): List<String> = listOf(
        "-Xir-produce-klib-dir",
        "-ir-output-dir",
        output.path,
        "-ir-output-name",
        moduleName
    )
}
