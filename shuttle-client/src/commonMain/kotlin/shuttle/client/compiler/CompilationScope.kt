package shuttle.client.compiler

import shuttle.client.invocable.Invocable
import shuttle.client.compiler.references.Reference
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty1

public interface CompilationScope<Imports> {

    ///////////////////////////////////////////////////////////////////////////
    // Aliases
    ///////////////////////////////////////////////////////////////////////////

    public typealias ReadWriteVarProp<T> = ReadWriteProperty<Any?, Reference.Variable<T>>

    ///////////////////////////////////////////////////////////////////////////
    // Local references
    ///////////////////////////////////////////////////////////////////////////

    public fun declare(initialValue: Boolean): ReadWriteVarProp<Boolean>

    public fun declare(initialValue: Byte): ReadWriteVarProp<Byte>

    public fun declare(initialValue: Short): ReadWriteVarProp<Short>

    public fun declare(initialValue: Int): ReadWriteVarProp<Int>

    public fun declare(initialValue: Long): ReadWriteVarProp<Long>

    public fun declare(initialValue: Float): ReadWriteVarProp<Float>

    public fun declare(initialValue: Double): ReadWriteVarProp<Double>

    public fun declare(initialValue: ByteArray): ReadWriteVarProp<ByteArray>

    public fun declare(initialValue: String): ReadWriteVarProp<String>

    public fun declare(initialValue: String?): ReadWriteVarProp<String?>

    ///////////////////////////////////////////////////////////////////////////
    // Import references
    ///////////////////////////////////////////////////////////////////////////

    public fun <T> declare(property: KProperty1<Imports, T>): Reference.Resolvable<T>

    public fun declare(property: KProperty1<Imports, Boolean>): ReadWriteVarProp<Boolean>

    public fun declare(property: KProperty1<Imports, Byte>): ReadWriteVarProp<Byte>

    public fun declare(property: KProperty1<Imports, Short>): ReadWriteVarProp<Short>

    public fun declare(property: KProperty1<Imports, Int>): ReadWriteVarProp<Int>

    public fun declare(property: KProperty1<Imports, Long>): ReadWriteVarProp<Long>

    public fun declare(property: KProperty1<Imports, Float>): ReadWriteVarProp<Float>

    public fun declare(property: KProperty1<Imports, Double>): ReadWriteVarProp<Double>

    public fun declare(property: KProperty1<Imports, ByteArray>): ReadWriteVarProp<ByteArray>

    public fun declare(property: KProperty1<Imports, String>): ReadWriteVarProp<String>

    public fun declare(property: KProperty1<Imports, String?>): ReadWriteVarProp<String?>

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <I, E> Invocable<I, E>.invoke(reference: Reference<I>): Reference<E>

    public operator fun <E> Invocable<Unit, E>.invoke(): Reference<E>

    public operator fun <I> Invocable<I, Unit>.invoke(reference: Reference<I>)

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
}