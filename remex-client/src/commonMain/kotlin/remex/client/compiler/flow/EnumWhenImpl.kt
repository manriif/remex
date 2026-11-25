package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.compiler.reference.impl
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.EnumWhenScope
import remex.client.dsl.reference.ordinal
import remex.internal.instruction.SwitchJumpInstruction
import remex.reference.CollectionReference
import remex.reference.EnumReference

// A when on the position of the entry.
internal class EnumWhenImpl<R, E : Enum<E>, T>(
    block: Block<R>,
    override val subject: EnumReference<E>
) : EnumWhenScope<R, E, T>,
    SwitchWhenImpl<R, EnumReference<E>, T>(block) {

    override fun emitSwitched() = subject.ordinal.impl.operand.emit(block)

    override fun switch(first: Int, targets: List<Short>, default: Short) =
        SwitchJumpInstruction(first, targets, default)

    override fun Is(first: E, vararg rest: E, body: @BlockDsl BlockScope<R>.() -> T) = notClosed {
        branch(listOf(first, *rest).map { it.ordinal }, body)
    }

    override fun In(
        first: CollectionReference<EnumReference<E>>,
        vararg rest: CollectionReference<EnumReference<E>>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = notClosed { branchIn(listOf(first, *rest), body) }
}
