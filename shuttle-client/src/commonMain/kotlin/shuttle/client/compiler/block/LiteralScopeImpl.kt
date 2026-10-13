package shuttle.client.compiler.block

import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.dsl.LiteralScope
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.instruction.BooleanLiteralInstruction
import shuttle.instruction.ByteLiteralInstruction
import shuttle.instruction.CharLiteralInstruction
import shuttle.instruction.DoubleLiteralInstruction
import shuttle.instruction.FloatLiteralInstruction
import shuttle.instruction.IntLiteralInstruction
import shuttle.instruction.LongLiteralInstruction
import shuttle.instruction.ShortLiteralInstruction

internal object LiteralScopeImpl : LiteralScope {

    override fun Literal(value: Boolean): BooleanReference =
        PrimitiveType.boolean(BooleanLiteralInstruction(value).toOperand())

    override fun Literal(value: Byte): ByteReference =
        PrimitiveType.byte(ByteLiteralInstruction(value).toOperand())

    override fun Literal(value: Short): ShortReference =
        PrimitiveType.short(ShortLiteralInstruction(value).toOperand())

    override fun Literal(value: Int): IntReference =
        PrimitiveType.int(IntLiteralInstruction(value).toOperand())

    override fun Literal(value: Long): LongReference =
        PrimitiveType.long(LongLiteralInstruction(value).toOperand())

    override fun Literal(value: Float): FloatReference =
        PrimitiveType.float(FloatLiteralInstruction(value).toOperand())

    override fun Literal(value: Double): DoubleReference =
        PrimitiveType.double(DoubleLiteralInstruction(value).toOperand())

    override fun Literal(value: Char): CharReference =
        PrimitiveType.char(CharLiteralInstruction(value).toOperand())
}