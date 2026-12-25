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
package remex.compiler.services

import org.jetbrains.kotlin.cli.jvm.config.addJvmClasspathRoots
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.extensions.ExtensionPointDescriptor
import org.jetbrains.kotlin.test.builders.TestConfigurationBuilder
import org.jetbrains.kotlin.test.model.TestModule
import org.jetbrains.kotlin.test.services.EnvironmentConfigurator
import org.jetbrains.kotlin.test.services.TestServices
import java.io.File
import java.net.URLClassLoader
import java.util.ServiceLoader

// A shared module declares services and models for a client module and a server module. It has
// neither the client nor the server on its classpath.
internal fun TestConfigurationBuilder.configurePlugin(shared: Boolean = false) {
    useConfigurators({ PluginConfigurator(it, shared) })
}

// The plugin jar holds a build for each Kotlin version, and its entry points load the one of the
// running compiler below the parent of their own class loader. So the jar gets a class loader of
// its own above the compiler's, like in the compiler, and stays off the test classpath.
internal val PluginClassLoader: ClassLoader by lazy {
    val jars = checkNotNull(System.getProperty("remex.compilerPlugin")) {
        "Missing the 'remex.compilerPlugin' system property"
    }

    URLClassLoader(
        jars.split(File.pathSeparator).map { File(it).toURI().toURL() }.toTypedArray(),
        CompilerPluginRegistrar::class.java.classLoader
    )
}

// Registers the Remex extensions and adds the test data classpath to every test compilation.
private class PluginConfigurator(testServices: TestServices, private val shared: Boolean) :
    EnvironmentConfigurator(testServices) {

    private val registrar =
        ServiceLoader.load(CompilerPluginRegistrar::class.java, PluginClassLoader).single()

    override fun configureCompilerConfiguration(
        configuration: CompilerConfiguration,
        module: TestModule
    ) {
        val classpath = checkNotNull(System.getProperty("remex.testData.classpath")) {
            "Missing the 'remex.testData.classpath' system property"
        }

        val libraries = classpath.split(File.pathSeparator).map(::File)

        configuration.addJvmClasspathRoots(
            if (shared) libraries.filter(::isSharedLibrary) else libraries
        )
    }

    // What a shared module depends on: the annotations, the core and the stdlib of Remex, and
    // the libraries that are not of Remex.
    private fun isSharedLibrary(library: File): Boolean =
        !library.name.startsWith("remex-") || SharedLibraries.any(library.name::startsWith)

    // The plugin closes its class loader when its storage is disposed, while the tests share that
    // loader and run concurrently. So it registers into a storage of its own, never disposed, and
    // its extensions move to the storage of the test.
    override fun CompilerPluginRegistrar.ExtensionStorage.registerCompilerExtensions(
        module: TestModule,
        configuration: CompilerConfiguration
    ) {
        val plugin = CompilerPluginRegistrar.ExtensionStorage()
        with(registrar) { plugin.registerExtensions(configuration) }

        plugin.registeredExtensions.forEach { [descriptor, extensions] ->
            @Suppress("UNCHECKED_CAST")
            val target = descriptor as ExtensionPointDescriptor<Any>
            extensions.forEach { target.registerExtension(it) }
        }
    }
}

private val SharedLibraries = listOf("remex-annotations", "remex-core", "remex-stdlib")
