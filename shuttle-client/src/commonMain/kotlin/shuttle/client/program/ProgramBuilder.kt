package shuttle.client.program

import shuttle.client.compiler.variables.ReadOnlyVariableProperty
import shuttle.client.compiler.variables.ReadWriteVariableProperty
import shuttle.client.compiler.variables.Variable
import shuttle.client.export.Export
import shuttle.client.import.Import
import shuttle.client.invocable.Invocable
import shuttle.client.proxy.HasProxyApi
import kotlin.reflect.KProperty

@Suppress("FunctionName")
public interface ProgramBuilder<Api> : HasProxyApi<Api> {
    
    public typealias ResolvableVar<T> = Variable.Resolvable<T>
    public typealias ResolvedVar<T> = Variable.Resolved<T>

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
    ): ResolvableVar<T>

    public operator fun <T> Import.Resolved<T>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<T>

    public operator fun Import.Resolved<Byte>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<Byte>

    public operator fun Import.Resolved<Short>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<Short>

    public operator fun Import.Resolved<Int>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<Int>

    public operator fun Import.Resolved<Long>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<Long>

    public operator fun Import.Resolved<Float>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<Float>

    public operator fun Import.Resolved<Double>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<Double>

    public operator fun Import.Resolved<Char>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<Char>

    public operator fun Import.Resolved<String>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<String>

    public operator fun Import.Resolved<String?>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<String?>

    public operator fun Import.Resolved<ByteArray>.getValue(
        thisRef: Any?,
        property: KProperty<*>
    ): ResolvedVar<ByteArray>

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <I, O> Invocable<I, O>.invoke(input: ResolvableVar<I>): ResolvableVar<O>

    public operator fun <O> Invocable<Unit, O>.invoke(): ResolvableVar<O>

    public operator fun <I> Invocable<I, Unit>.invoke(input: ResolvableVar<I>)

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

    public fun <T> Variable<T>.export(): Export<T>
}