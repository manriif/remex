@file:Suppress("FunctionName")

package shuttle.client.compiler.block

import shuttle.client.compiler.controlflow.Do
import shuttle.client.compiler.controlflow.If
import shuttle.client.compiler.controlflow.Loop
import shuttle.client.compiler.controlflow.When
import shuttle.client.compiler.evaluation.Evaluatable
import shuttle.client.compiler.exception.Try
import shuttle.client.primitives.BooleanPrimitive
import shuttle.client.primitives.ByteArrayPrimitive
import shuttle.client.primitives.BytePrimitive
import shuttle.client.primitives.CharPrimitive
import shuttle.client.primitives.DoublePrimitive
import shuttle.client.primitives.FloatPrimitive
import shuttle.client.primitives.IntPrimitive
import shuttle.client.primitives.LongPrimitive
import shuttle.client.primitives.NullableStringPrimitive
import shuttle.client.primitives.ShortPrimitive
import shuttle.client.primitives.StringPrimitive
import shuttle.client.compiler.references.ReadOnlyVariableProperty
import shuttle.client.compiler.references.ReadWriteVariableProperty
import shuttle.client.compiler.references.Reference.Argument
import shuttle.client.compiler.references.Reference.Output
import shuttle.client.invocable.Invocable

@BlockDsl
public interface BlockScope {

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

    public typealias ValProp<P> = ReadOnlyVariableProperty<P>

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

    public typealias VarProp<T> = ReadWriteVariableProperty<T>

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
    // Exception
    ///////////////////////////////////////////////////////////////////////////

    public fun Try(body: @BlockDsl BlockScope.() -> Unit): Try

    ///////////////////////////////////////////////////////////////////////////
    // Control flows
    ///////////////////////////////////////////////////////////////////////////

    @IgnorableReturnValue
    public fun If(
        evaluatable: Evaluatable,
        body: @BlockDsl BlockScope.() -> Unit
    ): If

    public fun When(body: @BlockDsl When.() -> When.Else)

    public fun For(
        body: @BlockDsl BlockScope.(Loop) -> Unit
    )

    public fun While(
        evaluatable: Evaluatable,
        body: @BlockDsl BlockScope.(Loop) -> Unit
    )

    public fun Do(body: @BlockDsl BlockScope.(Loop) -> Unit): Do
}