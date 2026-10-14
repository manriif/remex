package shuttle.client.compiler.reference

import shuttle.client.compiler.block.Operand
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.PrimitiveReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReferenceInternal

internal class ByteArrayReferenceImpl(operand: Operand) :
    ByteArrayReference(),
    PrimitiveReferenceInternal<ByteArray, ByteArrayReference> by
    PrimitiveReferenceImpl(byteArray, operand) {

    override val Size: Int
        get() = byteArrayOf(0).size
}