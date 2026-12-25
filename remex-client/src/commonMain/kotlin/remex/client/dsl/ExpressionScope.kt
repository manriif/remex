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
@file:Suppress("FunctionName", "DeprecatedCallableAddReplaceWith")

package remex.client.dsl

import remex.adapter.Mapper
import remex.adapter.Twin
import remex.annotation.RemexGeneratedApi
import remex.client.compiler.reference.NON_NULL_MESSAGE
import remex.client.dsl.literal.LiteralScope
import remex.client.dsl.reference.FaultReference
import remex.client.dsl.reference.ThrowableReference
import remex.client.fault.ConcreteCatchable
import remex.client.invocable.Invocable
import remex.reference.BooleanReference
import remex.reference.BuiltinReference
import remex.reference.CompositeReference
import remex.reference.FlowCollectorReference
import remex.reference.FlowReference
import remex.reference.HandleReference
import remex.reference.OptionalReference
import remex.reference.Reference
import remex.reference.ResourceReference

/**
 * The scope of an expression of a program: the literals and the operations of [LiteralScope], and
 * the calls that give a value, like the functions of services and the programs.
 *
 * The branches of a `When` are written with it, so a condition may call a function, which runs
 * only when the program tests its branch. A statement, like a variable held with `by`, a `Return`
 * or an `If`, needs a [BlockScope], which extends this scope. The compiler plugin reports a program
 * value set in this scope, since an assignment is a statement too.
 *
 * ```kotlin
 * val label by When {
 *     (Exists(id)) { Literal("known") }
 * }.Else {
 *     Literal("unknown")
 * }
 * ```
 *
 * A helper that only gives a value can take this scope, so that a condition can call it too.
 *
 * @param Return the type that `Return` gives back in the blocks that this scope opens, like the
 * transform of a `Let`
 */
@BlockDsl
public interface ExpressionScope<Return> : LiteralScope {

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Calls this program or service function from inside the program, with [import] as its input,
     * and gives its output.
     *
     * A program called this way runs in place, within the same round trip.
     *
     * ```kotlin
     * val report by client.programs.creating(String.adapter, Int.adapter) { query ->
     *     purge(query) + count(query)
     * }
     * ```
     */
    public operator fun <I, E : Reference> Invocable<*, I, E, *>.invoke(import: I): E

    /**
     * Calls this program or service function without input from inside the program, and gives its
     * output. A program called this way runs in place, within the same round trip.
     */
    public operator fun <E : Reference> Invocable<Unit, Unit, E, *>.invoke(): E

    /**
     * Calls this service function with [import] and the [lambdas] that the server calls while it
     * runs, a null one standing for a nullable lambda that the program leaves out. The generated
     * function of the service calls it.
     */
    @RemexGeneratedApi
    public operator fun <I, E : Reference> Invocable<*, I, E, *>.invoke(
        import: I,
        lambdas: List<ServiceLambda?>
    ): E

    ///////////////////////////////////////////////////////////////////////////
    // Throwable
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates a fault of this catchable from its [data] and an optional [cause], ready for
     * `Throw`. The generated constructor of each fault, like `IllegalStateException(message)`,
     * calls it.
     */
    @RemexGeneratedApi
    public operator fun <T> ConcreteCatchable<*, T>.invoke(
        data: T,
        cause: ThrowableReference? = null
    ): FaultReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Wraps [value] as a present nullable value, where a nullable one is expected, like a
     * nullable field of a model, as in `Summary(title = Optional(title))`.
     *
     * Kotlin turns a value into a nullable one on its own, which a reference cannot do. `Null`
     * gives the absent value.
     */
    public fun <T> Optional(value: T): OptionalReference<T>

