package remex.compiler.services

import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.test.builders.TestConfigurationBuilder
import org.jetbrains.kotlin.test.model.TestModule
import org.jetbrains.kotlin.test.services.EnvironmentConfigurator
import org.jetbrains.kotlin.test.services.TestServices
import java.util.ServiceLoader

internal fun TestConfigurationBuilder.configureSourcePositions() {
    useConfigurators(::SourcePositionConfigurator)
}

// Records the source positions of programs, like the Gradle plugin does for a debug compilation.
private class SourcePositionConfigurator(testServices: TestServices) :
    EnvironmentConfigurator(testServices) {

    private val processor =
        ServiceLoader.load(CommandLineProcessor::class.java, PluginClassLoader).single()

    override fun configureCompilerConfiguration(
        configuration: CompilerConfiguration,
        module: TestModule
    ) {
        val option = processor.pluginOptions.single { it.optionName == "sourcePositions" }
        processor.processOption(option, "true", configuration)
    }
}
