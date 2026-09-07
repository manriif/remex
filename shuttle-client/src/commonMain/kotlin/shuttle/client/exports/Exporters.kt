package shuttle.client.exports

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.value.ValueType

internal interface Exporter {

    fun <T> export(
        compilation: Compilation,
        name: String,
        type: ValueType<T>
    ): LabelledExport<T>
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal class PushExporter(private val pushMap: PushMap) : Exporter {

    override fun <T> export(
        compilation: Compilation,
        name: String,
        type: ValueType<T>
    ): LabelledExport<T> = pushMap.export(compilation, name, type)
}

internal class OutputExporter(
    private val variables: MutableMap<String, UninitializedVariable<*>>
) : Exporter {

    override fun <T> export(
        compilation: Compilation,
        name: String,
        type: ValueType<T>
    ): LabelledExport<T> {
        val variable = compilation.variables.createUninitialized(name, type)
        val export = LabelledExport<T>(variable.label)

        compilation.currentBlock.addInstruction(VariableInstructionResolver.Store(variable))
        variables[name] = variable

        return export
    }
}