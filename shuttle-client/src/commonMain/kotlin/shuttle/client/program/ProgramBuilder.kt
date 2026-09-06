package shuttle.client.program

import shuttle.client.compiler.references.ReadOnlyVariableProperty
import shuttle.client.compiler.references.ReadWriteVariableProperty
import shuttle.client.compiler.references.Reference
import shuttle.client.compiler.references.Reference.Resolved
import shuttle.client.compiler.references.Reference.Resolvable
import shuttle.client.compiler.references.Reference.Traversable
import shuttle.client.compiler.references.Reference.Readable
import shuttle.client.exports.Export
import shuttle.client.imports.Import
import shuttle.client.invocable.Invocable
import shuttle.client.proxy.HasProxyApi
import kotlin.reflect.KProperty

@Suppress("FunctionName")
public interface ProgramBuilder<Api> : HasProxyApi<Api> {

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
    // Initialized global references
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
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <T> Import.Resolvable<T>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Resolvable<T>

    public operator fun <T> Import.Resolved<T>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): Readable<T>

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <I, O> Invocable<I, O>.invoke(input: Traversable<I>): Resolved<O>

    public operator fun <O> Invocable<Unit, O>.invoke(): Resolved<O>

    public operator fun <I> Invocable<I, Unit>.invoke(input: Traversable<I>)

    public operator fun Invocable<Unit, Unit>.invoke()

    ///////////////////////////////////////////////////////////////////////////
    // Control flows
    ///////////////////////////////////////////////////////////////////////////

    ///////////////////////////////////////////////////////////////////////////
    // Runtime
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Terminates the program execution.
     */
    public fun exit(): Nothing

    ///////////////////////////////////////////////////////////////////////////
    // Export
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> Reference<T>.export(): Export<T>
}