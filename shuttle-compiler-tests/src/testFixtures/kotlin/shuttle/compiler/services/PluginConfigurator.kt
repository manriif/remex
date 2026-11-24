package shuttle.compiler.services

import org.jetbrains.kotlin.cli.jvm.config.addJvmClasspathRoots
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.test.builders.TestConfigurationBuilder
import org.jetbrains.kotlin.test.model.TestModule
import org.jetbrains.kotlin.test.services.EnvironmentConfigurator
import org.jetbrains.kotlin.test.services.TestServices
import java.io.File
import java.util.ServiceLoader

internal fun TestConfigurationBuilder.configurePlugin() {
    useConfigurators(::PluginConfigurator)
}

// Registers the Shuttle extensions and adds the test data classpath to every test compilation.
private class PluginConfigurator(testServices: TestServices) :
    EnvironmentConfigurator(testServices) {

    // Loaded like the compiler does, so the registrar can stay internal.
    private val registrar = ServiceLoader.load(CompilerPluginRegistrar::class.java).single()

    override fun configureCompilerConfiguration(
        configuration: CompilerConfiguration,
        module: TestModule
    ) {
        val classpath = checkNotNull(System.getProperty("shuttle.testData.classpath")) {
            "Missing the 'shuttle.testData.classpath' system property"
        }

        configuration.addJvmClasspathRoots(classpath.split(File.pathSeparator).map(::File))
    }

    override fun CompilerPluginRegistrar.ExtensionStorage.registerCompilerExtensions(
        module: TestModule,
        configuration: CompilerConfiguration
    ) {
        with(registrar) { registerExtensions(configuration) }
    }
}
