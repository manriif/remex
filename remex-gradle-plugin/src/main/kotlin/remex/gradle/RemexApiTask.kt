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

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.TaskAction
import org.gradle.workers.WorkAction
import org.gradle.workers.WorkParameters
import org.gradle.workers.WorkerExecutor
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
import java.io.Serializable
import javax.inject.Inject

/**
 * Writes the client API of the client services that one source set declares. The compiler only
 * analyzes the sources here.
 *
 * A call to an API that is not generated yet fails to resolve, and is ignored.
 */
@CacheableTask
public abstract class RemexApiTask : DefaultTask() {

    /**
     * Every source the compilation sees, without the generated API.
     */
    @get:InputFiles
    @get:PathSensitive(RELATIVE)
    public abstract val sources: ConfigurableFileCollection

    /**
     * The source sets of the compilation, each as a [Fragment].
     */
    @get:Input
    public abstract val fragments: ListProperty<Fragment>

    /**
     * The source directories whose client services get an API.
     */
    @get:Input
    public abstract val apiSources: ListProperty<String>

    /**
     * The libraries that the compilation of the source set sees.
     */
    @get:Classpath
    public abstract val libraries: ConfigurableFileCollection

    /**
     * The Kotlin compiler that analyzes the sources.
     */
    @get:Classpath
    public abstract val compilerClasspath: ConfigurableFileCollection

    /**
     * The Remex compiler plugin, with its dependencies.
     */
    @get:Classpath
    public abstract val pluginClasspath: ConfigurableFileCollection

    /**
     * The platform whose compiler analyzes the sources.
     */
    @get:Input
    public abstract val platform: Property<ApiPlatform>

    /**
     * The name of the module that the compiler analyzes.
     */
    @get:Input
    public abstract val moduleName: Property<String>

    /**
     * The directory that the API is written into.
     */
    @get:OutputDirectory
    public abstract val output: DirectoryProperty

    @get:Inject
    internal abstract val workerExecutor: WorkerExecutor

    /**
     * A source set of the compilation.
     *
     * @property name the name of the source set
     * @property directories the paths of its source directories
     * @property refines the names of the source sets that it refines
     */
    public data class Fragment(
        val name: String,
        val directories: List<String>,
        val refines: List<String>
    ) : Serializable

    @TaskAction
    internal fun generate() {
        val output = output.get().asFile
        output.deleteRecursively()

        // Most source sets declare no client service, which their files tell faster than the
        // compiler does.
        if (apiSources.get().none { File(it).declaresClientService() }) {
            output.dropUnwritten()
            return
        }

        val fragments = fragmentFiles()

        val files = fragments.flatMap { [_, files] ->
            files
        }

        val arguments = compilerArguments(output, fragments, files)

        val queue = workerExecutor.classLoaderIsolation { spec ->
            spec.classpath.from(compilerClasspath)
        }

        queue.submit(Generate::class.java) { parameters ->
            parameters.compiler.set(platform.get().compiler)
            parameters.arguments.set(arguments)
        }

        queue.await()
        output.dropUnwritten()
    }

    // The Kotlin files of each fragment.
    private fun fragmentFiles(): List<Pair<Fragment, List<File>>> =
        fragments.get().map { fragment ->
            val directories = fragment.directories.map(::File).filter(File::isDirectory)

            fragment to directories.flatMap { directory ->
                directory.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
            }
        }

    private fun compilerArguments(
        output: File,
        fragments: List<Pair<Fragment, List<File>>>,
        files: List<File>
    ): List<String> {
        val pluginId = RemexBuildConfig.COMPILER_PLUGIN_ID
        val platform = platform.get()

        return buildList {
            addAll(platform.arguments(moduleName.get(), temporaryDir.resolve("output")))
            add("-Xmulti-platform")
            add(platform.librariesOption)
            add(libraries.files.filter(File::exists).joinToString(File.pathSeparator))
            add("-Xplugin=${pluginClasspath.files.joinToString(",")}")
            add("-P")
            add("plugin:$pluginId:apiOutput=${output.absolutePath}")

            apiSources.get().forEach { source ->
                add("-P")
                add("plugin:$pluginId:apiSource=$source")
            }

            if (fragments.size > 1) {
                val names = fragments.joinToString(",") { [fragment, _] ->
                    fragment.name
                }

                add("-Xfragments=$names")

                fragments.forEach { [fragment, files] ->
                    files.forEach { add("-Xfragment-sources=${fragment.name}:${it.absolutePath}") }
                    fragment.refines.forEach { add("-Xfragment-refines=${fragment.name}:$it") }
                }
            }

            files.forEach { add(it.absolutePath) }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Generation
    ///////////////////////////////////////////////////////////////////////////

    internal interface GenerateParameters : WorkParameters {

        val compiler: Property<String>
        val arguments: ListProperty<String>
    }

    /**
     * Runs the compiler by name. Only the compiler classpath knows its classes.
     */
    internal abstract class Generate : WorkAction<GenerateParameters> {

        override fun execute() {
            val compilerClass = Class.forName(parameters.compiler.get())
            val compiler = compilerClass.getDeclaredConstructor().newInstance()

            val exec = compilerClass.getMethod(
                "exec",
                PrintStream::class.java,
                Array<String>::class.java
            )

            val messages = ByteArrayOutputStream()

            val exitCode = PrintStream(messages).use { stream ->
                exec.invoke(compiler, stream, parameters.arguments.get().toTypedArray()).toString()
            }

            // Errors in sources are expected, user code may call an API not generated yet.
            // An error without a location comes from the arguments, like a crash.
            val crashed = exitCode != "OK" && exitCode != "COMPILATION_ERROR"
            val misconfigured = messages.toString().lineSequence().any { it.startsWith("error: ") }

            if (crashed || misconfigured) {
                error("Remex API generation failed with $exitCode:\n$messages")
            }
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

private const val CLIENT_SERVICE = "ClientService"

// Whether a Kotlin file of the directory names ClientService, like the annotation of a client
// service does.
private fun File.declaresClientService(): Boolean = walkTopDown().any { file ->
    file.isFile && file.extension == "kt" && CLIENT_SERVICE in file.readText()
}

// Gradle creates the output, in the directory of its source set, before the task runs. A source
// set without client service leaves both empty, so they go.
private fun File.dropUnwritten() {
    if (!exists()) {
        parentFile.delete()
    }
}
