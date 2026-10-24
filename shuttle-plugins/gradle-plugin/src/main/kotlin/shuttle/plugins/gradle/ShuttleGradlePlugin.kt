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
        val compiler = compilation.apiCompiler() ?: return

        if (taskName in project.tasks.names) {
            return
        }

        val task = project.tasks.register(taskName, ShuttleApiTask::class.java) { task ->
            task.configure(compilation, compiler)
        }

        sourceSet.kotlin.srcDir(task.flatMap { it.output })

        // The IDE runs this on sync, the API exists before the first build.
        project.tasks.matching { it.name == IdeImportTask }.configureEach { it.dependsOn(task) }
    }

    // The compiler analyzing a compilation, or null when the compilation gets no API.
    private fun KotlinCompilation<*>.apiCompiler(): String? = when (platformType) {
        // The legacy metadata compilation shares commonMain with its own compilation.
        KotlinPlatformType.common if name == LegacyMetadataCompilation -> null
        KotlinPlatformType.common -> "org.jetbrains.kotlin.cli.metadata.KotlinMetadataCompiler"
        KotlinPlatformType.jvm -> "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler"
        else -> null
    }

    private fun ShuttleApiTask.configure(compilation: KotlinCompilation<*>, compiler: String) {
        val project = compilation.project
        val sourceSet = compilation.defaultSourceSet
        val sourceSets = compilation.allKotlinSourceSets
        val generated = project.layout.buildDirectory.dir("generated/shuttle")

        // Source directories without the generated API.
        // They are read lazily to not depend on the task itself.
        fun directories(set: KotlinSourceSet) = project.provider {
            set.kotlin.srcDirs.filterNot { it.startsWith(generated.get().asFile) }
        }

        output.set(generated.map { it.dir("${sourceSet.name}/kotlin") })

        // Same libraries and compiler plugins as the compilation. Read from the task itself.
        // A mapped task provider would depend on the compilation, which reads this task's output.
        // Shared native source sets compile with the native compiler, not supported yet.
        val compile = compilation.compileTaskProvider.get() as? BaseKotlinCompile

        if (compile == null) {
            enabled = false
            return
        }

        sources.from(sourceSets.map(::directories))
        apiSources.set(directories(sourceSet).map { it.map(File::getAbsolutePath) })
        libraries.from(compile.libraries)
        compilerClasspath.from(project.configurations.named(CompilerClasspath))
        pluginClasspath.from(compile.pluginClasspath)
        this.compiler.set(compiler)

        fragments.set(project.provider {
            sourceSets.map { set ->
                ShuttleApiTask.Fragment(
                    name = set.name,
                    directories = directories(set).get().map(File::getAbsolutePath),
                    refines = set.dependsOn.filter { it in sourceSets }.map { it.name }
                )
            }
        })

        arguments.set(compilation.apiArguments())
    }

    private fun KotlinCompilation<*>.apiArguments(): List<String> = buildList {
        add("-module-name")
        add("${project.name}_${defaultSourceSet.name}")
        add("-Xmulti-platform")

        when (platformType) {
            KotlinPlatformType.common -> add("-Xmetadata-klib")

            else -> {
                add("-no-stdlib")
                add("-no-reflect")
            }
        }
    }

    private companion object {

        const val CompilerClasspath = "kotlinCompilerClasspath"
        const val IdeImportTask = "prepareKotlinIdeaImport"
        const val LegacyMetadataCompilation = "main"
    }
}
