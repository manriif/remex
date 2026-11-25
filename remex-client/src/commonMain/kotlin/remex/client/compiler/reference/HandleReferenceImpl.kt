package remex.client.compiler.reference

import remex.client.compiler.block.Operand
import remex.internal.value.ValueType
import remex.reference.HandleReference

// An object the server owns, which never leaves it.
internal class HandleReferenceImpl<T>(override val operand: Operand) :
    HandleReference<T>,
    ReferenceInternal<HandleReference<T>> {

    override val valueType: ValueType<*>
        get() = ValueType.OfServerHandle

    override fun withOperand(operand: Operand): HandleReference<T> = HandleReferenceImpl(operand)

    override fun toString(): String = referenceToString()
}
