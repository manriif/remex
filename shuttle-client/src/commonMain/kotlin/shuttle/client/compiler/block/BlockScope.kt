@file:Suppress("FunctionName")

package shuttle.client.compiler.block

import shuttle.client.compiler.array.ByteArrayReference
import shuttle.client.compiler.char.CharReference
import shuttle.client.compiler.expression.Expression
import shuttle.client.compiler.controlflow.exception.Try
import shuttle.client.compiler.controlflow.iteration.Do
import shuttle.client.compiler.controlflow.iteration.Loop
import shuttle.client.compiler.controlflow.selection.If
import shuttle.client.compiler.controlflow.selection.Selection
import shuttle.client.compiler.controlflow.selection.WhenScope
import shuttle.client.compiler.enumeration.Enumerable
import shuttle.client.compiler.evaluation.BooleanReference
import shuttle.client.compiler.literal.LiteralScope
import shuttle.client.compiler.number.ByteReference
import shuttle.client.compiler.number.DoubleReference
import shuttle.client.compiler.number.FloatReference
import shuttle.client.compiler.number.IntReference
import shuttle.client.compiler.number.LongReference
import shuttle.client.compiler.number.ShortReference
import shuttle.client.compiler.reference.Reference
import shuttle.client.compiler.reference.Reference.Output
import shuttle.client.compiler.string.NullableStringReference
import shuttle.client.compiler.string.StringReference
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

    public operator fun <I, O> Invocable<I, O>.invoke(input: Reference<I>): Output<O>

    public operator fun <O> Invocable<Unit, O>.invoke(): Output<O>

    public operator fun <I> Invocable<I, Unit>.invoke(input: Reference<I>)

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

    public fun Mutable(initialValue: Byte): MutableProperty<ByteReference>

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
    // Uninitialized references from another reference
    ///////////////////////////////////////////////////////////////////////////

    public operator fun BooleanReference.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<BooleanReference>

    public operator fun ByteReference.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteReference>

    public operator fun ShortReference.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ShortReference>

    public operator fun IntReference.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<IntReference>

    public operator fun LongReference.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<LongReference>

    public operator fun FloatReference.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<FloatReference>

    public operator fun DoubleReference.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<DoubleReference>

    public operator fun StringReference.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<StringReference>

    public operator fun NullableStringReference.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<NullableStringReference>

    public operator fun ByteArrayReference.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Uninitialized references from an expression
    ///////////////////////////////////////////////////////////////////////////

    public operator fun Expression<BooleanReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<BooleanReference>

    public operator fun Expression<ByteReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteReference>

    public operator fun Expression<ShortReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ShortReference>

    public operator fun Expression<IntReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<IntReference>

    public operator fun Expression<LongReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<LongReference>

    public operator fun Expression<FloatReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<FloatReference>

    public operator fun Expression<DoubleReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<DoubleReference>

    public operator fun Expression<StringReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<StringReference>

    public operator fun Expression<NullableStringReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<NullableStringReference>

    public operator fun Expression<ByteArrayReference>.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): MutableProperty<ByteArrayReference>

    ///////////////////////////////////////////////////////////////////////////
    // Import reference
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <R> Import<R>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): R

    ///////////////////////////////////////////////////////////////////////////
    // Control flows
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> Try(body: @BlockDsl BlockScope.() -> T): Try<T>

    @IgnorableReturnValue
    public fun <T> If(
        evaluation: BooleanReference,
        body: @BlockDsl BlockScope.() -> T
    ): If<T>

    @IgnorableReturnValue
    public fun <T> When(body: @BlockDsl WhenScope<T>.() -> Unit): Selection<T>

    public fun Do(body: @BlockDsl BlockScope.(Loop) -> Unit): Do

    public fun While(
        evaluation: BooleanReference,
        body: @BlockDsl BlockScope.(Loop) -> Unit
    )

    public fun <T> For(
        enumerable: Enumerable<T>,
        body: @BlockDsl BlockScope.(loop: Loop, value: T) -> Unit
    )
}