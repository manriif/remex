@file:Suppress("FunctionName", "PropertyName")

package remex.client.compiler.reference

import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.literal.Literals
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.operand.operation
import remex.internal.instruction.GetOperationInstruction
import remex.internal.instruction.SetByteArrayInstruction
import remex.internal.instruction.SizeOperationInstruction
import remex.reference.BooleanReference
import remex.reference.ByteArrayReference
import remex.reference.ByteReference
import remex.reference.IntReference

internal class ByteArrayReferenceImpl(operand: Operand) :
    ByteArrayReference,
    BuiltinReferenceInternal<ByteArrayReference> by BuiltinReferenceImpl(
        BuiltinType.ByteArray,
        operand
    ) {

    val Size: IntReference
        get() = BuiltinType.Int(operation(SizeOperationInstruction))

    fun Get(index: IntReference): ByteReference =
        BuiltinType.Byte(operation(index.referenceImpl, GetOperationInstruction))

    fun Get(index: Int): ByteReference = Get(Literals.Literal(index))

    fun IsEmpty(): BooleanReference =
        Size.impl.Equals(Literals.Literal(0))

    fun IsNotEmpty(): BooleanReference =
        Size.impl.NotEquals(Literals.Literal(0))

    // Replaces the byte at the index, now.
    fun write(block: Block<*>, index: IntReference, value: ByteReference) {
        operand.emit(block)
        index.referenceImpl.operand.emit(block)
        value.referenceImpl.operand.emit(block)
        block.addInstruction(SetByteArrayInstruction)
    }
}

internal val ByteArrayReference.impl: ByteArrayReferenceImpl
    get() = resolved()
