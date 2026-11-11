package shuttle.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid

internal class ShuttleIrGenerationExtension : IrGenerationExtension {

    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        val transformers = listOf<IrVisitorVoid>(
            AdapterIrGenerator(pluginContext)
        )

        for (transformer in transformers) {
            moduleFragment.acceptChildrenVoid(transformer)
        }

        ServiceDefaultsIrGenerator(pluginContext).generate(moduleFragment)
        ClientServiceIrGenerator(pluginContext).generate(moduleFragment)
        ClientEnvironmentIrGenerator(pluginContext).generate(moduleFragment)
        ServerServiceIrGenerator(pluginContext).generate(moduleFragment)
        ServerEnvironmentIrGenerator(pluginContext).generate(moduleFragment)
    }
}
