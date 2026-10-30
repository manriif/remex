package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.instruction.GetOperationInstruction
import shuttle.instruction.SizeOperationInstruction

internal class ByteArrayReferenceImpl(operand: Operand) :
    ByteArrayReference(),
    BuiltinReferenceInternal<ByteArrayReference> by BuiltinReferenceImpl(
        BuiltinType.ByteArray,
        operand
    ) {

    override val Size: IntReference
        get() = BuiltinType.Int(operation(SizeOperationInstruction))

    override fun Get(index: IntReference): ByteReference =
        BuiltinType.Byte(operation(index.referenceImpl, GetOperationInstruction))

    override fun Get(index: Int): ByteReference = Get(LiteralScopeImpl.Literal(index))

    override fun IsEmpty(): BooleanReference =
        Size.Equals(LiteralScopeImpl.Literal(0))

    override fun IsNotEmpty(): BooleanReference =
        Size.NotEquals(LiteralScopeImpl.Literal(0))
}