package remex.compiler.ir

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import java.io.File

internal class RemexIrGenerationExtension(
    private val sourcePositions: Boolean,
    private val generatedSources: File?
) : IrGenerationExtension {

    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        // First, so only the statements the user wrote get a position.
        if (sourcePositions) {
            SourcePositionIrGenerator(pluginContext, generatedSources).generate(moduleFragment)
        }

        // Before the lazy arguments, so a value widened as an argument moves widened.
        WideningIrGenerator(pluginContext).generate(moduleFragment)

        // After the positions, which a moved argument keeps.
        LazyArgumentIrGenerator(pluginContext).generate(moduleFragment)

        // The caches join their objects last, once nothing walks the declarations anymore.
        val caches = AdapterCaches(pluginContext)
        val adapters = AdapterIrGenerator(pluginContext, caches)

        moduleFragment.acceptChildrenVoid(adapters)
        adapters.addCaches()

        ServiceDefaultsIrGenerator(pluginContext).generate(moduleFragment)

        val generated = moduleFragment.generatedDeclarations()

        ClientServiceIrGenerator(pluginContext).generate(generated)
        ClientEnvironmentIrGenerator(pluginContext).generate(generated)
        ServerServiceIrGenerator(pluginContext, caches).generate(generated)
        ServerEnvironmentIrGenerator(pluginContext).generate(generated)
        caches.add()
    }
}
