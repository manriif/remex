package shuttle.client.program

import shuttle.client.program.variable.Variable
import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KProperty1

public sealed interface ProgramScope<Imports, Exports> {

    public typealias ReadableVariable<T> = ReadOnlyProperty<ProgramScope<*, *>, Variable<T>>

    public typealias WritableVariable<T> = ReadWriteProperty<ProgramScope<*, *>, Variable<T>>

    ///////////////////////////////////////////////////////////////////////////
    // Local variables
    ///////////////////////////////////////////////////////////////////////////

    public fun declare(initialValue: Boolean): WritableVariable<Boolean>

    public fun declare(initialValue: Byte): WritableVariable<Byte>

    public fun declare(initialValue: Short): WritableVariable<Short>

    public fun declare(initialValue: Int): WritableVariable<Int>

    public fun declare(initialValue: Long): WritableVariable<Long>

    public fun declare(initialValue: Float): WritableVariable<Float>

    public fun declare(initialValue: Double): WritableVariable<Double>

    public fun declare(initialValue: ByteArray): WritableVariable<ByteArray>

    public fun declare(initialValue: String): WritableVariable<String>

    public fun declare(initialValue: String?): WritableVariable<String?>

    ///////////////////////////////////////////////////////////////////////////
    // Import variables
    ///////////////////////////////////////////////////////////////////////////

    public fun declare(property: KProperty1<Imports, Boolean>): ReadableVariable<Boolean>

    public fun declare(property: KProperty1<Imports, Byte>): ReadableVariable<Byte>

    public fun declare(property: KProperty1<Imports, Short>): ReadableVariable<Short>

    public fun declare(property: KProperty1<Imports, Int>): ReadableVariable<Int>

    public fun declare(property: KProperty1<Imports, Long>): ReadableVariable<Long>

    public fun declare(property: KProperty1<Imports, Float>): ReadableVariable<Float>

    public fun declare(property: KProperty1<Imports, Double>): ReadableVariable<Double>

    public fun declare(property: KProperty1<Imports, ByteArray>): ReadableVariable<ByteArray>

    public fun declare(property: KProperty1<Imports, String>): ReadableVariable<String>

    public fun declare(property: KProperty1<Imports, String?>): ReadableVariable<String?>

    public fun <T> declare(import: KProperty1<Imports, T>): ReadableVariable<T>

    ///////////////////////////////////////////////////////////////////////////
    // Export variables
    ///////////////////////////////////////////////////////////////////////////

    public fun declare(property: KMutableProperty1<Exports, Boolean>): WritableVariable<Boolean>

    public fun declare(property: KMutableProperty1<Exports, Byte>): WritableVariable<Byte>

    public fun declare(property: KMutableProperty1<Exports, Short>): WritableVariable<Short>

    public fun declare(property: KMutableProperty1<Exports, Int>): WritableVariable<Int>

    public fun declare(property: KMutableProperty1<Exports, Long>): WritableVariable<Long>

    public fun declare(property: KMutableProperty1<Exports, Float>): WritableVariable<Float>

    public fun declare(property: KMutableProperty1<Exports, Double>): WritableVariable<Double>

    public fun declare(property: KMutableProperty1<Exports, ByteArray>): WritableVariable<ByteArray>

    public fun declare(property: KMutableProperty1<Exports, String>): WritableVariable<String>

    public fun declare(property: KMutableProperty1<Exports, String?>): WritableVariable<String?>

    public fun <T> declare(export: KMutableProperty1<Exports, T>): WritableVariable<T>

    ///////////////////////////////////////////////////////////////////////////
    // Control flow
    ///////////////////////////////////////////////////////////////////////////
}