package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.operation.Operation
import shuttle.client.compiler.operation.operation
import shuttle.client.compiler.reference.PrimitiveType.Companion.int
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal

internal class ByteArrayReferenceImpl(operand: Operand) :
    ByteArrayReference(),
    PrimitiveReferenceInternal<ByteArray, ByteArrayReference> by
    PrimitiveReferenceImpl(byteArray, operand) {

    override val Size: IntReference
        get() = int(operation(Operation.Size))
}
