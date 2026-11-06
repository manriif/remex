@file:Suppress("FunctionName")

package shuttle.client.dsl

import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty
import kotlin.time.Duration
import shuttle.adapter.TransferAdapter
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.client.adapter.ReferenceTransferAdapter
import shuttle.client.dsl.enumerable.Enumerable
import shuttle.client.dsl.flow.Conditional
import shuttle.client.dsl.flow.DoWhileCondition
import shuttle.client.dsl.flow.DoWhileScope
import shuttle.client.dsl.flow.If
import shuttle.client.dsl.flow.LoopControl
import shuttle.client.dsl.flow.Try
import shuttle.client.dsl.flow.WhenScope
import shuttle.client.dsl.literal.LiteralScope
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CompositeReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.Condition
import shuttle.client.dsl.reference.DeferredReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.JobReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.MutexReference
import shuttle.client.dsl.reference.OptionalModelReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ResourceReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.ThrowableReference
import shuttle.client.fault.ConcreteCatchable
import shuttle.client.invocable.Invocable
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalModelPrimitive
import shuttle.service.DurationMapper

@BlockDsl
public interface BlockScope<Return> : LiteralScope {

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    public typealias ConstantProperty<P> = ReadOnlyProperty<Any?, P>

    public typealias MutableProperty<P> = ReadWriteProperty<Any?, P>

    public typealias ConstantProvider<P> = PropertyDelegateProvider<Any?, ConstantProperty<P>>

    public typealias MutableProvider<P> = PropertyDelegateProvider<Any?, MutableProperty<P>>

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
    // Model references
    ///////////////////////////////////////////////////////////////////////////

    // The model, failing the program with a NullPointerException when it is absent.
    public fun <M> OptionalModelPrimitive<M>.OrThrow(): M

    // A present model, for a nullable model field of an export.
    public fun <M> Optional(model: M): OptionalModelReference<M>

    // An absent model, for a nullable model field of an export.
    public fun <M> NullModel(): OptionalModelReference<M>

    ///////////////////////////////////////////////////////////////////////////
    // Constant references
    ///////////////////////////////////////////////////////////////////////////

    public fun Constant(value: Boolean): ConstantProvider<BooleanReference>

    public fun Constant(value: Byte): ConstantProvider<ByteReference>

    public fun Constant(value: Short): ConstantProvider<ShortReference>

    public fun Constant(value: Int): ConstantProvider<IntReference>

    public fun Constant(value: Long): ConstantProvider<LongReference>

    public fun Constant(value: Float): ConstantProvider<FloatReference>

    public fun Constant(value: Double): ConstantProvider<DoubleReference>

    public fun Constant(value: Char): ConstantProvider<CharReference>

    public fun Constant(value: String): ConstantProvider<StringReference>

    public fun Constant(value: ByteArray): ConstantProvider<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Mutable references
    ///////////////////////////////////////////////////////////////////////////

    public fun Mutable(initialValue: Boolean): MutableProvider<BooleanReference>

    public fun Mutable(initialValue: Byte): MutableProvider<ByteReference>

    public fun Mutable(initialValue: Short): MutableProvider<ShortReference>

    public fun Mutable(initialValue: Int): MutableProvider<IntReference>

    public fun Mutable(initialValue: Long): MutableProvider<LongReference>

    public fun Mutable(initialValue: Float): MutableProvider<FloatReference>

    public fun Mutable(initialValue: Double): MutableProvider<DoubleReference>

    public fun Mutable(initialValue: Char): MutableProvider<CharReference>

    public fun Mutable(initialValue: String): MutableProvider<StringReference>

    public fun Mutable(initialValue: ByteArray): MutableProvider<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Reference references
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <R : Reference> R.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<R>

    public operator fun <R : Reference> Expression<R>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<R>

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

    public fun Repeat(
        times: IntPrimitive,
        action: @BlockDsl BlockScope<Return>.(index: IntReference) -> Unit
    )

    ///////////////////////////////////////////////////////////////////////////
    // Concurrency
    ///////////////////////////////////////////////////////////////////////////

    public fun Launch(
        supervised: Boolean = false,
        body: @BlockDsl BlockScope<Nothing>.() -> Unit
    ): JobReference

    public fun <T : OptionalReference<*>> Async(
        supervised: Boolean = false,
        body: @BlockDsl BlockScope<T>.() -> Nothing
    ): DeferredReference<T>

    public fun JobReference.Join()

    public fun JobReference.Cancel()

    public fun JobReference.CancelAndJoin()

    public fun <T : OptionalReference<*>> DeferredReference<T>.Await(): T

    public fun Mutex(): MutexReference

    public fun MutexReference.Lock()

    public fun MutexReference.Unlock()

    @IgnorableReturnValue
    public fun <T> MutexReference.WithLock(
        body: @BlockDsl BlockScope<Return>.() -> T
    ): Expression<T>

    // Like Async, the body runs as a task and gives its result with Return.
    // When the timeout runs out first, the task is cancelled and the result is null.
    public fun <R : BuiltinReference<R>> WithTimeoutOrNull(
        timeout: CompositePrimitive<Duration, DurationMapper>,
        body: @BlockDsl BlockScope<R>.() -> Nothing
    ): OptionalReference<R>

    ///////////////////////////////////////////////////////////////////////////
    // Time
    ///////////////////////////////////////////////////////////////////////////

    // Measured on the server, which runs the program.
    public fun MeasureTime(
        body: @BlockDsl BlockScope<Return>.() -> Unit
    ): CompositeReference<Duration, DurationMapper>

    public fun <T : OptionalReference<*>> MeasureTimedValue(
        body: @BlockDsl BlockScope<Return>.() -> T
    ): TimedValue<T>

    public fun Delay(timeMillis: LongPrimitive)

    public fun Delay(duration: CompositePrimitive<Duration, DurationMapper>)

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

    public fun <M, T> FlowReference<T>.Filter(
        adapter: TransferAdapter<M, T>,
        predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <M, T> FlowReference<T>.Filter(
        adapter: ReferenceTransferAdapter<M, T>,
        predicate: @BlockDsl BlockScope<Nothing>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <M, T> FlowReference<T>.Take(
        adapter: TransferAdapter<M, T>,
        count: IntReference
    ): FlowReference<T>

    public fun <M, T> FlowReference<T>.Take(
        adapter: ReferenceTransferAdapter<M, T>,
        count: IntReference
    ): FlowReference<T>
}