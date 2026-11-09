@file:Suppress("FunctionName")

package shuttle.client.dsl

import shuttle.adapter.TransferAdapter
import shuttle.client.adapter.ReferenceBuiltinAdapter
import shuttle.client.adapter.ReferenceTransferAdapter
import shuttle.reference.BooleanReference
import shuttle.reference.BuiltinReference
import shuttle.reference.FlowCollectorReference
import shuttle.reference.FlowReference
import shuttle.reference.IntReference

public interface StreamScope {

    public fun <M, T> Produce(
        adapter: TransferAdapter<M, T>,
        body: @BlockDsl BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T>

    public fun <M, T> Produce(
        adapter: ReferenceTransferAdapter<M, T>,
        body: @BlockDsl BlockScope<Nothing>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T>

    // A builtin flow gives references, like Produce(Int.adapter) giving IntReference elements.
    public fun <V : Any, R : BuiltinReference<R>> Produce(
        adapter: ReferenceBuiltinAdapter<V, R>,
        body: @BlockDsl BlockScope<Nothing>.(collector: FlowCollectorReference<R>) -> Unit
    ): FlowReference<R>

    public fun <E> FlowCollectorReference<E>.Emit(value: E)

    public fun <E> FlowCollectorReference<E>.EmitAll(flow: FlowReference<E>)

    public fun FlowReference<*>.Count(): IntReference

    public fun <T, M, U> FlowReference<T>.Map(
        adapter: TransferAdapter<M, U>,
        transform: @BlockDsl BlockScope<Nothing>.(value: T) -> U
    ): FlowReference<U>

    public fun <T, M, U> FlowReference<T>.Map(
        adapter: ReferenceTransferAdapter<M, U>,
        transform: @BlockDsl BlockScope<Nothing>.(value: T) -> U
    ): FlowReference<U>

    public fun <T, V : Any, R : BuiltinReference<R>> FlowReference<T>.Map(
        adapter: ReferenceBuiltinAdapter<V, R>,
        transform: @BlockDsl BlockScope<Nothing>.(value: T) -> R
    ): FlowReference<R>

    // Like Kotlin's filter and take, the elements keep their type.
    public fun <T> FlowReference<T>.Filter(
        predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <T> FlowReference<T>.Take(count: IntReference): FlowReference<T>
}