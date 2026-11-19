package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.internal.instruction.GetOperationInstruction
import shuttle.internal.instruction.SetByteArrayInstruction
import shuttle.internal.instruction.SizeOperationInstruction
import shuttle.reference.BooleanReference
import shuttle.reference.ByteReference
import shuttle.reference.IntReference
import shuttle.reference.ByteArrayReference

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
