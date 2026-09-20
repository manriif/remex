@file:Suppress("FunctionName")

package shuttle.client.compiler.block

import shuttle.client.compiler.controlflow.Expression
import shuttle.client.compiler.controlflow.exception.Try
import shuttle.client.compiler.controlflow.iteration.Do
import shuttle.client.compiler.controlflow.iteration.Loop
import shuttle.client.compiler.controlflow.selection.If
import shuttle.client.compiler.controlflow.selection.Selection
import shuttle.client.compiler.controlflow.selection.WhenScope
import shuttle.client.compiler.enumeration.Enumerable
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.literal.LiteralScope
import shuttle.client.compiler.number.Float32
import shuttle.client.compiler.number.Float64
import shuttle.client.compiler.number.Int16
import shuttle.client.compiler.number.Int32
import shuttle.client.compiler.number.Int64
import shuttle.client.compiler.number.Int8
import shuttle.client.compiler.reference.BooleanReference
import shuttle.client.compiler.reference.ByteArrayReference
import shuttle.client.compiler.reference.ByteReference
import shuttle.client.compiler.reference.CharReference
import shuttle.client.compiler.reference.DoubleReference
import shuttle.client.compiler.reference.FloatReference
import shuttle.client.compiler.reference.IntReference
import shuttle.client.compiler.reference.LongReference
import shuttle.client.compiler.reference.NullableStringReference
import shuttle.client.compiler.reference.Reference.Argument
import shuttle.client.compiler.reference.Reference.Output
import shuttle.client.compiler.reference.ShortReference
import shuttle.client.compiler.reference.StringReference
import shuttle.client.imports.Import
import shuttle.client.invocable.Invocable
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

@BlockDsl
public interface BlockScope : LiteralScope {

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    public typealias ConstantProperty<P> = ReadOnlyProperty<Any?, P>

    public typealias MutableProperty<P> = ReadWriteProperty<Any?, P>

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    public fun Abort(resultCode: Int): Nothing

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <I, O> Invocable<I, O>.invoke(input: Argument<I>): Output<O>

    public operator fun <O> Invocable<Unit, O>.invoke(): Output<O>

    public operator fun <I> Invocable<I, Unit>.invoke(input: Argument<I>)

    public operator fun Invocable<Unit, Unit>.invoke()

    ///////////////////////////////////////////////////////////////////////////
    // Constant references
    ///////////////////////////////////////////////////////////////////////////

    public fun Constant(value: Boolean): ConstantProperty<BooleanReference>

    public fun Constant(value: Byte): ConstantProperty<ByteReference>

    public fun Constant(value: Short): ConstantProperty<ShortReference>

    public fun Constant(value: Int): ConstantProperty<IntReference>

    public fun Constant(value: Long): ConstantProperty<LongReference>

    public fun Constant(value: Float): ConstantProperty<FloatReference>

    public fun Constant(value: Double): ConstantProperty<DoubleReference>

    public fun Constant(value: Char): ConstantProperty<CharReference>

    public fun Constant(value: String): ConstantProperty<StringReference>

    public fun Constant(value: String?): ConstantProperty<NullableStringReference>

    public fun Constant(value: ByteArray): ConstantProperty<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Initialized references
    ///////////////////////////////////////////////////////////////////////////

    public fun Mutable(initialValue: Boolean): MutableProperty<BooleanReference>

    public interface BooleanProperty {

        public operator fun getValue(
            thisRef: Any?,
            property: KProperty<*>
        ): BooleanReference

        public operator fun setValue(
            thisRef: Any?,
            property: KProperty<*>,
            value: Evaluation
        )
    }

    public fun Mutable(initialValue: Byte): BooleanProperty

    public fun Mutable(initialValue: Short): MutableProperty<ShortReference>

    public fun Mutable(initialValue: Int): MutableProperty<IntReference>

    public fun Mutable(initialValue: Long): MutableProperty<LongReference>

    public fun Mutable(initialValue: Float): MutableProperty<FloatReference>

    public fun Mutable(initialValue: Double): MutableProperty<DoubleReference>

    public fun Mutable(initialValue: Char): MutableProperty<CharReference>

    public fun Mutable(initialValue: String): MutableProperty<StringReference>

    public fun Mutable(initialValue: String?): MutableProperty<NullableStringReference>

    public fun Mutable(initialValue: ByteArray): MutableProperty<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Uninitialized references
    ///////////////////////////////////////////////////////////////////////////

    public operator fun Evaluation.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<BooleanReference>

    public operator fun Expression<Evaluation>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<BooleanReference>

    public operator fun Int8.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteReference>

    public operator fun Int16.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ShortReference>

    public operator fun Int32.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<IntReference>

    public operator fun Int64.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<LongReference>

    public operator fun Float32.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<FloatReference>

    public operator fun Float64.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<DoubleReference>

    ///////////////////////////////////////////////////////////////////////////
    // Import reference
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <R> Import<R>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): R

    ///////////////////////////////////////////////////////////////////////////
    // Exception
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> Try(body: @BlockDsl BlockScope.() -> T): Try<T>

    ///////////////////////////////////////////////////////////////////////////
    // Control flows
    ///////////////////////////////////////////////////////////////////////////

    @IgnorableReturnValue
    public fun <T> If(
        evaluation: Evaluation,
        body: @BlockDsl BlockScope.() -> T
    ): If<T>

    @IgnorableReturnValue
    public fun <T> When(body: @BlockDsl WhenScope<T>.() -> Unit): Selection<T>

    public fun Do(body: @BlockDsl BlockScope.(Loop) -> Unit): Do

    public fun While(
        evaluation: Evaluation,
        body: @BlockDsl BlockScope.(Loop) -> Unit
    )

    public fun <T> For(
        enumerable: Enumerable<T>,
        body: @BlockDsl BlockScope.(loop: Loop, value: T) -> Unit
    )
}