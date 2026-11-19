package shuttle.client.compiler.flow

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.reference.impl
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.BlockScope
import shuttle.client.dsl.flow.EnumWhenScope
import shuttle.client.dsl.reference.ordinal
import shuttle.internal.instruction.SwitchJumpInstruction
import shuttle.reference.CollectionReference
import shuttle.reference.EnumReference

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
