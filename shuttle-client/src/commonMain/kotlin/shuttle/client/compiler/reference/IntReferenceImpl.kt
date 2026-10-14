package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Conversion
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.convert
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.reference.PrimitiveType.Companion.char
import shuttle.client.compiler.reference.PrimitiveType.Companion.int
import shuttle.client.compiler.reference.capability.IntPromotingImpl
import shuttle.client.compiler.reference.capability.IntRangeableImpl
import shuttle.client.compiler.reference.capability.NumberOperationsImpl
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal
import shuttle.client.dsl.reference.capability.IntPromoting
import shuttle.client.dsl.reference.capability.IntRangeable
import shuttle.client.dsl.reference.capability.NumberOperations

internal class IntReferenceImpl(operand: Operand) :
    IntReference(),
    PrimitiveReferenceInternal<Int, IntReference> by PrimitiveReferenceImpl(int, operand),
    NumberOperations<IntReference> by NumberOperationsImpl(int, operand),
    IntPromoting by IntPromotingImpl(operand),
    IntRangeable by IntRangeableImpl(operand) {

    override fun And(other: IntReference): IntReference =
        int(operation(other, Operation.Bitwise.And))

    override fun Or(other: IntReference): IntReference =
        int(operation(other, Operation.Bitwise.Or))

    override fun Xor(other: IntReference): IntReference =
        int(operation(other, Operation.Bitwise.Xor))

    override fun Inv(): IntReference =
        int(operation(Operation.Bitwise.Not))

    override fun Shl(bitCount: IntReference): IntReference =
        int(operation(bitCount, Operation.Bitwise.Shl))

    override fun Shr(bitCount: IntReference): IntReference =
        int(operation(bitCount, Operation.Bitwise.Shr))

    override fun Ushr(bitCount: IntReference): IntReference =
        int(operation(bitCount, Operation.Bitwise.Ushr))

    override fun ToChar(): CharReference =
        char(convert(Conversion.ToChar))
}
