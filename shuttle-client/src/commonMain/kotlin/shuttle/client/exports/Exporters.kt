package shuttle.client.exports

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.reference.UninitializedVariable
import shuttle.value.ValueType

internal interface Exporter {

    fun <T> export(
        name: String,
        type: ValueType<T>,
        block: Block,
        source: StackValueSource
    ): LabelledExport<T>
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal class PushExporter(private val pushers: MutableMap<Short, Pusher<*>>) : Exporter {

    override fun <T> export(
        name: String,
        type: ValueType<T>,
        block: Block,
        source: StackValueSource
    ): LabelledExport<T> {
        val variable = block.variables.createExported(name, type)
        val export = LabelledExport<T>(variable.label)
        val pusher = Pusher(export, variable.type)

        check(pushers.put(variable.index, pusher) == null) {
            "A pusher is already associated with the given variable"
        }

        source.push(block)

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
        name: String,
        type: ValueType<T>,
        block: Block,
        source: StackValueSource
    ): LabelledExport<T> {
        val variable = block.variables.createUninitialized(name, type)
        source.push(block)
        block.addInstruction(VariableInstructionResolver.Store(variable))
        variables[name] = variable

        return LabelledExport(variable.label)
    }
}