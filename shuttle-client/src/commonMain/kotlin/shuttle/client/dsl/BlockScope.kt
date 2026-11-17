@file:Suppress("FunctionName")

package shuttle.client.dsl

import shuttle.annotation.Suspending
import shuttle.client.dsl.flow.EnumWhenScope
import shuttle.client.dsl.flow.RangeWhenScope
import shuttle.client.dsl.flow.SealedObjectWhenScope
import shuttle.client.dsl.flow.SubjectWhenScope
import shuttle.adapter.SealedObjectMapper
import shuttle.reference.SealedObjectReference
import shuttle.reference.EnumReference
import shuttle.reference.SealedReference
import shuttle.client.dsl.flow.SealedWhenScope
import shuttle.adapter.Mapper
import shuttle.adapter.Twin
import shuttle.annotation.ShuttleGeneratedApi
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
import shuttle.client.dsl.reference.FaultReference
import shuttle.client.dsl.reference.ThrowableReference
import shuttle.client.fault.ConcreteCatchable
import shuttle.client.invocable.Invocable
import shuttle.reference.ArrayReference
import shuttle.reference.BooleanReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.ByteReference
import shuttle.reference.CharReference
import shuttle.reference.CollectionReference
import shuttle.reference.CompositeReference
import shuttle.reference.DoubleReference
import shuttle.reference.FloatReference
import shuttle.reference.FlowReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.MapReference
import shuttle.reference.OptionalReference
import shuttle.reference.Reference
import shuttle.reference.ResourceReference
import shuttle.reference.ShortReference
import shuttle.reference.StringReference
import shuttle.stdlib.DurationMapper
import kotlin.properties.PropertyDelegateProvider
import kotlin.properties.ReadWriteProperty
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty
import kotlin.time.Duration
import shuttle.client.dsl.range.Progression
import shuttle.reference.BuiltinReference

