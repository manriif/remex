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
package shuttle.gradle

import org.gradle.api.Named
import org.gradle.api.Project
import org.gradle.api.attributes.Usage
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.plugin.FilesSubpluginOption
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilerPluginSupportPlugin
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet
import org.jetbrains.kotlin.gradle.plugin.SubpluginArtifact
import org.jetbrains.kotlin.gradle.plugin.SubpluginOption
import org.jetbrains.kotlin.gradle.tasks.KotlinCompileTool
import shuttle.gradle.ShuttleApiTask.Fragment
import java.io.File

public class ShuttleGradlePlugin : KotlinCompilerPluginSupportPlugin {

    // The compilations of the project, a plugin instance is applied to a single project.
    private val compilations = mutableListOf<KotlinCompilation<*>>()

    override fun apply(target: Project) {
        val artifact = getPluginArtifact()
        val coordinates = "${artifact.groupId}:${artifact.artifactId}:${artifact.version}"

        target.extensions.create(EXTENSION, ShuttleExtension::class.java)

        // The API writer needs the plugin dependencies.
        // Native plugin classpaths are not transitive.
        target.configurations.register(API_PLUGIN_CLASSPATH) { configuration ->
            configuration.isCanBeConsumed = false
            configuration.dependencies.add(target.dependencies.create(coordinates))

            configuration.attributes.attribute(
                Usage.USAGE_ATTRIBUTE,
                target.objects.named(Usage::class.java, Usage.JAVA_RUNTIME)
            )
        }

        // One entry point for the IDE, compilations run the source set tasks themselves.
        target.tasks.register(API_TASK) { task ->
            task.group = TASK_GROUP
            task.description = "Generates the Shuttle API sources of every source set."
        }
    }

    override fun isApplicable(kotlinCompilation: KotlinCompilation<*>): Boolean = true

    override fun getCompilerPluginId(): String = ShuttleBuildConfig.COMPILER_PLUGIN_ID

    override fun getPluginArtifact(): SubpluginArtifact = SubpluginArtifact(
        groupId = ShuttleBuildConfig.COMPILER_PLUGIN_GROUP,
        artifactId = ShuttleBuildConfig.COMPILER_PLUGIN_NAME,
        version = ShuttleBuildConfig.COMPILER_PLUGIN_VERSION
    )

