package shuttle.compiler

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter
import shuttle.compiler.fir.service.api.ApiGeneration
import shuttle.compiler.ir.ShuttleIrGenerationExtension
import java.io.File

internal class ShuttleCompilerPluginRegistrar : CompilerPluginRegistrar() {

    override val pluginId: String = ShuttleBuildConfig.COMPILER_PLUGIN_ID
    override val supportsK2: Boolean = true

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        val apiOutput = configuration[ShuttleOptions.apiOutput]
        val apiSources = configuration.getList(ShuttleOptions.apiSources)
        val sourcePositions = configuration[ShuttleOptions.sourcePositions, false]
        val generatedSources = configuration[ShuttleOptions.generatedSources]?.let(::File)

        val generation = apiOutput?.let {
            ApiGeneration(output = File(it), sources = apiSources.map(::File))
        }

        FirExtensionRegistrarAdapter.registerExtension(ShuttleFirExtensionRegistrar(generation))
        IrGenerationExtension.registerExtension(
            ShuttleIrGenerationExtension(sourcePositions, generatedSources)
        )
    }
}
