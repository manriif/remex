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
package remex.client.compiler.block

import remex.client.compiler.Label
import remex.client.compiler.flow.ExpressionInternal.Companion.impl
import remex.client.compiler.flow.IfImpl
import remex.client.compiler.reference.FaultReferenceImpl
import remex.client.compiler.reference.Leaf
import remex.client.compiler.reference.OptionalReferenceImpl
import remex.client.compiler.reference.OptionalReferenceInternal
import remex.client.compiler.reference.ReferenceBuilder
import remex.client.compiler.reference.ReferenceInternal.Companion.referenceImpl
import remex.client.compiler.reference.impl
import remex.client.compiler.reference.leavesOf
import remex.client.compiler.reference.mapLeaves
import remex.client.compiler.reference.operand.CreateThrowableOperand
import remex.client.compiler.reference.operand.LocalsSource
import remex.client.compiler.reference.optional
import remex.client.compiler.reference.optionalOf
import remex.client.compiler.reference.presentOf
import remex.client.compiler.reference.shaped
import remex.client.compiler.variable.LocalVariable
import remex.client.dsl.BlockScope
import remex.client.dsl.Expression
import remex.client.dsl.ServiceLambda
import remex.client.dsl.literal.NullLiterals
import remex.client.dsl.reference.FaultReference
import remex.client.dsl.reference.ThrowableReference
import remex.client.fault.CatchableImpl.Companion.impl
import remex.client.fault.ConcreteCatchable
import remex.client.invocable.Invocable
import remex.client.invocable.InvocableFunction
import remex.client.invocable.InvocableImpl
import remex.client.invocable.InvocableImpl.Companion.impl
import remex.client.invocable.InvocableProgram
import remex.internal.instruction.DropStackInstruction
import remex.internal.instruction.NullLiteralInstruction
import remex.internal.instruction.RequireNotNullRuntimeInstruction
import remex.reference.BooleanReference
import remex.reference.OptionalReference
import remex.reference.Reference
import remex.utils.closeable.UnsafeCloseableScope

/**
 * The scope of an expression of a program, which writes the calls it makes in its block. Every
 * scope of a program extends it, the scopes of the branches of a When included, so each member is
 * implemented once, and inherited rather than delegated.
 */
