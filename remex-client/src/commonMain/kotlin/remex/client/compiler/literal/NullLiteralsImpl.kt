package remex.client.compiler.literal

import remex.client.compiler.block.InstructionOperand.Companion.toOperand
import remex.client.compiler.reference.BuiltinType
import remex.client.dsl.literal.NullLiterals
import remex.client.compiler.reference.OptionalReferenceImpl
import remex.internal.instruction.NullLiteralInstruction
import remex.reference.OptionalReference
import remex.reference.BuiltinReference

// Null itself has no shape. Exports write it as null leaves, layouts shape it like its field.
internal object NullLiteralsImpl : NullLiterals {

    fun <P : BuiltinReference<P>> of(type: BuiltinType<*, P>): OptionalReference<P> =
        OptionalReferenceImpl.of(type, NullLiteralInstruction.toOperand())
}
