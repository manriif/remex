package shuttle.client.compiler

import shuttle.client.invocable.Invocable
import shuttle.client.reference.Reference
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KProperty1

public sealed interface ProgramScope<Imports, Exports> {

    ///////////////////////////////////////////////////////////////////////////
    // Aliases
    ///////////////////////////////////////////////////////////////////////////

    public typealias ReadOnlyResProp<T> = ReadOnlyProperty<Any?, Reference.Resolvable<T>>
    public typealias ReadWriteResProp<T> = ReadWriteProperty<Any?, Reference.Resolvable<T>>

    public typealias ReadOnlyVarProp<T> = ReadOnlyProperty<Any?, Reference.Variable<T>>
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

    public fun imports(): ReadOnlyResProp<Imports>

    public fun <T> declare(property: KProperty1<Imports, T>): ReadOnlyResProp<T>

    public fun declare(property: KProperty1<Imports, Boolean>): ReadOnlyVarProp<Boolean>

    public fun declare(property: KProperty1<Imports, Byte>): ReadOnlyVarProp<Byte>

    public fun declare(property: KProperty1<Imports, Short>): ReadOnlyVarProp<Short>

    public fun declare(property: KProperty1<Imports, Int>): ReadOnlyVarProp<Int>

    public fun declare(property: KProperty1<Imports, Long>): ReadOnlyVarProp<Long>

    public fun declare(property: KProperty1<Imports, Float>): ReadOnlyVarProp<Float>

    public fun declare(property: KProperty1<Imports, Double>): ReadOnlyVarProp<Double>

    public fun declare(property: KProperty1<Imports, ByteArray>): ReadOnlyVarProp<ByteArray>

    public fun declare(property: KProperty1<Imports, String>): ReadOnlyVarProp<String>

    public fun declare(property: KProperty1<Imports, String?>): ReadOnlyVarProp<String?>

    ///////////////////////////////////////////////////////////////////////////
    // Export references
    ///////////////////////////////////////////////////////////////////////////

    public fun exports(): ReadWriteResProp<Exports>

    public fun <T> declare(property: KMutableProperty1<Exports, T>): ReadWriteResProp<T>

    public fun declare(property: KMutableProperty1<Exports, Boolean>): ReadWriteVarProp<Boolean>

    public fun declare(property: KMutableProperty1<Exports, Byte>): ReadWriteVarProp<Byte>

    public fun declare(property: KMutableProperty1<Exports, Short>): ReadWriteVarProp<Short>

    public fun declare(property: KMutableProperty1<Exports, Int>): ReadWriteVarProp<Int>

    public fun declare(property: KMutableProperty1<Exports, Long>): ReadWriteVarProp<Long>

    public fun declare(property: KMutableProperty1<Exports, Float>): ReadWriteVarProp<Float>

    public fun declare(property: KMutableProperty1<Exports, Double>): ReadWriteVarProp<Double>

    public fun declare(property: KMutableProperty1<Exports, ByteArray>): ReadWriteVarProp<ByteArray>

    public fun declare(property: KMutableProperty1<Exports, String>): ReadWriteVarProp<String>

    public fun declare(property: KMutableProperty1<Exports, String?>): ReadWriteVarProp<String?>

    ///////////////////////////////////////////////////////////////////////////
    // Invocation
    ///////////////////////////////////////////////////////////////////////////

    public operator fun <I, E> Invocable<I, E>.invoke(imports: Reference<I>): Reference<E>

    public operator fun <I> Invocable<I, Unit>.invoke(imports: Reference<I>)

    public operator fun <E> Invocable<Unit, E>.invoke(): Reference<E>

    public operator fun Invocable<Unit, Unit>.invoke()

    ///////////////////////////////////////////////////////////////////////////
    // Control flows
    ///////////////////////////////////////////////////////////////////////////
}