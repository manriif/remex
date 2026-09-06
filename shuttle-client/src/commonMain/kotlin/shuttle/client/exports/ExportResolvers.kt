package shuttle.client.exports

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.value.ValueType

internal interface ExportResolver {

    fun <T> export(
        compilation: Compilation,
        name: String,
        type: ValueType<T>
    ): NamedExport<T>
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal class PushExportResolver(private val pushMap: PushMap) : ExportResolver {

    override fun <T> export(
        compilation: Compilation,
        name: String,
        type: ValueType<T>
    ): NamedExport<T> = pushMap.export(compilation, name, type)
}

internal class OutputExportResolver(
    private val propertyExports: MutableMap<String, NamedExport<*>>,
    private val exportVariables: MutableMap<NamedExport<*>, UninitializedVariable<*>>
) : ExportResolver {

    override fun <T> export(
        compilation: Compilation,
        name: String,
        type: ValueType<T>
    ): NamedExport<T> {
        val export = NamedExport<T>("${compilation.name}#${name}")
        val variable = compilation.variables.createUninitialized(name, type)

        compilation.currentBlock.addInstruction(VariableInstructionResolver.Store(variable))

        propertyExports[name] = export
        exportVariables[export] = variable

        return export
    }
}