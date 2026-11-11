@file:Suppress("FunctionName")

package shuttle.client.dsl

import shuttle.adapter.ExportAdapter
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
        body: @BlockDsl BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T>

    public fun <E> FlowCollectorReference<E>.Emit(value: E)

    public fun <E> FlowCollectorReference<E>.EmitAll(flow: FlowReference<E>)

    public fun FlowReference<*>.Count(): IntReference

    // The new elements have any output type, like Produce.
    public fun <T, U, M> FlowReference<T>.Map(
        adapter: ExportAdapter<U, M>,
        transform: @BlockDsl BlockScope<Nothing>.(value: T) -> U
    ): FlowReference<U>

    // Like Kotlin's filter, take or drop, the elements keep their type.
    public fun <T> FlowReference<T>.Filter(
        predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <T> FlowReference<T>.FilterNot(
        predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <T> FlowReference<T>.Take(count: IntReference): FlowReference<T>

    public fun <T> FlowReference<T>.TakeWhile(
        predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <T> FlowReference<T>.Drop(count: IntReference): FlowReference<T>

    public fun <T> FlowReference<T>.DropWhile(
        predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <T> FlowReference<T>.OnEach(
        action: @BlockDsl BlockScope<Nothing>.(value: T) -> Unit
    ): FlowReference<T>

    // Like Kotlin, they stop the flow at its first element. An empty flow makes First throw
    // NoSuchElementException.
    public fun <T> FlowReference<T>.First(): T

    public fun <T> FlowReference<T>.FirstOrNull(): OptionalReference<T>
}