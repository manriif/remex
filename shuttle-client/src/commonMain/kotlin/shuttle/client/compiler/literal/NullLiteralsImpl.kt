package shuttle.client.compiler.literal

import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.instruction.NullLiteralInstruction

// Null itself has no shape. Exports write it as null leaves, layouts shape it like its field.
internal object NullLiteralsImpl : NullLiterals {

    fun <P : BuiltinReference<P>> of(type: BuiltinType<*, P>): OptionalReference<P> =
        OptionalReferenceImpl.of(type, NullLiteralInstruction.toOperand())
}
