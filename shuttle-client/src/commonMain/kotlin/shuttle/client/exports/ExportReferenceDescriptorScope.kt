package shuttle.client.exports

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.instruction.VariableInstructionResolver
import shuttle.client.compiler.reference.PrimitiveReference.Companion.impl
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.reference.ReferenceDescriptor
import shuttle.closeable.UnsafeCloseableScope
import kotlin.reflect.KProperty1

internal class ExportReferenceDescriptorScope<T>(
    private val block: Block,
    private val pushers: MutableMap<Short, Pusher<*>>,
    private val export: T
) : ReferenceDescriptor.Scope<T>,
    UnsafeCloseableScope() {

    override fun property(property: KProperty1<T, Reference.Primitive<*, *>>): Unit = notClosed {
        val reference = property.get(export).impl
        val variable = block.variables.createExported(property.name, reference.metadata.type)
        val pusher = Pusher(reference, variable.type)

        check(pushers.put(variable.index, pusher) == null) {
            "A pusher is already associated with the given variable"
        }

        reference.source.push(block)
        variable.store(block)
        block.addInstruction(VariableInstructionResolver.Push(variable))
    }
}