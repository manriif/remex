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
@file:Suppress("FunctionName")

package remex.client.dsl

import kotlinx.coroutines.channels.Channel
import remex.adapter.Adapter
import remex.annotation.Suspending
import remex.annotation.TaskBody
import remex.reference.BooleanReference
import remex.reference.FlowCollectorReference
import remex.reference.FlowReference
import remex.reference.IntReference
import remex.reference.OptionalReference

/**
 * The flows of a program: producing them, transforming them and collecting them, like the
 * operators of kotlinx.coroutines.
 *
 * The lambdas of [Produce] and of the operators run as tasks of their own, so they cannot use the
 * loop control or the flow element of an enclosing loop.
 */
public interface StreamScope {

    ///////////////////////////////////////////////////////////////////////////
    // Streams
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Creates a flow whose producer, [body], runs on the server, like Kotlin's `flow { }`.
     *
     * [adapter] gives the type of the elements, like `Int.adapter` for `IntReference` elements, the
     * companion of a model for that model, or `Int.adapter.nullable` for nullable ones. The body
     * emits into its collector. A program returns the flow, emits it, collects it, or passes it to
     * a service function.
     *
     * ```kotlin
     * val counted by client.programs.creating(Int.adapter, Int.adapter.flow) { count ->
     *     Produce(Int.adapter) { collector ->
     *         Repeat(count) { index -> collector.Emit(index) }
     *     }
     * }
     *
     * counted(3).collect { value -> println(value) }
     * ```
     *
     * A returned flow runs its producer each time it is collected, from what it captured when the
     * program returned it.
     */
    public fun <T, M> Produce(
        adapter: Adapter<M, T>,
        @TaskBody body: @BlockDsl BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T>

    /**
     * Emits [value] to the collector, like Kotlin's `emit`. It suspends while the collector, or
     * the buffer of the flow, has no room for it.
     */
    @Suspending
    public fun <E> FlowCollectorReference<E>.Emit(value: E)

    /**
     * Emits every element of [flow] in order, like Kotlin's `emitAll`.
     */
    @Suspending
    public fun <E> FlowCollectorReference<E>.EmitAll(flow: FlowReference<E>)

    ///////////////////////////////////////////////////////////////////////////
    // Operators
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Collects this flow and gives how many elements it has, like Kotlin's `count`.
     */
    @Suspending
    public fun FlowReference<*>.Count(): IntReference

    /**
     * Collects the first element of this flow, then stops it, like Kotlin's `first`. An empty
     * flow makes it throw a `NoSuchElementException`.
     */
    @Suspending
    public fun <T> FlowReference<T>.First(): T

    /**
     * Collects the first element of this flow, or null when it is empty, then stops it, like
     * Kotlin's `firstOrNull`.
     */
    @Suspending
    public fun <T> FlowReference<T>.FirstOrNull(): OptionalReference<T>

    /**
     * Returns a flow of the elements that [transform] gives, like Kotlin's `map`.
     *
     * [adapter] gives the type of the new elements, like for [Produce].
     *
     * ```kotlin
     * val doubled by quantities.Map(Int.adapter) { quantity -> quantity * Literal(2) }
     * ```
     */
    public fun <T, U, M> FlowReference<T>.Map(
        adapter: Adapter<M, U>,
        @TaskBody transform: @BlockDsl BlockScope<Nothing>.(value: T) -> U
    ): FlowReference<U>

    /**
     * Returns a flow of the elements that [predicate] holds for, like Kotlin's `filter`.
     */
    public fun <T> FlowReference<T>.Filter(
        @TaskBody predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    /**
     * Returns a flow of the elements that [predicate] does not hold for, like Kotlin's
     * `filterNot`.
     */
    public fun <T> FlowReference<T>.FilterNot(
        @TaskBody predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    /**
     * Returns a flow of the first [count] elements, like Kotlin's `take`. It stops this flow after
     * them.
     */
    public fun <T> FlowReference<T>.Take(count: IntReference): FlowReference<T>

    /**
     * Returns a flow of the first elements that [predicate] holds for, like Kotlin's `takeWhile`.
     * It stops this flow at the first element that fails it.
     */
    public fun <T> FlowReference<T>.TakeWhile(
        @TaskBody predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    /**
     * Returns a flow of the elements after the first [count], like Kotlin's `drop`.
     */
    public fun <T> FlowReference<T>.Drop(count: IntReference): FlowReference<T>

    /**
     * Returns a flow of the elements from the first one that [predicate] does not hold for, like
     * Kotlin's `dropWhile`.
     */
    public fun <T> FlowReference<T>.DropWhile(
        @TaskBody predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    /**
     * Returns a flow that runs [action] on each element before it passes it on, like Kotlin's
     * `onEach`.
     */
    public fun <T> FlowReference<T>.OnEach(
        @TaskBody action: @BlockDsl BlockScope<Nothing>.(value: T) -> Unit
    ): FlowReference<T>

    /**
     * Lets the producer of this flow run up to [capacity] elements ahead of its collection, like
     * Kotlin's `buffer`.
     *
     * A flow that crosses between the client and the server is buffered with `Channel.BUFFERED`
     * unless it sets its own buffer, like the buffer that Kotlin's `flowOn` adds.
     * `Channel.RENDEZVOUS` hands over each element only when the collection asks for it.
     * Conflation is not supported.
     */
    public fun <T> FlowReference<T>.Buffer(capacity: Int = Channel.BUFFERED): FlowReference<T>
}
