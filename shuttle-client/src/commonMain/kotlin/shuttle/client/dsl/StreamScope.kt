@file:Suppress("FunctionName")

package shuttle.client.dsl

import kotlinx.coroutines.channels.Channel
import shuttle.adapter.ExportAdapter
import shuttle.annotation.Suspending
import shuttle.annotation.TaskBody
import shuttle.reference.BooleanReference
import shuttle.reference.FlowCollectorReference
import shuttle.reference.FlowReference
import shuttle.reference.IntReference
import shuttle.reference.OptionalReference

public interface StreamScope {

    // Elements of any output type, read like an output: Produce(Int.adapter) gives IntReference
    // elements, Produce(Step) the twin of a model, Produce(Int.adapter.nullable) optional ones.
    public fun <T, M> Produce(
        adapter: ExportAdapter<T, M>,
        @TaskBody body: @BlockDsl BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T>

    @Suspending
    public fun <E> FlowCollectorReference<E>.Emit(value: E)

    @Suspending
    public fun <E> FlowCollectorReference<E>.EmitAll(flow: FlowReference<E>)

    @Suspending
    public fun FlowReference<*>.Count(): IntReference

    // The new elements have any output type, like Produce.
    public fun <T, U, M> FlowReference<T>.Map(
        adapter: ExportAdapter<U, M>,
        @TaskBody transform: @BlockDsl BlockScope<Nothing>.(value: T) -> U
    ): FlowReference<U>

    // Like Kotlin's filter, take or drop, the elements keep their type.
    public fun <T> FlowReference<T>.Filter(
        @TaskBody predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <T> FlowReference<T>.FilterNot(
        @TaskBody predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <T> FlowReference<T>.Take(count: IntReference): FlowReference<T>

    public fun <T> FlowReference<T>.TakeWhile(
        @TaskBody predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <T> FlowReference<T>.Drop(count: IntReference): FlowReference<T>

    public fun <T> FlowReference<T>.DropWhile(
        @TaskBody predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <T> FlowReference<T>.OnEach(
        @TaskBody action: @BlockDsl BlockScope<Nothing>.(value: T) -> Unit
    ): FlowReference<T>

    // Like Kotlin's buffer, the producer runs up to the capacity ahead of the collection. A flow
    // crossing between client and server is buffered with Channel.BUFFERED unless buffered
    // otherwise, like the buffer Kotlin's flowOn adds. Channel.RENDEZVOUS hands each element over
    // when the collection asks for it. Conflation is not supported.
    public fun <T> FlowReference<T>.Buffer(capacity: Int = Channel.BUFFERED): FlowReference<T>

    // Like Kotlin, they stop the flow at its first element. An empty flow makes First throw
    // NoSuchElementException.
    @Suspending
    public fun <T> FlowReference<T>.First(): T

    @Suspending
    public fun <T> FlowReference<T>.FirstOrNull(): OptionalReference<T>
}