    override fun applyToCompilation(
        kotlinCompilation: KotlinCompilation<*>
    ): Provider<List<SubpluginOption>> {
        val project = kotlinCompilation.project

        if (kotlinCompilation.apiPlatform() != null) {
            compilations += kotlinCompilation
            kotlinCompilation.allKotlinSourceSets.forEach { project.registerApiTask(it) }
        }

        val extension = project.extensions.getByType(ShuttleExtension::class.java)
        val release = kotlinCompilation.name.contains(RELEASE, ignoreCase = true)

        // The generated API writes no source position, its caller does.
        return extension.sourcePositions.orElse(!release).map { enabled ->
            val generated = project.layout.buildDirectory.dir(GENERATED_DIRECTORY).get().asFile

            listOf(
                SubpluginOption(SOURCE_POSITIONS_OPTION, enabled.toString()),
                FilesSubpluginOption(GENERATED_SOURCES_OPTION, listOf(generated))
            )
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // API generation
    ///////////////////////////////////////////////////////////////////////////

    // One task per source set.
    // Its compilation is chosen when the task is configured, once every compilation is known.
    private fun Project.registerApiTask(sourceSet: KotlinSourceSet) {
        val taskName = "generate${sourceSet.name.capitalized()}ShuttleApi"

        if (taskName in tasks.names) {
            return
        }

        val output = layout.buildDirectory.dir("$GENERATED_DIRECTORY/${sourceSet.name}/kotlin")

        val task = tasks.register(taskName, ShuttleApiTask::class.java) { task ->
            task.group = TASK_GROUP
            task.description = "Generates the Shuttle API sources of ${sourceSet.name}."
            task.output.set(output)
            task.configure(sourceSet, host(sourceSet))
        }

        // Built by the task without configuring it.
        sourceSet.kotlin.srcDir(files(output).builtBy(task))
        tasks.named(API_TASK).configure { it.dependsOn(task) }
    }

    // The compilation a source set is the default source set of.
    // A shared source set without one, like commonTest, is analyzed by a compilation including it.
    private fun host(sourceSet: KotlinSourceSet): KotlinCompilation<*> {
        val hosts = compilations.filter { sourceSet in it.allKotlinSourceSets }

        return hosts.firstOrNull { it.defaultSourceSet == sourceSet }
            ?: hosts.minBy { checkNotNull(it.apiPlatform()).ordinal }
    }

    // The platform analyzing a compilation, or null when the compilation gets no API.
    private fun KotlinCompilation<*>.apiPlatform(): ApiPlatform? = when (platformType) {
        // The legacy metadata compilation shares commonMain with its own compilation.
        common if name == LEGACY_METADATA_COMPILATION -> null
        common, native -> ApiPlatform.Metadata
        jvm, androidJvm -> Jvm
        js -> Js
        wasm if wasmTarget() == WASI_TARGET -> WasmWasi
        wasm -> WasmJs
    }

    // Read by name, the attribute type is not part of the Kotlin Gradle plugin API.
    private fun KotlinCompilation<*>.wasmTarget(): String? {
        val attributes = project.configurations.getByName(compileDependencyConfigurationName)
            .attributes

        val attribute = attributes.keySet().firstOrNull { it.name == WASM_TARGET_ATTRIBUTE }
        return attribute?.let { (attributes.getAttribute(it) as? Named)?.name }
    }

    private fun ShuttleApiTask.configure(
        sourceSet: KotlinSourceSet,
        compilation: KotlinCompilation<*>
    ) {
        val project = compilation.project
        val platform = checkNotNull(compilation.apiPlatform())
        val generated = project.layout.buildDirectory.dir(GENERATED_DIRECTORY)

        // Source directories without the generated API.
        // They are read lazily to not depend on the task itself.
        fun directories(set: KotlinSourceSet) = project.provider {
            set.kotlin.srcDirs.filterNot { it.startsWith(generated.get().asFile) }
        }

        // Same libraries as the compilation. Read from the task itself.
        // A mapped task provider would depend on the compilation, which reads this task's output.
        val compile = compilation.compileTaskProvider.get() as KotlinCompileTool

        // The metadata compiler takes no module structure.
        // A metadata compilation reads its refined source sets from its libraries.
        // A native compilation is analyzed as a single module.
        val sourceSets = when (compilation.platformType) {
            common -> setOf(sourceSet)
            else -> compilation.allKotlinSourceSets
        }

        sources.from(sourceSets.map(::directories))
        apiSources.set(directories(sourceSet).map { it.map(File::getAbsolutePath) })
        libraries.from(compile.libraries)
        compilerClasspath.from(project.configurations.named(COMPILER_CLASSPATH))
        pluginClasspath.from(project.configurations.named(API_PLUGIN_CLASSPATH))
        this.platform.set(platform)
        moduleName.set("${project.name}_${sourceSet.name}")

        fragments.set(project.provider {
            val fragments = sourceSets.map { set ->
                Fragment(
                    name = set.name,
                    directories = directories(set).get().map(File::getAbsolutePath),
                    refines = set.dependsOn.filter { it in sourceSets }.map { it.name }
                )
            }

            when (platform) {
                ApiPlatform.Metadata -> listOf(fragments.merged(sourceSet.name))
                else -> fragments
            }
        })
    }

    private companion object {

        const val API_PLUGIN_CLASSPATH = "shuttleApiPluginClasspath"
        const val API_TASK = "generateShuttleApi"
        const val COMPILER_CLASSPATH = "kotlinCompilerClasspath"
        const val EXTENSION = "shuttle"
        const val GENERATED_DIRECTORY = "generated/shuttle"
        const val GENERATED_SOURCES_OPTION = "generatedSources"
        const val LEGACY_METADATA_COMPILATION = "main"
        const val RELEASE = "release"
        const val SOURCE_POSITIONS_OPTION = "sourcePositions"
        const val TASK_GROUP = "shuttle"
        const val WASI_TARGET = "wasi"
        const val WASM_TARGET_ATTRIBUTE = "org.jetbrains.kotlin.wasm.target"
    }
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

private fun String.capitalized(): String = replaceFirstChar(Char::uppercaseChar)

private fun List<Fragment>.merged(name: String): Fragment = Fragment(
    name = name,
    directories = flatMap { it.directories },
    refines = emptyList()
)
