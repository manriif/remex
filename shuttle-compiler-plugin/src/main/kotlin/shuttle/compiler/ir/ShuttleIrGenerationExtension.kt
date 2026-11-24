package shuttle.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import java.io.File

internal class ShuttleIrGenerationExtension(
    private val sourcePositions: Boolean,
    private val generatedSources: File?
) : IrGenerationExtension {

    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        // First, so only the statements the user wrote get a position.
        if (sourcePositions) {
            SourcePositionIrGenerator(pluginContext, generatedSources).generate(moduleFragment)
        }

        val adapters = AdapterIrGenerator(pluginContext)

        moduleFragment.acceptChildrenVoid(adapters)
        adapters.addCaches()

        ServiceDefaultsIrGenerator(pluginContext).generate(moduleFragment)

        val generated = moduleFragment.generatedDeclarations()

        ClientServiceIrGenerator(pluginContext).generate(generated)
        ClientEnvironmentIrGenerator(pluginContext).generate(generated)
        ServerServiceIrGenerator(pluginContext).generate(generated)
        ServerEnvironmentIrGenerator(pluginContext).generate(generated)
    }
}
