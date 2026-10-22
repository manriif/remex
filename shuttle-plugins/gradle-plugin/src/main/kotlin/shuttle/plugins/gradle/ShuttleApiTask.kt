package shuttle.plugins.gradle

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
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.workers.WorkAction
import org.gradle.workers.WorkParameters
import org.gradle.workers.WorkerExecutor
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
import javax.inject.Inject

// Writes the API of the client services declared in one source set.
// The compiler only analyzes here. Calls to an API not generated yet fail to resolve and are ignored.
@CacheableTask
public abstract class ShuttleApiTask : DefaultTask() {

    // Every source the compilation sees, without the generated API.
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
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
    public abstract val compiler: Property<String>

    @get:Input
    public abstract val arguments: ListProperty<String>

    @get:OutputDirectory
    public abstract val output: DirectoryProperty

    @get:Inject
    internal abstract val workerExecutor: WorkerExecutor

    public data class Fragment(val name: String, val directories: List<String>, val refines: List<String>) : java.io.Serializable

    @TaskAction
    internal fun generate() {
        val output = output.get().asFile
        output.deleteRecursively()
        output.mkdirs()

        val fragments = fragments.get().map { fragment ->
            fragment to fragment.directories.map(::File).filter(File::isDirectory).flatMap { directory ->
                directory.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
            }
        }

        val files = fragments.flatMap { (_, files) -> files }

        if (files.isEmpty()) {
            return
        }

        val pluginId = ShuttleBuildConfig.COMPILER_PLUGIN_ID

        val arguments = buildList {
            addAll(this@ShuttleApiTask.arguments.get())
            add("-classpath")
            add(libraries.files.filter(File::exists).joinToString(File.pathSeparator))
            add("-d")
            add(temporaryDir.resolve("classes").absolutePath)
            add("-Xplugin=${pluginClasspath.files.joinToString(",")}")
            add("-P")
            add("plugin:$pluginId:apiOutput=${output.absolutePath}")

            apiSources.get().forEach { source ->
                add("-P")
                add("plugin:$pluginId:apiSource=$source")
            }

            if (fragments.size > 1) {
                add("-Xfragments=${fragments.joinToString(",") { (fragment, _) -> fragment.name }}")

                fragments.forEach { (fragment, files) ->
                    files.forEach { add("-Xfragment-sources=${fragment.name}:${it.absolutePath}") }
                    fragment.refines.forEach { add("-Xfragment-refines=${fragment.name}:$it") }
                }
            }

            files.forEach { add(it.absolutePath) }
        }

        workerExecutor.classLoaderIsolation { spec -> spec.classpath.from(compilerClasspath) }.submit(Generate::class.java) { parameters ->
            parameters.compiler.set(compiler)
            parameters.arguments.set(arguments)
        }
    }

    internal interface GenerateParameters : WorkParameters {

        val compiler: Property<String>

        val arguments: ListProperty<String>
    }

    // Runs the compiler by name. Only the compiler classpath knows its classes.
    internal abstract class Generate : WorkAction<GenerateParameters> {

        override fun execute() {
            val compiler = Class.forName(parameters.compiler.get()).getDeclaredConstructor().newInstance()
            val exec = compiler.javaClass.getMethod("exec", PrintStream::class.java, Array<String>::class.java)
            val messages = ByteArrayOutputStream()

            val exitCode = PrintStream(messages).use { stream ->
                exec.invoke(compiler, stream, parameters.arguments.get().toTypedArray()).toString()
            }

            // Compilation errors are expected. A crash is not.
            if (exitCode != "OK" && exitCode != "COMPILATION_ERROR") {
                error("Shuttle API generation failed with $exitCode:\n$messages")
            }
        }
    }
}
