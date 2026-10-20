package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.reference.BuiltinType.Companion.byte
import shuttle.client.compiler.reference.BuiltinType.Companion.int
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.BuiltinReferenceInternal
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl

internal class ByteArrayReferenceImpl(operand: Operand) :
    ByteArrayReference(),
    BuiltinReferenceInternal<ByteArrayReference> by BuiltinReferenceImpl(byteArray, operand) {

    override val Size: IntReference
        get() = int(operation(Operation.Size))

    override fun Get(index: IntReference): ByteReference =
        byte(operation(index.referenceImpl, Operation.Get))

    override fun Get(index: Int): ByteReference = Get(LiteralScopeImpl.Literal(index))

    override fun IsEmpty(): BooleanReference =
        Size.Equals(LiteralScopeImpl.Literal(0))

    override fun IsNotEmpty(): BooleanReference =
        Size.NotEquals(LiteralScopeImpl.Literal(0))
}