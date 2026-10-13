package shuttle.client.compiler.reference.capability

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.operation.Conversion
import shuttle.client.compiler.operation.convert
import shuttle.client.compiler.reference.PrimitiveType.Companion.byte
import shuttle.client.compiler.reference.PrimitiveType.Companion.short
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.capability.IntegerNarrowable

internal class IntegerNarrowableImpl(override val operand: Operand) :
    HasOperand,
    IntegerNarrowable {

    override fun ToByte(): ByteReference =
        byte(convert(Conversion.ToByte))

    override fun ToShort(): ShortReference =
        short(convert(Conversion.ToShort))
}