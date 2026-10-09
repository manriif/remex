package shuttle.client.exports

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.StackValueSource
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.compiler.primitive.PrimitiveMetadata
import shuttle.client.compiler.reference.Reference.Primitive

internal interface Exporter {

    fun <T> export(
        block: Block,
        source: StackValueSource,
        name: String,
        metadata: PrimitiveMetadata<T, *>
    ): LabelledExport<T>
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

internal class PushExporter(private val pushers: MutableMap<Short, Pusher<*>>) : Exporter {

    override fun <T> export(
        block: Block,
        source: StackValueSource,
        name: String,
        metadata: PrimitiveMetadata<T, *>
    ): LabelledExport<T> {
        val variable = block.variables.createExported(name, metadata.type)
        val export = LabelledExport<T>(variable.label)
        val pusher = Pusher(export, variable.type)

        check(pushers.put(variable.index, pusher) == null) {
            "A pusher is already associated with the given variable"
        }

        source.push(block)
        variable.store(block)
        block.addInstruction(VariableInstructionResolver.Push(variable))

        return export
    }
}

internal class OutputExporter(private val mapping: MutableMap<LabelledExport<*>, Primitive<*, *>>) :
    Exporter {

    override fun <T> export(
        block: Block,
        source: StackValueSource,
        name: String,
        metadata: PrimitiveMetadata<T, *>
    ): LabelledExport<T> {
        val variable = block.variables.createUninitialized(name, metadata.type)
        val export = LabelledExport<T>(variable.label)
        mapping[export] = metadata.factory(variable)

        source.push(block)
        variable.store(block)

        return export
    }
}