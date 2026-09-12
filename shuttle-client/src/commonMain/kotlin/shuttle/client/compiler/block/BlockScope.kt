@file:Suppress("FunctionName")

package shuttle.client.compiler.block

import shuttle.client.compiler.controlflow.Do
import shuttle.client.compiler.controlflow.If
import shuttle.client.compiler.controlflow.Loop
import shuttle.client.compiler.controlflow.When
import shuttle.client.compiler.enumerables.Enumerable
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.exception.Try
import shuttle.client.compiler.numbers.Numeric.Float32
import shuttle.client.compiler.numbers.Numeric.Float64
import shuttle.client.compiler.numbers.Numeric.Int16
import shuttle.client.compiler.numbers.Numeric.Int32
import shuttle.client.compiler.numbers.Numeric.Int64
import shuttle.client.compiler.numbers.Numeric.Int8
import shuttle.client.compiler.primitives.BooleanPrimitive
import shuttle.client.compiler.primitives.ByteArrayPrimitive
import shuttle.client.compiler.primitives.BytePrimitive
import shuttle.client.compiler.primitives.CharPrimitive
import shuttle.client.compiler.primitives.DoublePrimitive
import shuttle.client.compiler.primitives.FloatPrimitive
import shuttle.client.compiler.primitives.IntPrimitive
import shuttle.client.compiler.primitives.LongPrimitive
import shuttle.client.compiler.primitives.NullableStringPrimitive
import shuttle.client.compiler.primitives.ShortPrimitive
import shuttle.client.compiler.primitives.StringPrimitive
import shuttle.client.compiler.references.Reference.Argument
import shuttle.client.compiler.references.Reference.Output
import shuttle.client.imports.Import
import shuttle.client.invocable.Invocable
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

@BlockDsl
public interface BlockScope {

    ///////////////////////////////////////////////////////////////////////////
    // Properties
    ///////////////////////////////////////////////////////////////////////////

    public typealias ValProp<P> = ReadOnlyProperty<Any?, P>

    public typealias VarProp<P> = ReadWriteProperty<Any?, P>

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
    // Constant global references
    ///////////////////////////////////////////////////////////////////////////

    public fun Val(value: Boolean): ValProp<BooleanPrimitive>

    public fun Val(value: Byte): ValProp<BytePrimitive>

    public fun Val(value: Short): ValProp<ShortPrimitive>

    public fun Val(value: Int): ValProp<IntPrimitive>

    public fun Val(value: Long): ValProp<LongPrimitive>

    public fun Val(value: Float): ValProp<FloatPrimitive>

    public fun Val(value: Double): ValProp<DoublePrimitive>

    public fun Val(value: Char): ValProp<CharPrimitive>

    public fun Val(value: String): ValProp<StringPrimitive>

    public fun Val(value: String?): ValProp<NullableStringPrimitive>

    public fun Val(value: ByteArray): ValProp<ByteArrayPrimitive>

    ///////////////////////////////////////////////////////////////////////////
    // Initialized local references
    ///////////////////////////////////////////////////////////////////////////

    public fun Var(initialValue: Boolean): VarProp<BooleanPrimitive>

    public fun Var(initialValue: Byte): VarProp<BytePrimitive>

    public fun Var(initialValue: Short): VarProp<ShortPrimitive>

    public fun Var(initialValue: Int): VarProp<IntPrimitive>

    public fun Var(initialValue: Long): VarProp<LongPrimitive>

    public fun Var(initialValue: Float): VarProp<FloatPrimitive>

    public fun Var(initialValue: Double): VarProp<DoublePrimitive>

    public fun Var(initialValue: Char): VarProp<CharPrimitive>

    public fun Var(initialValue: String): VarProp<StringPrimitive>

    public fun Var(initialValue: String?): VarProp<NullableStringPrimitive>

    public fun Var(initialValue: ByteArray): VarProp<ByteArrayPrimitive>

    ///////////////////////////////////////////////////////////////////////////
    // Uninitialized local references
    ///////////////////////////////////////////////////////////////////////////

    public operator fun Evaluation.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<BooleanPrimitive>

    public operator fun Int8.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<BytePrimitive>

    public operator fun Int16.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<ShortPrimitive>

    public operator fun Int32.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<IntPrimitive>

    public operator fun Int64.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<LongPrimitive>

    public operator fun Float32.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<FloatPrimitive>

    public operator fun Float64.provideDelegate(
        thisRef: Any?,
        property: KProperty<*>
    ): VarProp<DoublePrimitive>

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

    public fun Try(body: @BlockDsl BlockScope.() -> Unit): Try

    ///////////////////////////////////////////////////////////////////////////
    // Control flows
    ///////////////////////////////////////////////////////////////////////////

    @IgnorableReturnValue
    public fun If(
        evaluation: Evaluation,
        body: @BlockDsl BlockScope.() -> Unit
    ): If

    public fun When(body: @BlockDsl When.() -> When.Else)

    public fun Do(body: @BlockDsl BlockScope.(Loop) -> Unit): Do

    public fun While(
        evaluation: Evaluation,
        body: @BlockDsl BlockScope.(Loop) -> Unit
    )

    public fun <T> For(
        enumerable: Enumerable<T>,
        body: @BlockDsl BlockScope.(loop: Loop, value: Argument<T>) -> Unit
    )
}