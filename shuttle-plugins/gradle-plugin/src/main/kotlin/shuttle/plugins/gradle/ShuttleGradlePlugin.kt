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
package shuttle.plugins.gradle

import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilerPluginSupportPlugin
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet
import org.jetbrains.kotlin.gradle.plugin.SubpluginArtifact
import org.jetbrains.kotlin.gradle.plugin.SubpluginOption
import org.jetbrains.kotlin.gradle.tasks.BaseKotlinCompile
import java.io.File

public class ShuttleGradlePlugin : KotlinCompilerPluginSupportPlugin {

    override fun apply(target: Project) {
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
        registerApiTask(kotlinCompilation)
        return kotlinCompilation.project.provider { emptyList() }
    }

    ///////////////////////////////////////////////////////////////////////////
    // API generation
    ///////////////////////////////////////////////////////////////////////////

    // One task per source set, run by the compilation it is the default source set of.
    private fun registerApiTask(compilation: KotlinCompilation<*>) {
        val project = compilation.project
        val sourceSet = compilation.defaultSourceSet
        val taskName = "generate${sourceSet.name.replaceFirstChar(Char::uppercaseChar)}ShuttleApi"

        val compiler = when (compilation.platformType) {
            // The legacy metadata compilation shares commonMain with its own compilation.
            KotlinPlatformType.common if compilation.name == LEGACY_METADATA_COMPILATION -> return
            KotlinPlatformType.common -> "org.jetbrains.kotlin.cli.metadata.KotlinMetadataCompiler"
            KotlinPlatformType.jvm -> "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler"
            else -> return
        }

        if (taskName in project.tasks.names) {
            return
        }

        val generated = project.layout.buildDirectory.dir("generated/shuttle/${sourceSet.name}/kotlin")
        val generatedRoot = project.layout.buildDirectory.dir("generated/shuttle").map { it.asFile }

        // Source directories without the generated API, read lazily to not depend on the task itself.
        fun directories(set: KotlinSourceSet) = project.provider {
            set.kotlin.srcDirs.filterNot { it.startsWith(generatedRoot.get()) }
        }

        val task = project.tasks.register(taskName, ShuttleApiTask::class.java) { task ->
            val sourceSets = compilation.allKotlinSourceSets
            task.output.set(generated)

            // Same libraries and compiler plugins as the compilation. Read from the task itself,
            // a mapped task provider would depend on the compilation, which reads this task's output.
            // Shared native source sets compile with the native compiler, which is not supported yet.
            val compile = compilation.compileTaskProvider.get() as? BaseKotlinCompile

            if (compile == null) {
                task.enabled = false
                return@register
            }

            task.sources.from(sourceSets.map(::directories))
            task.apiSources.set(directories(sourceSet).map { it.map(File::getAbsolutePath) })
            task.libraries.from(compile.libraries)
            task.compilerClasspath.from(project.configurations.named(COMPILER_CLASSPATH))
            task.pluginClasspath.from(compile.pluginClasspath)
            task.compiler.set(compiler)

            task.fragments.set(project.provider {
                sourceSets.map { set ->
                    ShuttleApiTask.Fragment(
                        name = set.name,
                        directories = directories(set).get().map(File::getAbsolutePath),
                        refines = set.dependsOn.filter { it in sourceSets }.map { it.name }
                    )
                }
            })

            task.arguments.set(
                buildList {
                    add("-module-name")
                    add("${project.name}_${sourceSet.name}")
                    add("-Xmulti-platform")

                    when (compilation.platformType) {
                        KotlinPlatformType.common -> add("-Xmetadata-klib")
                        else -> {
                            add("-no-stdlib")
                            add("-no-reflect")
                        }
                    }
                }
            )
        }

        sourceSet.kotlin.srcDir(task.flatMap { it.output })

        // The IDE runs this on sync, the API exists before the first build.
        project.tasks.matching { it.name == IDE_IMPORT_TASK }.configureEach { it.dependsOn(task) }
    }

    private companion object {

        const val COMPILER_CLASSPATH = "kotlinCompilerClasspath"
        const val IDE_IMPORT_TASK = "prepareKotlinIdeaImport"
        const val LEGACY_METADATA_COMPILATION = "main"
    }
}
