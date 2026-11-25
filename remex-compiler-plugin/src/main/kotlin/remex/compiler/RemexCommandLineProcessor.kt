package remex.compiler

import org.jetbrains.kotlin.compiler.plugin.AbstractCliOption
import org.jetbrains.kotlin.compiler.plugin.CliOption
import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfigurationKey

internal class RemexCommandLineProcessor : CommandLineProcessor {

    override val pluginId: String = RemexBuildConfig.COMPILER_PLUGIN_ID

    override val pluginOptions: Collection<AbstractCliOption> = listOf(
        CliOption(
            optionName = RemexOptions.API_OUTPUT,
            valueDescription = "<path>",
            description = "Writes the generated API sources to this directory, without compiling.",
            required = false
        ),
        CliOption(
            optionName = RemexOptions.API_SOURCE,
            valueDescription = "<path>",
            description = "A source root whose declarations get a generated API.",
            required = false,
            allowMultipleOccurrences = true
        ),
        CliOption(
            optionName = RemexOptions.SOURCE_POSITIONS,
            valueDescription = "true|false",
            description = "Records the source line of program statements for failure stack traces.",
            required = false
        ),
        CliOption(
            optionName = RemexOptions.GENERATED_SOURCES,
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
            RemexOptions.API_OUTPUT -> configuration.put(RemexOptions.apiOutput, value)
            RemexOptions.API_SOURCE -> configuration.appendList(RemexOptions.apiSources, value)

            RemexOptions.SOURCE_POSITIONS -> {
                configuration.put(RemexOptions.sourcePositions, value.toBooleanStrict())
            }

            RemexOptions.GENERATED_SOURCES -> {
                configuration.put(RemexOptions.generatedSources, value)
            }
        }
    }
}

internal object RemexOptions {

    const val API_OUTPUT = "apiOutput"
    const val API_SOURCE = "apiSource"
    const val SOURCE_POSITIONS = "sourcePositions"
    const val GENERATED_SOURCES = "generatedSources"

    val apiOutput = CompilerConfigurationKey.create<String>(API_OUTPUT)
    val apiSources = CompilerConfigurationKey.create<List<String>>(API_SOURCE)
    val sourcePositions = CompilerConfigurationKey.create<Boolean>(SOURCE_POSITIONS)
    val generatedSources = CompilerConfigurationKey.create<String>(GENERATED_SOURCES)
}
