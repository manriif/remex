@file:Suppress("FunctionName")

package shuttle.client.dsl

import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty
import kotlin.time.Duration
import shuttle.adapter.Mapper
import shuttle.adapter.TransferAdapter
import shuttle.adapter.Twin
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.adapter.ReferenceTransferAdapter
import shuttle.client.adapter.ReferenceBuiltinAdapter
import shuttle.client.dsl.enumerable.Enumerable
import shuttle.client.dsl.flow.Conditional
import shuttle.client.dsl.flow.DoWhileCondition
import shuttle.client.dsl.flow.DoWhileScope
import shuttle.client.dsl.flow.If
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.flow.Try
import shuttle.client.dsl.flow.WhenScope
import shuttle.client.dsl.literal.LiteralScope
import shuttle.client.dsl.reference.Condition
import shuttle.client.dsl.reference.DeferredReference
import shuttle.client.dsl.reference.JobReference
import shuttle.client.dsl.reference.MutexReference
import shuttle.client.dsl.reference.ThrowableReference
import shuttle.client.fault.ConcreteCatchable
import shuttle.client.invocable.Invocable
import shuttle.reference.BuiltinReference
import shuttle.reference.CompositeReference
import shuttle.reference.IntReference
import shuttle.reference.ArrayReference
import shuttle.reference.CollectionReference
import shuttle.reference.MapReference
import shuttle.reference.LongReference
import shuttle.service.DurationMapper
import shuttle.reference.Reference
import shuttle.reference.OptionalReference
import shuttle.reference.BooleanReference
import shuttle.reference.ByteReference
import shuttle.reference.ShortReference
import shuttle.reference.FloatReference
import shuttle.reference.DoubleReference
import shuttle.reference.CharReference
import shuttle.reference.StringReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.FlowReference
import shuttle.reference.FlowCollectorReference
import shuttle.reference.ResourceReference

@BlockDsl
public interface BlockScope<Return> : LiteralScope, CollectionScope<Return> {

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    public typealias MutableProperty<P> = ReadWriteProperty<Any?, P>

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    public fun Abort(exitCode: IntReference): Nothing

    public fun Throw(throwable: ThrowableReference<*>): Nothing

    public fun Return(value: Return): Nothing

    public fun Echo(message: StringReference)

    public fun Echo(message: String)

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <I, E : Any> Invocable<*, I, E, *>.invoke(import: I): E

    public operator fun <E : Any> Invocable<Unit, Unit, E, *>.invoke(): E

    public operator fun <I> Invocable<*, I, Unit, Unit>.invoke(import: I)

    public operator fun Invocable<Unit, Unit, Unit, Unit>.invoke()

    ///////////////////////////////////////////////////////////////////////////
    // Throwable reference
    ///////////////////////////////////////////////////////////////////////////

    @ShuttleGeneratedApi
    public operator fun <T> ConcreteCatchable<*, T>.invoke(
        data: T,
        cause: ThrowableReference<*>? = null
    ): ThrowableReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Optional references
    ///////////////////////////////////////////////////////////////////////////

    // A present value, for a nullable field of an export.
    public fun <T> Optional(value: T): OptionalReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Kotlin values
    ///////////////////////////////////////////////////////////////////////////

    // A Kotlin value held like Kotlin's val and var, as in var count by 0.
    // A val is a constant of the program, a var a variable shared with the tasks it launches.
    public operator fun Boolean.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<BooleanReference>

    public operator fun Byte.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteReference>

    public operator fun Short.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ShortReference>

    public operator fun Int.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<IntReference>

    public operator fun Long.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<LongReference>

    public operator fun Float.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<FloatReference>

    public operator fun Double.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<DoubleReference>

    public operator fun Char.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<CharReference>

    public operator fun String.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<StringReference>

    public operator fun ByteArray.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Reference references
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <R : Reference> R.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<R>

    public operator fun <T : Twin<T>> T.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<T>

    public operator fun <T, M : Mapper<T, *>> CompositeReference<T, M>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<CompositeReference<T, M>>

    public operator fun <T> Expression<T>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<T>

    ///////////////////////////////////////////////////////////////////////////
    // Control flows
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> Try(body: @BlockDsl BlockScope<Return>.() -> T): Try<Return, T>

    @IgnorableReturnValue
    public fun <T> If(
        condition: Condition,
        body: @BlockDsl BlockScope<Return>.() -> T
    ): If<Return, T>

    @IgnorableReturnValue
    public fun <T> When(body: @BlockDsl WhenScope<Return, T>.() -> Unit): Conditional<Return, T>

    public fun Do(body: @BlockDsl DoWhileScope<Return>.(LoopControl) -> DoWhileCondition)

    public fun While(
        condition: Condition,
        body: @BlockDsl BlockScope<Return>.(LoopControl) -> Unit
    )

    public fun <T> For(
        enumerable: Enumerable<T>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, value: T) -> Unit
    )

    public fun <T> For(
        flow: FlowReference<T>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, value: T) -> Unit
    )

    public fun <T> For(
        collection: CollectionReference<T>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, value: T) -> Unit
    )

    // Over the entries in order, like Kotlin's for over a map.
    public fun <K, V> For(
        map: MapReference<K, V>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, entry: Map.Entry<K, V>) -> Unit
    )

    public fun <T> For(
        array: ArrayReference<T>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, value: T) -> Unit
    )

    public fun Repeat(
        times: IntReference,
        action: @BlockDsl BlockScope<Return>.(index: IntReference) -> Unit
    )

    ///////////////////////////////////////////////////////////////////////////
    // Concurrency
    ///////////////////////////////////////////////////////////////////////////

    public fun Launch(
        supervised: Boolean = false,
        body: @BlockDsl BlockScope<Nothing>.() -> Unit
    ): JobReference

    // The body gives its value, or returns it early with Return, like Kotlin's async.
    public fun <T : Any> Async(
        supervised: Boolean = false,
        body: @BlockDsl BlockScope<T>.() -> T
    ): DeferredReference<T>

    public fun JobReference.Join()

    public fun JobReference.Cancel()

    public fun JobReference.CancelAndJoin()

    public fun <T> DeferredReference<T>.Await(): T

    public fun Mutex(): MutexReference

    public fun MutexReference.Lock()

    public fun MutexReference.Unlock()

    @IgnorableReturnValue
    public fun <T> MutexReference.WithLock(
        body: @BlockDsl BlockScope<Return>.() -> T
    ): Expression<T>

    // Like Async, the body runs as a task and gives its result with Return.
    // When the timeout runs out first, the task is cancelled and the result is null.
    public fun <T : Any> WithTimeoutOrNull(
        timeout: CompositeReference<Duration, DurationMapper>,
        body: @BlockDsl BlockScope<T>.() -> T
    ): OptionalReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Time
    ///////////////////////////////////////////////////////////////////////////

    // Measured on the server, which runs the program.
    public fun MeasureTime(
        body: @BlockDsl BlockScope<Return>.() -> Unit
    ): CompositeReference<Duration, DurationMapper>

    public fun <T> MeasureTimedValue(
        body: @BlockDsl BlockScope<Return>.() -> T
    ): TimedValue<T>

    public fun Delay(timeMillis: LongReference)

    public fun Delay(duration: CompositeReference<Duration, DurationMapper>)

    ///////////////////////////////////////////////////////////////////////////
    // Resources
    ///////////////////////////////////////////////////////////////////////////

    // Closes the resource on the server, which no longer keeps it.
    public fun ResourceReference<*>.Close()

    ///////////////////////////////////////////////////////////////////////////
    // Streams
    ///////////////////////////////////////////////////////////////////////////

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