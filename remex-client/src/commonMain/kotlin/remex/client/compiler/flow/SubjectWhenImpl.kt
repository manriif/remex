/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.client.compiler.flow

import remex.client.compiler.block.Block
import remex.client.compiler.block.ExpressionScopeImpl
import remex.client.compiler.reference.BuiltinReferenceInternal.Companion.impl
import remex.client.compiler.reference.BuiltinType
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.contains
import remex.client.compiler.reference.equalsOf
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.operand.operation
import remex.client.compiler.reference.optional
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.NullableWhenScope
import remex.client.dsl.flow.RangeWhenScope
import remex.client.dsl.flow.ReferenceWhenScope
import remex.client.dsl.flow.SubjectWhenScope
import remex.client.dsl.flow.WhenBranch
import remex.client.dsl.literal.NullLiterals
import remex.client.dsl.reference.Condition
import remex.internal.instruction.GteComparisonOperationInstruction
import remex.internal.instruction.LteComparisonOperationInstruction
import remex.reference.BooleanReference
import remex.reference.CollectionReference
import remex.reference.ComparableReference
import remex.reference.Reference

/**
 * Each branch tests the subject, read once before, in order, like Kotlin's when.
 */
internal open class ReferenceWhenImpl<R : Any, V : Reference, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>,
    protected val subject: V
) : GuardedWhenImpl<R, T>(block, around),
    ReferenceWhenScope<R, V, T> {

    override fun Equals(
        first: V,
        vararg rest: V,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = writing {
        branch(listOf(first, *rest).map { equalsOf(subject, it) }, body)
    }

    override fun Equals(first: V, vararg rest: V): WhenBranch<R, T> =
        guarded(listOf(first, *rest).map { equalsOf(subject, it) })

    override fun In(
        first: CollectionReference<V>,
        vararg rest: CollectionReference<V>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = writing {
        branch(listOf(first, *rest).map { it.impl.contains(subject) }, body)
    }

    override fun In(
        first: CollectionReference<V>,
        vararg rest: CollectionReference<V>
    ): WhenBranch<R, T> = guarded(listOf(first, *rest).map { it.impl.contains(subject) })

    /**
     * A branch is taken when any of its conditions holds.
     */
    protected fun branch(
        conditions: List<BooleanReference>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) {
        tested(anyOf(conditions), body)
    }
}

/**
 * A subject with Kotlin values, turned into literals. Those may be all [known], like the two of a
 * Boolean or the entries of an enum. The branches that take them all as Kotlin values then cover
 * the subject, like Kotlin's when. A reference may hold any of them, so it takes none for sure.
 */
internal open class SubjectWhenImpl<R : Any, V : Reference, K, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>,
    subject: V,
    protected val literal: (K) -> V,
    private val known: List<K>? = null
) : SubjectWhenScope<R, V, K, T>,
    ReferenceWhenImpl<R, V, T>(block, around, subject) {

    private val taken = mutableSetOf<K>()

    override fun missing(): List<String>? = known?.filter { it !in taken }?.map { it.toString() }

    override fun Equals(
        first: K,
        vararg rest: K,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = writing {
        val values = listOf(first, *rest)

        branch(values.map { equalsOf(subject, literal(it)) }, body)
        taken += values
    }

    override fun Equals(first: K, vararg rest: K): WhenBranch<R, T> =
        guarded(listOf(first, *rest).map { equalsOf(subject, literal(it)) })
}

/**
 * A subject whose Kotlin values are all known, which gives its value once its branches take them
 * all.
 */
internal class KnownWhenImpl<R : Any, V : Reference, K, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>,
    subject: V,
    literal: (K) -> V,
    known: List<K>
) : SubjectWhenImpl<R, V, K, T>(block, around, subject, literal, known),
    ExhaustiveWhenInternal<R, T>

/**
 * A subject compared by order also takes ranges, within their bounds.
 */
internal open class RangeWhenImpl<R : Any, V : Reference, K : Comparable<K>, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>,
    subject: V,
    literal: (K) -> V,
    private val within: (value: V, first: V, last: V) -> BooleanReference,
    known: List<K>? = null
) : RangeWhenScope<R, V, K, T>,
    SubjectWhenImpl<R, V, K, T>(block, around, subject, literal, known) {

    override fun In(
        first: ClosedRange<K>,
        vararg rest: ClosedRange<K>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = writing {
        val ranges = listOf(first, *rest)
        branch(ranges.map { holds(it) }, body)
    }

    override fun In(first: ClosedRange<K>, vararg rest: ClosedRange<K>): WhenBranch<R, T> =
        guarded(listOf(first, *rest).map { holds(it) })

    private fun holds(range: ClosedRange<K>): Condition =
        within(subject, literal(range.start), literal(range.endInclusive))
}

/**
 * A subject with an order whose Kotlin values are all known, like an enum that a composite maps.
 * A range takes none of them for sure, like in Kotlin.
 */
internal class KnownRangeWhenImpl<R : Any, V : Reference, K : Comparable<K>, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>,
    subject: V,
    literal: (K) -> V,
    within: (value: V, first: V, last: V) -> BooleanReference,
    known: List<K>
) : RangeWhenImpl<R, V, K, T>(block, around, subject, literal, within, known),
    ExhaustiveWhenInternal<R, T>

/**
 * A builtin subject that may be null. A range tests a null subject as outside of it, so its bounds
 * are never compared with null.
 */
internal class NullableWhenImpl<R : Any, V : ComparableReference<V>, K : Comparable<K>, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>,
    subject: V
) : NullableWhenScope<R, V, K, T>,
    RangeWhenImpl<R, V, K, T>(
        block = block,
        around = around,
        subject = subject,
        literal = { literalOf(subject, it) },
        within = { value, first, last ->
            value.optional.IsNotNull().impl.And(within(value, first, last))
        }
    ) {

    override fun Equals(value: NullLiterals, body: @BlockDsl BlockScope<R>.() -> T) = writing {
        tested(subject.optional.IsNull(), body)
    }

    override fun Equals(value: NullLiterals): WhenBranch<R, T> =
        guarded(subject.optional.IsNull())
}

///////////////////////////////////////////////////////////////////////////
// Utilities
///////////////////////////////////////////////////////////////////////////

// The literal of a Kotlin value of the type of the subject, like Literal(1) for an Int subject.
@Suppress("UNCHECKED_CAST")
private fun <V : ComparableReference<V>, K : Comparable<K>> literalOf(subject: V, value: K): V =
    (subject.impl.type as BuiltinType<K, V>).literal(value)

// Within the bounds like Kotlin's in a..b, compared the way the server orders builtins.
private fun <V : ComparableReference<V>> within(value: V, first: V, last: V): BooleanReference {
    val subject = value.referenceImpl
    val afterFirst = subject.operation(first, GteComparisonOperationInstruction)
    val beforeLast = subject.operation(last, LteComparisonOperationInstruction)

    return BuiltinType.Boolean(afterFirst).impl.And(BuiltinType.Boolean(beforeLast))
}

