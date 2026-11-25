package remex.client.compiler.reference.capability

import remex.client.compiler.block.Operand
import remex.client.compiler.block.HasOperand
import remex.client.compiler.reference.operand.operation
import remex.client.compiler.reference.BuiltinType
import remex.internal.instruction.ByteConversionInstruction
import remex.internal.instruction.ShortConversionInstruction
import remex.reference.ByteReference
import remex.reference.ShortReference

internal class IntegerNarrowableImpl(override val operand: Operand) :
    HasOperand,
    IntegerNarrowable {

    override fun ToByte(): ByteReference =
        BuiltinType.Byte(operation(ByteConversionInstruction))

    override fun ToShort(): ShortReference =
        BuiltinType.Short(operation(ShortConversionInstruction))
}