    /**
     * Returns what [transform] gives for this value, or `null` when it is `null`, like Kotlin's
     * `?.let`. [transform] runs only when the value is not `null`, so the functions it calls do
     * too.
     *
     * ```kotlin
     * val length by note.Subtitle.Let { it.Length } OrElse Literal(0)
     * val author by note.AuthorId.Let { id -> FindAuthor(id) }
     * ```
     */
    public fun <T, M> OptionalReference<T>.Let(
        transform: @BlockDsl BlockScope<Return>.(T) -> M
    ): OptionalReference<M>

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <B : BuiltinReference<B>, M> B.Let(
        transform: @BlockDsl BlockScope<Return>.(B) -> M
    ): OptionalReference<M> = Optional(this).Let(transform)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T : Twin<T>, M> T.Let(
        transform: @BlockDsl BlockScope<Return>.(T) -> M
    ): OptionalReference<M> = Optional(this).Let(transform)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, M : Mapper<*, *>, R> CompositeReference<T, M>.Let(
        transform: @BlockDsl BlockScope<Return>.(CompositeReference<T, M>) -> R
    ): OptionalReference<R> = Optional(this).Let(transform)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, R> ResourceReference<T>.Let(
        transform: @BlockDsl BlockScope<Return>.(ResourceReference<T>) -> R
    ): OptionalReference<R> = Optional(this).Let(transform)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, R> HandleReference<T>.Let(
        transform: @BlockDsl BlockScope<Return>.(HandleReference<T>) -> R
    ): OptionalReference<R> = Optional(this).Let(transform)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E, R> FlowReference<E>.Let(
        transform: @BlockDsl BlockScope<Return>.(FlowReference<E>) -> R
    ): OptionalReference<R> = Optional(this).Let(transform)

    /**
     * Does not compile, since this value is never `null`. Kotlin warns about the same check on a
     * non-null value.
     */
    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E, R> FlowCollectorReference<E>.Let(
        transform: @BlockDsl BlockScope<Return>.(FlowCollectorReference<E>) -> R
    ): OptionalReference<R> = Optional(this).Let(transform)

    ///////////////////////////////////////////////////////////////////////////
    // Lazy arguments
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Tells whether this condition and the one [other] gives both hold, like `And`. [other] runs
     * only when this condition holds.
     *
     * The compiler plugin passes the right side of every `And` this way, so the functions it calls
     * run only where Kotlin's `&&` would run them.
     */
    @RemexGeneratedApi
    public fun BooleanReference.And(
        other: BlockScope<Return>.() -> BooleanReference
    ): BooleanReference

    /**
     * Tells whether this condition or the one [other] gives holds, like `Or`. [other] runs only
     * when this condition does not hold.
     *
     * The compiler plugin passes the right side of every `Or` this way, so the functions it calls
     * run only where Kotlin's `||` would run them.
     */
    @RemexGeneratedApi
    public fun BooleanReference.Or(
        other: BlockScope<Return>.() -> BooleanReference
    ): BooleanReference

    /**
     * Returns this value, or the one [fallback] gives when it is `null`, like `OrElse`. [fallback]
     * runs only when this value is `null`.
     *
     * The compiler plugin passes the fallback of every `OrElse` this way, so the functions it calls
     * run only where Kotlin's `?:` would run them.
     */
    @RemexGeneratedApi
    public fun <T> OptionalReference<T>.OrElse(fallback: BlockScope<Return>.() -> T): T

    /**
     * Returns this value, or the nullable one [fallback] gives when it is `null`, like `OrElse`
     * with a nullable fallback. [fallback] runs only when this value is `null`.
     *
     * The compiler plugin passes a nullable fallback this way, so the functions it calls run only
     * where Kotlin's `?:` would run them.
     */
    @RemexGeneratedApi
    public fun <T : OptionalReference<T>> OptionalReference<T>.OrElseOptional(
        fallback: BlockScope<Return>.() -> OptionalReference<T>
    ): OptionalReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Blocks
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Runs [body] as statements written where it is called, and gives its value. The generated
     * function of an inline function calls it, since the body of an inline function writes
     * statements, which an expression cannot hold.
     */
    @RemexGeneratedApi
    public fun <T> InBlock(body: BlockScope<Return>.() -> T): T
}
