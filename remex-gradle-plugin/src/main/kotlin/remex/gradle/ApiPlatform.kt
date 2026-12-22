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
