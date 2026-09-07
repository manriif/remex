package shuttle.client.program

import shuttle.client.compiler.controlflow.Do
import shuttle.client.compiler.controlflow.If
import shuttle.client.compiler.controlflow.Loop
import shuttle.client.compiler.controlflow.When
import shuttle.client.compiler.evaluation.Evaluation
import shuttle.client.compiler.exception.Caught
import shuttle.client.compiler.exception.Try
import shuttle.client.compiler.references.ReadOnlyVariableProperty
import shuttle.client.compiler.references.ReadWriteVariableProperty
import shuttle.client.compiler.references.Reference.Argument
import shuttle.client.compiler.references.Reference.Exportable
import shuttle.client.compiler.references.Reference.Output
import shuttle.client.compiler.references.Reference.Readable
import shuttle.client.exports.Export
import shuttle.client.imports.Import
import shuttle.client.invocable.Invocable
import shuttle.client.proxy.HasProxyApi
import kotlin.reflect.KProperty

@Suppress("FunctionName")
public interface ProgramBuilder<Api> : HasProxyApi<Api> {

    ///////////////////////////////////////////////////////////////////////////
    // Import / Export
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <T> Import<T>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Readable<T>

    public fun <T> Exportable<T>.export(): Export<T>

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

    public typealias ValProp<T> = ReadOnlyVariableProperty<T>

    public fun Val(value: Boolean): ValProp<Boolean>

    public fun Val(value: Byte): ValProp<Byte>

    public fun Val(value: Short): ValProp<Short>

    public fun Val(value: Int): ValProp<Int>

    public fun Val(value: Long): ValProp<Long>

    public fun Val(value: Float): ValProp<Float>

    public fun Val(value: Double): ValProp<Double>

    public fun Val(value: Char): ValProp<Char>

    public fun Val(value: String): ValProp<String>

    public fun Val(value: String?): ValProp<String?>

    public fun Val(value: ByteArray): ValProp<ByteArray>

    ///////////////////////////////////////////////////////////////////////////
    // Initialized local references
    ///////////////////////////////////////////////////////////////////////////

    public typealias VarProp<T> = ReadWriteVariableProperty<T>

    public fun Var(initialValue: Boolean): VarProp<Boolean>

    public fun Var(initialValue: Byte): VarProp<Byte>

    public fun Var(initialValue: Short): VarProp<Short>

    public fun Var(initialValue: Int): VarProp<Int>

    public fun Var(initialValue: Long): VarProp<Long>

    public fun Var(initialValue: Float): VarProp<Float>

    public fun Var(initialValue: Double): VarProp<Double>

    public fun Var(initialValue: Char): VarProp<Char>

    public fun Var(initialValue: String): VarProp<String>

    public fun Var(initialValue: String?): VarProp<String?>

    public fun Var(initialValue: ByteArray): VarProp<ByteArray>

    ///////////////////////////////////////////////////////////////////////////
    // Exception
    ///////////////////////////////////////////////////////////////////////////

    public fun Try(block: () -> Unit): Try

    ///////////////////////////////////////////////////////////////////////////
    // Control flow
    ///////////////////////////////////////////////////////////////////////////

    @IgnorableReturnValue
    public fun Do(block: () -> Unit): Do

    public fun While(
        evaluation: Evaluation,
        block: Loop.() -> Unit
    )

    public fun For(
        block: Loop.() -> Unit
    )

    @IgnorableReturnValue
    public fun If(
        evaluation: Evaluation,
        block: () -> Unit
    ): If

    public fun When(block: When.() -> When.Else)

    /**
     * Terminates the program execution.
     */
    public fun Return(): Nothing
}