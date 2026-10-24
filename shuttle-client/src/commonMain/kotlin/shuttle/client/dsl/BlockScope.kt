@file:Suppress("FunctionName")

package shuttle.client.dsl

import shuttle.adapter.TransferAdapter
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
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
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
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.dsl.reference.ThrowableReference
import shuttle.client.fault.Catchable
import shuttle.client.invocable.Invocable
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import kotlin.jvm.JvmName
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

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

    public operator fun <T> Catchable<*, T>.invoke(
        data: T,
        cause: ThrowableReference<*>? = null
    ): ThrowableReference<T>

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
    // Casting
    ///////////////////////////////////////////////////////////////////////////

    public fun BooleanPrimitive.asReference(): BooleanReference

    public fun BytePrimitive.asReference(): ByteReference

    public fun ShortPrimitive.asReference(): ShortReference

    public fun IntPrimitive.asReference(): IntReference

    public fun LongPrimitive.asReference(): LongReference

    public fun FloatPrimitive.asReference(): FloatReference

    public fun DoublePrimitive.asReference(): DoubleReference

    public fun CharPrimitive.asReference(): CharReference

    public fun StringPrimitive.asReference(): StringReference

    public fun ByteArrayPrimitive.asReference(): ByteArrayReference

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("optionalBooleanAsReference")
    public fun OptionalPrimitive<BooleanPrimitive>.asReference():
        OptionalReference<BooleanReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("optionalByteAsReference")
    public fun OptionalPrimitive<BytePrimitive>.asReference():
        OptionalReference<ByteReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("optionalShortAsReference")
    public fun OptionalPrimitive<ShortPrimitive>.asReference():
        OptionalReference<ShortReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("optionalIntAsReference")
    public fun OptionalPrimitive<IntPrimitive>.asReference():
        OptionalReference<IntReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("optionalLongAsReference")
    public fun OptionalPrimitive<LongPrimitive>.asReference():
        OptionalReference<LongReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("optionalFloatAsReference")
    public fun OptionalPrimitive<FloatPrimitive>.asReference():
        OptionalReference<FloatReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("optionalDoubleAsReference")
    public fun OptionalPrimitive<DoublePrimitive>.asReference():
        OptionalReference<DoubleReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("optionalCharAsReference")
    public fun OptionalPrimitive<CharPrimitive>.asReference():
        OptionalReference<CharReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("optionalStringAsReference")
    public fun OptionalPrimitive<StringPrimitive>.asReference():
        OptionalReference<StringReference>

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("optionalByteArrayAsReference")
    public fun OptionalPrimitive<ByteArrayPrimitive>.asReference():
        OptionalReference<ByteArrayReference>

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

    public fun DoWhile(body: @BlockDsl DoWhileScope<Return>.(LoopControl) -> DoWhileCondition)

    public fun While(
        condition: Condition,
        body: @BlockDsl BlockScope<Return>.(LoopControl) -> Unit
    )

    public fun <T> For(
        enumerable: Enumerable<T>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, value: T) -> Unit
    )

    ///////////////////////////////////////////////////////////////////////////
    // Concurrency
    ///////////////////////////////////////////////////////////////////////////

    public fun Launch(
        supervised: Boolean = false,
        body: @BlockDsl BlockScope<Return>.() -> Unit
    ): JobReference

    public fun <T : OptionalReference<*>> Async(
        supervised: Boolean = false,
        body: @BlockDsl BlockScope<Return>.() -> T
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

    ///////////////////////////////////////////////////////////////////////////
    // Streams
    ///////////////////////////////////////////////////////////////////////////

    public fun <M, T> Produce(
        adapter: TransferAdapter<M, T>,
        body: @BlockDsl BlockScope<Return>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T>

    public fun <M, T> Produce(
        adapter: ReferenceTransferAdapter<M, T>,
        body: @BlockDsl BlockScope<Return>.(collector: FlowCollectorReference<T>) -> Unit
    ): FlowReference<T>

    public fun <E> FlowCollectorReference<E>.Emit(value: E)

    public fun <E> FlowCollectorReference<E>.EmitAll(flow: FlowReference<E>)

    public fun FlowReference<*>.Count(): IntReference

    public fun <T, M, U> FlowReference<T>.Map(
        adapter: TransferAdapter<M, U>,
        transform: @BlockDsl BlockScope<Return>.(value: T) -> U
    ): FlowReference<U>

    public fun <T, M, U> FlowReference<T>.Map(
        adapter: ReferenceTransferAdapter<M, U>,
        transform: @BlockDsl BlockScope<Return>.(value: T) -> U
    ): FlowReference<U>

    public fun <M, T> FlowReference<T>.Filter(
        adapter: TransferAdapter<M, T>,
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
    ): FlowReference<T>

    public fun <M, T> FlowReference<T>.Filter(
        adapter: ReferenceTransferAdapter<M, T>,
        predicate: @BlockDsl BlockScope<Return>.(value: T) -> BooleanReference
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