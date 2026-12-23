@file:Suppress("unused")

package remex.compiler

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.devkit.DevKitComponentRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter
import remex.compiler.fir.service.api.ApiGeneration
import remex.compiler.ir.RemexIrGenerationExtension
import java.io.File

internal class RemexCompilerPluginRegistrar : DevKitComponentRegistrar {

    override fun CompilerPluginRegistrar.ExtensionStorage.registerExtensions(
        configuration: CompilerConfiguration
    ) {
        val apiOutput = configuration[RemexOptions.apiOutput]
        val apiSources = configuration.getList(RemexOptions.apiSources)
        val sourcePositions = configuration[RemexOptions.sourcePositions, false]
        val generatedSources = configuration[RemexOptions.generatedSources]?.let(::File)

        val generation = apiOutput?.let {
            ApiGeneration(output = File(it), sources = apiSources.map(::File))
        }

        FirExtensionRegistrarAdapter.registerExtension(RemexFirExtensionRegistrar(generation))

        IrGenerationExtension.registerExtension(
            RemexIrGenerationExtension(sourcePositions, generatedSources)
        )
    }
}
