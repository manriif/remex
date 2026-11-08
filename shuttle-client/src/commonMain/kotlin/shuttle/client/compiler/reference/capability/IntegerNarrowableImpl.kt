package shuttle.client.compiler.reference.capability

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.block.HasOperand
import shuttle.client.compiler.reference.operand.operation
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.capability.IntegerNarrowable
import shuttle.instruction.ByteConversionInstruction
import shuttle.instruction.ShortConversionInstruction
import shuttle.reference.ByteReference
import shuttle.reference.ShortReference

internal class IntegerNarrowableImpl(override val operand: Operand) :
    HasOperand,
    IntegerNarrowable {

    override fun ToByte(): ByteReference =
        BuiltinType.Byte(operation(ByteConversionInstruction))

    override fun ToShort(): ShortReference =
        BuiltinType.Short(operation(ShortConversionInstruction))
}