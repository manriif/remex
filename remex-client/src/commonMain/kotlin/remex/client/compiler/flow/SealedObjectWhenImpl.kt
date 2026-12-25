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

import remex.adapter.SealedObjectMapper
import remex.client.compiler.block.Block
import remex.client.compiler.block.ExpressionScopeImpl
import remex.client.compiler.reference.impl
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.NullableSealedObjectWhenScope
import remex.client.dsl.flow.WhenBranch
import remex.client.dsl.literal.NullLiterals
import remex.client.dsl.position
import remex.client.dsl.reference.Condition
import remex.client.dsl.sealedObjectEquals
import remex.client.dsl.sealedObjectIs
import remex.internal.instruction.SwitchJumpInstruction
import remex.reference.CollectionReference
import remex.reference.SealedObjectReference

/**
 * A when on the position of the object.
 */
internal class SealedObjectWhenImpl<R : Any, M : Any, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>,
    override val subject: SealedObjectReference<M>,
    private val objects: SealedObjectMapper<M>,
    override val absent: Condition?
) : SwitchWhenImpl<R, SealedObjectReference<M>, T>(block, around),
    NullableSealedObjectWhenScope<R, M, SealedObjectReference<M>, T> {

    override val positions: Map<Int, String>
        get() = objects.names()

    override fun emitSwitched() = subject.position.impl.operand.emit(scopeBlock)

    override fun switch(first: Int, targets: List<Short>, default: Short) =
        SwitchJumpInstruction(first, targets, default)

    override fun Is(first: M, vararg rest: M, body: @BlockDsl BlockScope<R>.() -> T) = writing {
        branch(listOf(first, *rest).flatMap { objects.positions(it) }, body)
    }

    override fun Is(first: M, vararg rest: M): WhenBranch<R, T> =
        guarded(listOf(first, *rest).map { sealedObjectIs(subject, objects, it) })

    override fun Equals(
        first: M,
        vararg rest: M,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = writing {
        branch(listOf(first, *rest).map { objects.map(it) }, body)
    }

    override fun Equals(first: M, vararg rest: M): WhenBranch<R, T> =
        guarded(listOf(first, *rest).map { sealedObjectEquals(subject, objects, it) })

    override fun In(
        first: CollectionReference<SealedObjectReference<M>>,
        vararg rest: CollectionReference<SealedObjectReference<M>>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = writing { branchIn(listOf(first, *rest), body) }

    override fun In(
        first: CollectionReference<SealedObjectReference<M>>,
        vararg rest: CollectionReference<SealedObjectReference<M>>
    ): WhenBranch<R, T> = guardedIn(listOf(first, *rest))

    override fun Is(value: NullLiterals, body: @BlockDsl BlockScope<R>.() -> T) = writing {
        branchAbsent(body)
    }

    override fun Is(value: NullLiterals): WhenBranch<R, T> = guardedAbsent()
}

/**
 * The objects of the hierarchy by their positions, each named like its Kotlin text.
 */
internal fun SealedObjectMapper<*>.names(): Map<Int, String> =
    objects.withIndex().associate { [index, value] -> index to value.toString() }
