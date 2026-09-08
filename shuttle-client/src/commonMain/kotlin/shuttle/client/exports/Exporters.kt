package shuttle.client.exports

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.UninitializedVariable
import shuttle.value.ValueType

internal interface Exporter {

    fun <T> export(
        block: Block,
        name: String,
        type: ValueType<T>
    ): LabelledExport<T>
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal class PushExporter(private val pushers: MutableMap<Short, Pusher<*>>) : Exporter {

    override fun <T> export(
        block: Block,
        name: String,
        type: ValueType<T>
    ): LabelledExport<T> {
        val variable = block.variables.createExported(name, type)
        val export = LabelledExport<T>(variable.label)
        val pusher = Pusher(export, variable.type)

        check(pushers.put(variable.index, pusher) == null) {
            "A pusher is already associated with the given variable"
        }

        block.run {
            addInstruction(VariableInstructionResolver.Store(variable))
            addInstruction(VariableInstructionResolver.Push(variable))
        }

        return export
    }
}

internal class OutputExporter(
    private val variables: MutableMap<String, UninitializedVariable<*>>
) : Exporter {

    override fun <T> export(
        block: Block,
        name: String,
        type: ValueType<T>
    ): LabelledExport<T> {
        val variable = block.variables.createUninitialized(name, type)
        val export = LabelledExport<T>(variable.label)

        block.addInstruction(VariableInstructionResolver.Store(variable))
        variables[name] = variable

        return export
    }
}