@BlockDsl
public interface BlockScope<Return> :
    LiteralScope,
    StreamScope,
    TimeScope<Return>,
    ConcurrentScope<Return>,
    CollectionScope<Return> {

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    public typealias MutableProperty<P> = ReadWriteProperty<Any?, P>

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    public fun Abort(exitCode: IntReference): Nothing

    public fun Throw(throwable: ThrowableReference): Nothing

    public fun Return(value: Return): Nothing

    public fun Echo(message: StringReference)

    public fun Echo(message: String)

    ///////////////////////////////////////////////////////////////////////////
    // Source
    ///////////////////////////////////////////////////////////////////////////

    // Where the program stands in its source, which the compiler plugin writes when the compilation
    // records source positions, so a failure tells the line of each frame. A function writing
    // statements enters a frame of its own first and exits it when it returns, as does a lambda
    // running as a task of its own, named after the call it is written in. A program body writes
    // in the frame of its program. Each statement tells its line first, in the call it is written
    // in.
    @ShuttleGeneratedApi
    public fun SourceEnter(function: String?, enclosing: SourceCall?): SourceCall

    @ShuttleGeneratedApi
    public fun SourceCurrent(): SourceCall

    @ShuttleGeneratedApi
    public fun SourceLine(call: SourceCall, file: String, line: Int)

    @ShuttleGeneratedApi
    public fun SourceExit(call: SourceCall)

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <I, E : Any> Invocable<*, I, E, *>.invoke(import: I): E

    public operator fun <E : Any> Invocable<Unit, Unit, E, *>.invoke(): E

    public operator fun <I> Invocable<*, I, Unit, Unit>.invoke(import: I)

    public operator fun Invocable<Unit, Unit, Unit, Unit>.invoke()

    // A service function taking lambdas, which the server calls while it runs. A nullable one
    // the program leaves out is null.
    @ShuttleGeneratedApi
    public operator fun <I, E : Any> Invocable<*, I, E, *>.invoke(
        import: I,
        lambdas: List<ServiceLambda?>
    ): E

    ///////////////////////////////////////////////////////////////////////////
    // Throwable
    ///////////////////////////////////////////////////////////////////////////

    @ShuttleGeneratedApi
    public operator fun <T> ConcreteCatchable<*, T>.invoke(
        data: T,
        cause: ThrowableReference? = null
    ): FaultReference<T>

    ///////////////////////////////////////////////////////////////////////////
    // Resources
    ///////////////////////////////////////////////////////////////////////////

    // Closes the resource on the server, which no longer keeps it.
    @Suspending
    public fun ResourceReference<*>.Close()

    // Like Kotlin's use: runs the body, then closes the resource, normally or by a failure.
    @IgnorableReturnValue
    @Suspending
    public fun <S : ResourceReference<*>, T> S.Use(
        body: @BlockDsl BlockScope<Return>.(resource: S) -> T
    ): Expression<T>

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    // A present value, for a nullable field of an export.
    public fun <T> Optional(value: T): OptionalReference<T>

    // A variable of any value, like var element by Variable(value), for the inline functions
    // generic over their values, like those of the stdlib.
    @ShuttleGeneratedApi
    public fun <T> Variable(value: T): PropertyDelegateProvider<Any?, MutableProperty<T>>

    // A lambda created once, where it is defined, like a Kotlin val holding one:
    // val listener: BlockScope<Nothing>.(IntReference) -> Unit by Lambda { value -> ... }.
    // Every service function it is passed to gets the same function, like to remove a listener
    // it added. A lambda held by a plain Kotlin val is created at each call instead.
    public fun <B : Function<*>> Lambda(
        body: B
    ): PropertyDelegateProvider<Any?, ReadOnlyProperty<Any?, B>>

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
    // Snapshots
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <R : Reference> R.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<R>

    public operator fun <T : Twin<T>> T.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<T>

    public operator fun <T, M : Mapper<*, *>> CompositeReference<T, M>.provideDelegate(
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

    // Like Kotlin's when on a sealed value, by its case. Null takes Else.
    @IgnorableReturnValue
    public fun <M : Any, T> When(
        value: SealedReference<M?>,
        body: @BlockDsl SealedWhenScope<Return, M, T>.() -> Unit
    ): Conditional<Return, T>

    // Like Kotlin's when on an enum, by its entry, in one jump.
    @IgnorableReturnValue
    public fun <E : Enum<E>, T> When(
        value: EnumReference<E>,
        body: @BlockDsl EnumWhenScope<Return, E, T>.() -> Unit
    ): Conditional<Return, T>

    // Like Kotlin's when on a nullable enum. Null takes Else.
    @IgnorableReturnValue
    public fun <E : Enum<E>, T> When(
        value: OptionalReference<EnumReference<E>>,
        body: @BlockDsl EnumWhenScope<Return, E, T>.() -> Unit
    ): Conditional<Return, T>

    // Like Kotlin's when with a subject, read once, each branch taking the values it equals or
    // the collections holding it. All but a Boolean also take ranges, like Kotlin's in a..b ->.
    @IgnorableReturnValue
    public fun <T> When(
        value: BooleanReference,
        body: @BlockDsl SubjectWhenScope<Return, BooleanReference, Boolean, T>.() -> Unit
    ): Conditional<Return, T>

    @IgnorableReturnValue
    public fun <T> When(
        value: ByteReference,
        body: @BlockDsl RangeWhenScope<Return, ByteReference, Byte, T>.() -> Unit
    ): Conditional<Return, T>

    @IgnorableReturnValue
    public fun <T> When(
        value: ShortReference,
        body: @BlockDsl RangeWhenScope<Return, ShortReference, Short, T>.() -> Unit
    ): Conditional<Return, T>

    @IgnorableReturnValue
    public fun <T> When(
        value: IntReference,
        body: @BlockDsl RangeWhenScope<Return, IntReference, Int, T>.() -> Unit
    ): Conditional<Return, T>

    @IgnorableReturnValue
    public fun <T> When(
        value: LongReference,
        body: @BlockDsl RangeWhenScope<Return, LongReference, Long, T>.() -> Unit
    ): Conditional<Return, T>

    @IgnorableReturnValue
    public fun <T> When(
        value: FloatReference,
        body: @BlockDsl RangeWhenScope<Return, FloatReference, Float, T>.() -> Unit
    ): Conditional<Return, T>

    @IgnorableReturnValue
    public fun <T> When(
        value: DoubleReference,
        body: @BlockDsl RangeWhenScope<Return, DoubleReference, Double, T>.() -> Unit
    ): Conditional<Return, T>

    @IgnorableReturnValue
    public fun <T> When(
        value: CharReference,
        body: @BlockDsl RangeWhenScope<Return, CharReference, Char, T>.() -> Unit
    ): Conditional<Return, T>

    @IgnorableReturnValue
    public fun <T> When(
        value: StringReference,
        body: @BlockDsl RangeWhenScope<Return, StringReference, String, T>.() -> Unit
    ): Conditional<Return, T>

    // Like Kotlin's when on a composite, its Kotlin values made literals the way its generated
    // When passes.
    @ShuttleGeneratedApi
    @IgnorableReturnValue
    public fun <V : Reference, K, T> When(
        value: V,
        literal: (K) -> V,
        body: @BlockDsl SubjectWhenScope<Return, V, K, T>.() -> Unit
    ): Conditional<Return, T>

    // Like Kotlin's when on a composite of a comparable type, which also takes ranges of its Kotlin
    // values, like Kotlin's in a..b ->.
    @ShuttleGeneratedApi
    @IgnorableReturnValue
    public fun <K : Comparable<K>, M : Mapper<*, *>, T> When(
        value: CompositeReference<K, M>,
        literal: (K) -> CompositeReference<K, M>,
        body: @BlockDsl RangeWhenScope<Return, CompositeReference<K, M>, K, T>.() -> Unit
    ): Conditional<Return, T>

    // Like Kotlin's when on a sealed hierarchy of objects a composite maps, comparing what the
    // composite maps each object to. Its generated When passes the objects and the literal.
    @ShuttleGeneratedApi
    @IgnorableReturnValue
    public fun <M : Any, P : Mapper<M, *>, T> When(
        value: CompositeReference<M, P>,
        objects: SealedObjectMapper<M>,
        literal: (M) -> CompositeReference<M, P>,
        body: @BlockDsl SealedObjectWhenScope<Return, M, CompositeReference<M, P>, T>.() -> Unit
    ): Conditional<Return, T>

    // Like Kotlin's when on a sealed hierarchy of objects, by its object, in one jump. Its
    // generated When passes the objects.
    @ShuttleGeneratedApi
    @IgnorableReturnValue
    public fun <M : Any, T> When(
        value: SealedObjectReference<M>,
        objects: SealedObjectMapper<M>,
        body: @BlockDsl SealedObjectWhenScope<Return, M, SealedObjectReference<M>, T>.() -> Unit
    ): Conditional<Return, T>

    public fun Do(body: @BlockDsl DoWhileScope<Return>.(LoopControl) -> DoWhileCondition)

    public fun While(
        condition: Condition,
        body: @BlockDsl BlockScope<Return>.(LoopControl) -> Unit
    )

    public fun <T : BuiltinReference<T>> For(
        progression: Progression<T, *>,
        body: @BlockDsl BlockScope<Return>.(control: LoopControl, value: T) -> Unit
    )

    @Suspending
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
}