package shuttle.client.compiler.reference

import shuttle.client.dsl.reference.referenceToString
import shuttle.client.dsl.reference.resolved
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.instruction.GetOperationInstruction
import shuttle.instruction.SizeOperationInstruction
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

    override fun toString(): String = referenceToString()
}

internal val ByteArrayReference.impl: ByteArrayReferenceImpl
    get() = resolved()
