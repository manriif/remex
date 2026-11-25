package remex.client.compiler.reference

import remex.client.compiler.block.Block
import remex.client.compiler.block.Operand
import remex.client.compiler.literal.LiteralScopeImpl
import remex.client.compiler.reference.operand.operation
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.internal.instruction.GetOperationInstruction
import remex.internal.instruction.SetByteArrayInstruction
import remex.internal.instruction.SizeOperationInstruction
import remex.reference.BooleanReference
import remex.reference.ByteReference
import remex.reference.IntReference
import remex.reference.ByteArrayReference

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

    fun Get(index: Int): ByteReference = Get(LiteralScopeImpl.Literal(index))

    fun IsEmpty(): BooleanReference =
        Size.impl.Equals(LiteralScopeImpl.Literal(0))

    fun IsNotEmpty(): BooleanReference =
        Size.impl.NotEquals(LiteralScopeImpl.Literal(0))

    // Replaces the byte at the index, now.
    fun write(block: Block<*>, index: IntReference, value: ByteReference) {
        operand.emit(block)
        index.referenceImpl.operand.emit(block)
        value.referenceImpl.operand.emit(block)
        block.addInstruction(SetByteArrayInstruction)
    }

    override fun toString(): String = referenceToString()
}

internal val ByteArrayReference.impl: ByteArrayReferenceImpl
    get() = resolved()
