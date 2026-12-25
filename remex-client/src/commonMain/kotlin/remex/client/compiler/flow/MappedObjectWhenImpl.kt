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

import remex.adapter.Mapper
import remex.adapter.SealedObjectMapper
import remex.client.compiler.block.Block
import remex.client.compiler.block.ExpressionScopeImpl
import remex.client.compiler.reference.contains
import remex.client.compiler.reference.equalsOf
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.transfer
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.NullableSealedObjectWhenScope
import remex.client.dsl.flow.WhenBranch
import remex.client.dsl.literal.NullLiterals
import remex.client.dsl.mappedObjectIs
import remex.client.dsl.reference.Condition
import remex.reference.CollectionReference
import remex.reference.CompositeReference

/**
 * A when on a sealed hierarchy of objects a composite maps. The transfer of the subject, read once
 * before, is compared in order with what the composite maps each object of a branch to.
 */
internal class MappedObjectWhenImpl<R : Any, M : Any, P : Mapper<M, *>, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>,
    private val subject: CompositeReference<M, P>,
    private val objects: SealedObjectMapper<M>,
    private val literal: (M) -> CompositeReference<M, P>,
    private val absent: Condition?
) : GuardedWhenImpl<R, T>(block, around),
    NullableSealedObjectWhenScope<R, M, CompositeReference<M, P>, T>,
    ExhaustiveWhenInternal<R, T> {

    private val coverage = Coverage()

    override fun missing(): List<String> =
        coverage.missing(objects.names(), nullable = absent != null)

    override fun Is(first: M, vararg rest: M, body: @BlockDsl BlockScope<R>.() -> T) = writing {
        val positions = listOf(first, *rest).flatMap { objects.positions(it) }
        branch(positions, body)
    }

    override fun Is(first: M, vararg rest: M): WhenBranch<R, T> =
        guarded(listOf(first, *rest).map { mappedObjectIs(subject, objects, it, literal) })

    override fun Equals(
        first: M,
        vararg rest: M,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = writing {
        branch(listOf(first, *rest).map { objects.map(it) }, body)
    }

    override fun Equals(first: M, vararg rest: M): WhenBranch<R, T> =
        guarded(listOf(first, *rest).map(::equal))

    override fun In(
        first: CollectionReference<CompositeReference<M, P>>,
        vararg rest: CollectionReference<CompositeReference<M, P>>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = writing {
        tested(anyOf(listOf(first, *rest).map { it.impl.contains(subject) }), body)
    }

    override fun In(
        first: CollectionReference<CompositeReference<M, P>>,
        vararg rest: CollectionReference<CompositeReference<M, P>>
    ): WhenBranch<R, T> = guarded(listOf(first, *rest).map { it.impl.contains(subject) })

    override fun Is(value: NullLiterals, body: @BlockDsl BlockScope<R>.() -> T) = writing {
        coverage.absent = true
        tested(nullable(), body)
    }

    override fun Is(value: NullLiterals): WhenBranch<R, T> = guarded(nullable())

    private fun nullable(): Condition = checkNotNull(absent) { "The subject is never null" }

    private fun branch(positions: List<Int>, body: @BlockDsl BlockScope<R>.() -> T) {
        val _ = coverage.take(positions)

        tested(anyOf(positions.map { equal(objects.objects[it]) }), body)
    }

    private fun equal(value: M): Condition = equalsOf(subject.transfer, literal(value).transfer)
}
