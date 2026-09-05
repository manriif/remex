package shuttle.client.exports

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.value.ValueType

internal class NestedExportResolver(
    private val compilation: Compilation,
    private val exports: MutableMap<Export<*>, UninitializedVariable<*>>
) : ExportResolver {

    override fun <T> export(
        name: String,
        type: ValueType<T>
    ): NamedExport<T> {
        val export = NamedExport<T>(name)
        val variable = compilation.variables.createUninitialized(name, type)
        val resolver = VariableInstructionResolver.Store(variable)

        compilation.currentBlock.addInstruction(resolver)
        exports[export] = variable

        return export
    }
}