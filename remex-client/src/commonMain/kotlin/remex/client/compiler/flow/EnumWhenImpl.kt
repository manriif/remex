package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.compiler.block.ExpressionScopeImpl
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.ordinal
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.enumLiteral
import remex.client.dsl.flow.NullableEnumWhenScope
import remex.client.dsl.flow.WhenBranch
import remex.client.dsl.literal.NullLiterals
import remex.client.dsl.reference.Condition
import remex.internal.instruction.SwitchJumpInstruction
import remex.reference.CollectionReference
import remex.reference.EnumReference

/**
 * A when on the position of the entry.
 */
internal class EnumWhenImpl<R : Any, E : Enum<E>, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>,
    override val subject: EnumReference<E>,
    override val absent: Condition?
) : SwitchWhenImpl<R, EnumReference<E>, T>(block, around),
    NullableEnumWhenScope<R, E, T> {

    override val positions: Map<Int, String>
        get() = subject.impl.entries.withIndex().associate { [index, value] -> index to value }

    override fun emitSwitched() = subject.ordinal.impl.operand.emit(scopeBlock)

    override fun switch(first: Int, targets: List<Short>, default: Short) =
        SwitchJumpInstruction(first, targets, default)

    override fun Is(first: E, vararg rest: E, body: @BlockDsl BlockScope<R>.() -> T) = writing {
        branch(listOf(first, *rest).map { it.ordinal }, body)
    }

    override fun Is(first: E, vararg rest: E): WhenBranch<R, T> =
        guarded(listOf(first, *rest).map { subject.impl.Equals(enumLiteral(it)) })

    override fun In(
        first: CollectionReference<EnumReference<E>>,
        vararg rest: CollectionReference<EnumReference<E>>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = writing { branchIn(listOf(first, *rest), body) }

    override fun In(
        first: CollectionReference<EnumReference<E>>,
        vararg rest: CollectionReference<EnumReference<E>>
    ): WhenBranch<R, T> = guardedIn(listOf(first, *rest))

    override fun Is(value: NullLiterals, body: @BlockDsl BlockScope<R>.() -> T) = writing {
        branchAbsent(body)
    }

    override fun Is(value: NullLiterals): WhenBranch<R, T> = guardedAbsent()
}
