package shuttle.gradle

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

// Writes the API of the client services declared in one source set.
// The compiler only analyzes here.
// Calls to an API not generated yet fail to resolve and are ignored.
@CacheableTask
public abstract class ShuttleApiTask : DefaultTask() {

    // Every source the compilation sees, without the generated API.
    @get:InputFiles
    @get:PathSensitive(RELATIVE)
    public abstract val sources: ConfigurableFileCollection

    // One entry per source set: name, source directories, refined source sets.
    @get:Input
    public abstract val fragments: ListProperty<Fragment>

    // The source directories whose client services get an API.
    @get:Input
    public abstract val apiSources: ListProperty<String>

    @get:Classpath
    public abstract val libraries: ConfigurableFileCollection

    @get:Classpath
    public abstract val compilerClasspath: ConfigurableFileCollection

    @get:Classpath
    public abstract val pluginClasspath: ConfigurableFileCollection

    @get:Input
    public abstract val platform: Property<ApiPlatform>

    @get:Input
    public abstract val moduleName: Property<String>

    @get:OutputDirectory
    public abstract val output: DirectoryProperty

    @get:Inject
    internal abstract val workerExecutor: WorkerExecutor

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

        val files = fragments.flatMap { (_, files) ->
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
        val pluginId = ShuttleBuildConfig.COMPILER_PLUGIN_ID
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
                val names = fragments.joinToString(",") { (fragment, _) ->
                    fragment.name
                }

                add("-Xfragments=$names")

                fragments.forEach { (fragment, files) ->
                    files.forEach { add("-Xfragment-sources=${fragment.name}:${it.absolutePath}") }
                    fragment.refines.forEach { add("-Xfragment-refines=${fragment.name}:$it") }
                }
            }

            files.forEach { add(it.absolutePath) }
        }
    }

    internal interface GenerateParameters : WorkParameters {

        val compiler: Property<String>
        val arguments: ListProperty<String>
    }

    // Runs the compiler by name. Only the compiler classpath knows its classes.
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
                error("Shuttle API generation failed with $exitCode:\n$messages")
            }
        }
    }
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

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

private const val CLIENT_SERVICE = "ClientService"
