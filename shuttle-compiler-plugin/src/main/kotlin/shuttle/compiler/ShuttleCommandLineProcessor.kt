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
package shuttle.compiler

import org.jetbrains.kotlin.compiler.plugin.AbstractCliOption
import org.jetbrains.kotlin.compiler.plugin.CliOption
import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfigurationKey

internal class ShuttleCommandLineProcessor : CommandLineProcessor {

    override val pluginId: String = ShuttleBuildConfig.COMPILER_PLUGIN_ID

    override val pluginOptions: Collection<AbstractCliOption> = listOf(
        CliOption(
            optionName = ShuttleOptions.API_OUTPUT,
            valueDescription = "<path>",
            description = "Writes the generated API sources to this directory, without compiling.",
            required = false
        ),
        CliOption(
            optionName = ShuttleOptions.API_SOURCE,
            valueDescription = "<path>",
            description = "A source root whose declarations get a generated API.",
            required = false,
            allowMultipleOccurrences = true
        ),
        CliOption(
            optionName = ShuttleOptions.SOURCE_POSITIONS,
            valueDescription = "true|false",
            description = "Records the source line of program statements for failure stack traces.",
            required = false
        ),
        CliOption(
            optionName = ShuttleOptions.GENERATED_SOURCES,
            valueDescription = "<path>",
            description = "The directory of the generated API, whose statements get no position.",
            required = false
        )
    )

    override fun processOption(
        option: AbstractCliOption,
        value: String,
        configuration: CompilerConfiguration
    ) {
        when (option.optionName) {
            ShuttleOptions.API_OUTPUT -> configuration.put(ShuttleOptions.apiOutput, value)
            ShuttleOptions.API_SOURCE -> configuration.appendList(ShuttleOptions.apiSources, value)

            ShuttleOptions.SOURCE_POSITIONS -> {
                configuration.put(ShuttleOptions.sourcePositions, value.toBooleanStrict())
            }

            ShuttleOptions.GENERATED_SOURCES -> {
                configuration.put(ShuttleOptions.generatedSources, value)
            }
        }
    }
}

internal object ShuttleOptions {

    const val API_OUTPUT = "apiOutput"
    const val API_SOURCE = "apiSource"
    const val SOURCE_POSITIONS = "sourcePositions"
    const val GENERATED_SOURCES = "generatedSources"

    val apiOutput = CompilerConfigurationKey.create<String>(API_OUTPUT)
    val apiSources = CompilerConfigurationKey.create<List<String>>(API_SOURCE)
    val sourcePositions = CompilerConfigurationKey.create<Boolean>(SOURCE_POSITIONS)
    val generatedSources = CompilerConfigurationKey.create<String>(GENERATED_SOURCES)
}
