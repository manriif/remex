package remex.compiler.services

import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.test.builders.TestConfigurationBuilder
import org.jetbrains.kotlin.test.model.AfterAnalysisChecker
import org.jetbrains.kotlin.test.model.TestModule
import org.jetbrains.kotlin.test.services.EnvironmentConfigurator
import org.jetbrains.kotlin.test.services.TestServices
import org.jetbrains.kotlin.test.services.assertions
import org.jetbrains.kotlin.test.services.getOrCreateTempDirectory
import org.jetbrains.kotlin.test.services.moduleStructure
import java.io.File
import java.util.ServiceLoader

internal fun TestConfigurationBuilder.configureApi() {
    useConfigurators(::ApiConfigurator)
    useAfterAnalysisCheckers(::ApiChecker)
}

private val TestServices.apiOutput: File
    get() = getOrCreateTempDirectory("api")

// Turns the API generation on for every source, like the Gradle task does for its source sets.
private class ApiConfigurator(testServices: TestServices) :
    EnvironmentConfigurator(testServices) {

    private val processor =
        ServiceLoader.load(CommandLineProcessor::class.java, PluginClassLoader).single()

    override fun configureCompilerConfiguration(
        configuration: CompilerConfiguration,
        module: TestModule
    ) {
        option(configuration, name = "apiOutput", value = testServices.apiOutput.absolutePath)
        option(configuration, name = "apiSource", value = File.listRoots().first().absolutePath)
    }

    private fun option(configuration: CompilerConfiguration, name: String, value: String) {
        val option = processor.pluginOptions.single { it.optionName == name }
        processor.processOption(option, value, configuration)
    }
}

// Compares the written API sources with the `.api.txt` file next to the test data.
private class ApiChecker(testServices: TestServices) : AfterAnalysisChecker(testServices) {

    override fun check(thereWereFailures: Boolean) {
        val output = testServices.apiOutput
        val testData = testServices.moduleStructure.originalTestDataFiles.first()
        val expected = testData.resolveSibling("${testData.nameWithoutExtension}.api.txt")

        val files = output.walkTopDown()
            .filter { it.isFile }
            .sortedBy { it.toRelativeString(output) }

        val actual = files.joinToString(separator = "\n") { file ->
            "// FILE: ${file.toRelativeString(output)}\n\n${file.readText()}"
        }

        testServices.assertions.assertEqualsToFile(expected, actual)
    }
}