internal open class ExpressionScopeImpl<R : Any>(
    final override val scopeBlock: Block<R>,
    val scopeInterceptor: ReturnInterceptor<R>,
    val scopeReturnLabel: Label,
    final override val currentBlock: CurrentBlock
) : ScopeContext<R>,
    UnsafeCloseableScope() {

    /**
     * A scope writing in [block], a child of the block of [around], whose returns it keeps.
     */
    constructor(block: Block<R>, around: ExpressionScopeImpl<R>) : this(
        scopeBlock = block,
        scopeInterceptor = around.scopeInterceptor,
        scopeReturnLabel = around.scopeReturnLabel,
        currentBlock = around.currentBlock
    )

    override fun checkOpen() = ensureNotClosed()

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    protected fun <In, Im, E : Any> invoke(
        invocable: InvocableImpl<In, Im, E, *>,
        import: Im,
        lambdas: List<ServiceLambda?> = emptyList()
    ): E = notClosed {
        val exports = mutableListOf<LocalVariable<*>>()
        val interceptor = ExportInterceptor<E>(invocable.outputAdapter, exports)
        val source = LocalsSource(scopeBlock.variables, exports)
        val export = ReferenceBuilder(source).build<E>(invocable.outputAdapter)

        val returnLabel = scopeBlock.label("${invocable.name}_return")
        val block = scopeBlock.child(invocable.name, interceptor, returnLabel)

        when (invocable) {
            is InvocableFunction -> invocable.expandInPlace(block, import, exports, lambdas)

            is InvocableProgram<*, *, *, *, *> -> {
                check(lambdas.isEmpty()) { "A program takes no lambda" }
                invocable.expandInPlace(block, import, exports)
            }
        }

        returnLabel.place()
        return export
    }

    override fun <I, E : Reference> Invocable<*, I, E, *>.invoke(import: I): E =
        invoke(impl, import)

    override fun <E : Reference> Invocable<Unit, Unit, E, *>.invoke(): E = invoke(impl, Unit)

    override fun <I, E : Reference> Invocable<*, I, E, *>.invoke(
        import: I,
        lambdas: List<ServiceLambda?>
    ): E = invoke(impl, import, lambdas)

    ///////////////////////////////////////////////////////////////////////////
    // Throwable
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> ConcreteCatchable<*, T>.invoke(
        data: T,
        cause: ThrowableReference?
    ): FaultReference<T> = notClosed {
        val operand = CreateThrowableOperand(impl, data, cause?.referenceImpl?.operand)
        FaultReferenceImpl(operand, impl, data)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> Optional(value: T): OptionalReference<T> = notClosed {
        OptionalReferenceImpl.present(value)
    }

    override fun <T, M> OptionalReference<T>.Let(
        transform: BlockScope<R>.(T) -> M
    ): OptionalReference<M> = notClosed {
        // Like Kotlin's null?.let, the transform never runs on Null.
        if (this is NullLiterals) {
            return@notClosed Null
        }

        val optional = optionalOf(this)

        lazily({ transform(optional.value) }, { presentOf(optional.operand, it) }) {
            val nullable = optional.checkedOnce("let")
            val test = nullable.IsNotNull()
            var present: OptionalReferenceImpl<M>? = null

            val flow = IfImpl<R, OptionalReference<M>>(scopeBlock.child("if"), test) {
                OptionalReferenceImpl.present(transform(nullable.value)).also { present = it }
            }

            // A transform that never gives a value, like one that returns, gives null.
            val shape = present ?: return@lazily Null
            flow.Else { shape.shaped(Null) }.held("let")
        }
    }

    // Like Kotlin's null!!, which always throws a NullPointerException, so nothing runs after it.
    override fun <T> OptionalReference<T>.OrThrow(): T = notClosed {
        if (this !is NullLiterals) {
            return@notClosed optional.OrThrow()
        }

        scopeBlock.addInstruction(NullLiteralInstruction)
        scopeBlock.addInstruction(RequireNotNullRuntimeInstruction)
        scopeBlock.addInstruction(DropStackInstruction)

        throw UnreachableBlockInterruption(scopeBlock.frame)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Lazy arguments
    ///////////////////////////////////////////////////////////////////////////

    override fun BooleanReference.And(
        other: BlockScope<R>.() -> BooleanReference
    ): BooleanReference = notClosed {
        lazily(other, { impl.And(it) }) {
            IfImpl(scopeBlock.child("if"), this) { other() }.Else { Literal(false) }.held("and")
        }
    }

    override fun BooleanReference.Or(
        other: BlockScope<R>.() -> BooleanReference
    ): BooleanReference = notClosed {
        lazily(other, { impl.Or(it) }) {
            IfImpl(scopeBlock.child("if"), this) { Literal(true) }.Else { other() }.held("or")
        }
    }

    override fun <T> OptionalReference<T>.OrElse(fallback: BlockScope<R>.() -> T): T = notClosed {
        // Like Kotlin's null ?: x, the fallback of Null always runs.
        if (this is NullLiterals) {
            return@notClosed InBlock(fallback)
        }

        lazily(fallback, { optional.OrElse(it) }) {
            val nullable = optionalOf(this).checkedOnce("or_else")

            IfImpl(scopeBlock.child("if"), nullable.IsNotNull()) {
                nullable.value
            }.Else {
                fallback()
            }.held("or_else")
        }
    }

    override fun <T : OptionalReference<T>> OptionalReference<T>.OrElseOptional(
        fallback: BlockScope<R>.() -> OptionalReference<T>
    ): OptionalReference<T> = notClosed {
        if (this is NullLiterals) {
            return@notClosed InBlock(fallback)
        }

        lazily(fallback, { optional.OrElse(it) }) {
            val nullable = optionalOf(this).checkedOnce("or_else")

            IfImpl(scopeBlock.child("if"), nullable.IsNotNull()) {
                nullable
            }.Else {
                nullable.shaped(fallback())
            }.held("or_else")
        }
    }

    // An argument that Kotlin runs lazily, like the right side of &&, stays an expression while it
    // writes nothing. One that writes, like a call, runs again in a flow that tests it first, like
    // Kotlin, and its value is held in locals.
    private fun <A, V> lazily(
        argument: BlockScope<R>.() -> A,
        pure: (A) -> V,
        written: () -> V
    ): V {
        val value = scopeBlock.probe(argument) ?: return written()
        return pure(value)
    }

    // A value that is its own check is read once, like Kotlin's ?: operator, since a flow reads it
    // to test it and then to give it.
    private fun <T> OptionalReferenceInternal<T>.checkedOnce(name: String) =
        if (checksItself) once(name) else this

    ///////////////////////////////////////////////////////////////////////////
    // Blocks
    ///////////////////////////////////////////////////////////////////////////

    // The statements of the block are written in place, and an interruption, like a Return,
    // reaches the scope around, like one of the statement the block stands in.
    override fun <T> InBlock(body: BlockScope<R>.() -> T): T = notClosed {
        BlockScopeImpl(scopeBlock, scopeInterceptor, scopeReturnLabel, currentBlock).use(body)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Values
    ///////////////////////////////////////////////////////////////////////////

    // The value of a flow, held in temporary locals, like the result of a lazy argument.
    private fun <T> Expression<T>.held(name: String): T = store(
        local = { scopeBlock.variables.createLocal(name, it.valueType, temporary = true) },
        initialize = { variable, block ->
            variable.store(block)
        }
    ).second

    // Every branch stores its leaves into the locals the first branch creates, in the shape all
    // the branches share, like Kotlin types if (c) x else null as nullable.
    protected fun <T> Expression<T>.store(
        local: (Leaf) -> LocalVariable<*>,
        initialize: (LocalVariable<*>, Block<*>) -> Unit
    ): Pair<List<LocalVariable<*>>, T> {
        val expression = impl
        val values = BranchValues(expression.values)
        var variables: List<LocalVariable<*>>? = null

        expression.handleBranches { contextBlock, given ->
            val leaves = values.leaves(given)
            val locals = variables ?: leaves.map(local).also { variables = it }

            check(leaves.size == locals.size) {
                "Every branch must yield a value of the same shape"
            }

            leaves.zip(locals).forEach { [leaf, variable] ->
                leaf.operand.emit(contextBlock)
                initialize(variable, contextBlock)
            }
        }

        val locals = checkNotNull(variables) {
            "Expression never yields a value: every branch returns, aborts or throws"
        }

        @Suppress("UNCHECKED_CAST")
        return locals to values.read(locals) as T
    }

    // The same value, its leaves read from the variables in order.
    protected fun <T> T.readFrom(variables: List<LocalVariable<*>>): T {
        val remaining = variables.iterator()
        return mapLeaves { remaining.next() }
    }

    // A value read once into locals, like the subject of a when, so each use sees the same value.
    protected fun <V> V.once(name: String = "when_subject"): V {
        val variables = leavesOf(this).map { leaf ->
            val variable = scopeBlock.variables.createLocal(name, leaf.valueType)

            leaf.operand.emit(scopeBlock)
            variable.store(scopeBlock)

            variable
        }

        return readFrom(variables)
    }
}
