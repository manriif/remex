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

import org.gradle.api.GradleException
import org.gradle.api.Named
import org.gradle.api.Project
import org.gradle.api.attributes.Usage
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.SourceSet.MAIN_SOURCE_SET_NAME
import org.jetbrains.kotlin.gradle.plugin.FilesSubpluginOption
import org.jetbrains.kotlin.gradle.plugin.KotlinBasePlugin
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilerPluginSupportPlugin
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet.Companion.COMMON_MAIN_SOURCE_SET_NAME
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSetContainer
import org.jetbrains.kotlin.gradle.plugin.SubpluginArtifact
import org.jetbrains.kotlin.gradle.plugin.SubpluginOption
import org.jetbrains.kotlin.gradle.tasks.KotlinCompileTool
import org.jetbrains.kotlin.tooling.core.KotlinToolingVersion
import remex.gradle.RemexApiTask.Fragment
import java.io.File

/**
 * The Gradle plugin of Remex, `io.github.manriif.remex`.
 *
 * It applies the Remex compiler plugin to every Kotlin compilation, and gives each source set a
 * [RemexApiTask] named like `generateCommonMainRemexApi`, which writes its client API.
 * Compilations run the tasks of their source sets themselves, and `generateRemexApi` runs them
 * all. The `remex { }` extension, a [RemexExtension], configures the plugin.
 *
 * Like the Kotlin plugin with its standard library, it adds `remex-stdlib` to the main source
 * set, `commonMain` in a multiplatform project. It also stops the build when the project's Kotlin
 * is older than the oldest version that the compiler plugin supports.
 */
public class RemexGradlePlugin : KotlinCompilerPluginSupportPlugin {

    // The compilations of the project, a plugin instance is applied to a single project.
    private val compilations = mutableListOf<KotlinCompilation<*>>()

    override fun apply(target: Project) {
        val artifact = getPluginArtifact()
        val coordinates = "${artifact.groupId}:${artifact.artifactId}:${artifact.version}"

        target.extensions.create(EXTENSION, RemexExtension::class.java)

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
            task.description = "Generates the Remex API sources of every source set."
        }

        target.plugins.withType(KotlinBasePlugin::class.java) { kotlin ->
            checkKotlinVersion(kotlin.pluginVersion)
            target.addStdlib()
        }
    }

    override fun isApplicable(kotlinCompilation: KotlinCompilation<*>): Boolean = true

    override fun getCompilerPluginId(): String = RemexBuildConfig.COMPILER_PLUGIN_ID

    override fun getPluginArtifact(): SubpluginArtifact = SubpluginArtifact(
        groupId = RemexBuildConfig.COMPILER_PLUGIN_GROUP,
        artifactId = RemexBuildConfig.COMPILER_PLUGIN_NAME,
        version = RemexBuildConfig.COMPILER_PLUGIN_VERSION
    )

    override fun applyToCompilation(
        kotlinCompilation: KotlinCompilation<*>
    ): Provider<List<SubpluginOption>> {
        val project = kotlinCompilation.project

        if (kotlinCompilation.apiPlatform() != null) {
            compilations += kotlinCompilation
            kotlinCompilation.allKotlinSourceSets.forEach { project.registerApiTask(it) }
        }

        val extension = project.extensions.getByType(RemexExtension::class.java)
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
    // Kotlin
    ///////////////////////////////////////////////////////////////////////////

    // Below its oldest build of the compiler plugin, the DevKit skips the plugin without a word.
    private fun checkKotlinVersion(version: String) {
        val minimum = RemexBuildConfig.MINIMUM_KOTLIN_VERSION
        val remex = RemexBuildConfig.COMPILER_PLUGIN_VERSION

        if (KotlinToolingVersion(version) < KotlinToolingVersion(minimum)) {
            throw GradleException(
                "Remex $remex needs Kotlin $minimum or newer. This project uses Kotlin $version."
            )
        }
    }

    // Unless a property turns it off, like the Kotlin standard library.
    private fun Project.addStdlib() {
        val enabled = providers.gradleProperty(STDLIB_PROPERTY).map(String::toBoolean)

        if (!enabled.getOrElse(true)) {
            return
        }

        extensions.getByType(KotlinSourceSetContainer::class.java).sourceSets
            .matching { it.name == COMMON_MAIN_SOURCE_SET_NAME || it.name == MAIN_SOURCE_SET_NAME }
            .configureEach { it.dependencies { api(RemexBuildConfig.STDLIB_COORDINATES) } }
    }

    ///////////////////////////////////////////////////////////////////////////
    // API generation
    ///////////////////////////////////////////////////////////////////////////

    // One task per source set.
    // Its compilation is chosen when the task is configured, once every compilation is known.
    private fun Project.registerApiTask(sourceSet: KotlinSourceSet) {
        val taskName = "generate${sourceSet.name.capitalized()}RemexApi"

        if (taskName in tasks.names) {
            return
        }

        val output = layout.buildDirectory.dir("$GENERATED_DIRECTORY/${sourceSet.name}/kotlin")

        val task = tasks.register(taskName, RemexApiTask::class.java) { task ->
            task.group = TASK_GROUP
            task.description = "Generates the Remex API sources of ${sourceSet.name}."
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

    private fun RemexApiTask.configure(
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

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        const val API_PLUGIN_CLASSPATH = "remexApiPluginClasspath"
        const val API_TASK = "generateRemexApi"
        const val COMPILER_CLASSPATH = "kotlinCompilerClasspath"
        const val EXTENSION = "remex"
        const val GENERATED_DIRECTORY = "generated/remex"
        const val GENERATED_SOURCES_OPTION = "generatedSources"
        const val LEGACY_METADATA_COMPILATION = "main"
        const val RELEASE = "release"
        const val SOURCE_POSITIONS_OPTION = "sourcePositions"
        const val STDLIB_PROPERTY = "remex.stdlib.default.dependency"
        const val TASK_GROUP = "remex"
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
