package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralScopeImpl
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.reference.PrimitiveType.Companion.int
import shuttle.client.compiler.reference.PrimitiveType.Companion.string
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.dsl.reference.ReferenceInternal.Companion.referenceImpl
import shuttle.client.dsl.reference.StringReference

internal class StringReferenceImpl(operand: Operand) :
    StringReference(),
    PrimitiveReferenceInternal<StringReference> by PrimitiveReferenceImpl(string, operand) {

    override val Length: IntReference
        get() = int(operation(Operation.Size))

    override fun Plus(other: StringReference): StringReference =
        string(operation(other.referenceImpl, Operation.Arithmetic.Add))

    override fun Plus(other: String): StringReference =
        Plus(LiteralScopeImpl.Literal(other))
}
