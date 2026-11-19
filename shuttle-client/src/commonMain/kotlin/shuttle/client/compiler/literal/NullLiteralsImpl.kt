package shuttle.client.compiler.literal

import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.dsl.literal.NullLiterals
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.internal.instruction.NullLiteralInstruction
import shuttle.reference.OptionalReference
import shuttle.reference.BuiltinReference

// Null itself has no shape. Exports write it as null leaves, layouts shape it like its field.
internal object NullLiteralsImpl : NullLiterals {

    fun <P : BuiltinReference<P>> of(type: BuiltinType<*, P>): OptionalReference<P> =
        OptionalReferenceImpl.of(type, NullLiteralInstruction.toOperand())
}
