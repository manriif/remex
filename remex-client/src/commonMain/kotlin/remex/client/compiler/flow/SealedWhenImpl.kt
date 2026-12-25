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

import remex.adapter.SealedCaseType
import remex.adapter.SealedType
import remex.client.compiler.block.Block
import remex.client.compiler.block.ExpressionScopeImpl
import remex.client.compiler.reference.SealedReferenceImpl
import remex.client.compiler.reference.isNull
import remex.client.compiler.reference.isOf
import remex.client.compiler.reference.operand.ElementHandle
import remex.client.compiler.reference.sealed
import remex.client.compiler.reference.twinOf
import remex.client.dsl.BlockDsl
import remex.client.dsl.BlockScope
import remex.client.dsl.flow.NullableSealedWhenScope
import remex.client.dsl.flow.WhenBranch
import remex.client.dsl.flow.WhenCaseBranch
import remex.client.dsl.literal.NullLiterals
import remex.client.dsl.reference.Condition
import remex.internal.instruction.SwitchSealedInstruction
import remex.internal.value.ValueType
import remex.reference.CollectionReference
import remex.reference.SealedReference

/**
 * Like Kotlin's when on a sealed value: a when on its case, read once into a local. Null, and a
 * case no branch takes, go past the branches.
 */
internal class SealedWhenImpl<R : Any, M : Any, T>(
    block: Block<R>,
    around: ExpressionScopeImpl<R>,
    value: SealedReference<M?>
) : SwitchWhenImpl<R, SealedReference<M>, T>(block, around),
    NullableSealedWhenScope<R, M, T> {

    private val local = block.variables.createLocal("when", sealedType, temporary = true)
    private val element = ElementHandle(local::emit)
    private val read = value.sealed()

    override val subject: SealedReference<M> =
        SealedReferenceImpl(local::emit, nullable = false, read.type)

    override val absent: Condition? = subject.takeIf { read.nullable }?.isNull()

    // The cases the value may hold, which are those of its type unless it was narrowed.
    override val positions: Map<Int, String>
        get() = read.type.cases.associate { case ->
            case.index.toInt() to (case.type.simpleName ?: "case ${case.index}")
        }

    init {
        read.operand.emit(block)
        local.store(block)
    }

    override fun emitSwitched() = local.emit(scopeBlock)

    override fun switch(first: Int, targets: List<Short>, default: Short) =
        SwitchSealedInstruction(first.toShort(), targets, default)

    override fun <C : M, V> Is(
        case: SealedCaseType<C, V>,
        body: @BlockDsl BlockScope<R>.(value: V) -> T
    ) = writing {
        val twin = twin(case)
        branch(case.positions) { body(twin) }
    }

    override fun <C : M, V> Is(case: SealedCaseType<C, V>): WhenCaseBranch<R, V, T> =
        guarded(subject.isOf(case), twin(case))

    override fun <S : M> In(
        type: SealedType<S>,
        body: @BlockDsl BlockScope<R>.(value: SealedReference<S>) -> T
    ) = writing {
        val value = narrowed(type)
        branch(type.positions) { body(value) }
    }

    override fun <S : M> In(type: SealedType<S>): WhenCaseBranch<R, SealedReference<S>, T> =
        guarded(subject.isOf(type), narrowed(type))

    override fun In(
        first: CollectionReference<SealedReference<M>>,
        vararg rest: CollectionReference<SealedReference<M>>,
        body: @BlockDsl BlockScope<R>.() -> T
    ) = writing { branchIn(listOf(first, *rest), body) }

    override fun In(
        first: CollectionReference<SealedReference<M>>,
        vararg rest: CollectionReference<SealedReference<M>>
    ): WhenBranch<R, T> = guardedIn(listOf(first, *rest))

    override fun Is(value: NullLiterals, body: @BlockDsl BlockScope<R>.() -> T) = writing {
        branchAbsent(body)
    }

    override fun Is(value: NullLiterals): WhenBranch<R, T> = guardedAbsent()

    // The fields of the case, read from the value once a branch knows its case.
    @Suppress("UNCHECKED_CAST")
    private fun <V> twin(case: SealedCaseType<*, V>): V =
        twinOf(case.cases.single().adapter, element) as V

    private fun <S> narrowed(type: SealedType<S>): SealedReference<S> =
        SealedReferenceImpl(local::emit, nullable = false, type)

    private val SealedType<*>.positions: List<Int>
        get() = cases.map { it.index.toInt() }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    private companion object {

        val sealedType = ValueType.nullable(ValueType.OfSealed)
    }
}
