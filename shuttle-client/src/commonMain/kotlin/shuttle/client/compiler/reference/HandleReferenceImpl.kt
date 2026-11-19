package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.internal.value.ValueType
import shuttle.reference.HandleReference

// An object the server owns, which never leaves it.
internal class HandleReferenceImpl<T>(override val operand: Operand) :
    HandleReference<T>,
    ReferenceInternal<HandleReference<T>> {

    override val valueType: ValueType<*>
        get() = ValueType.OfServerHandle

    override fun withOperand(operand: Operand): HandleReference<T> = HandleReferenceImpl(operand)

    override fun toString(): String = referenceToString()
}
