package shuttle.client.program

import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KMutableProperty1
import kotlin.reflect.KProperty1

public interface FrameScope<Imports, Exports> {

    public typealias ReadableVariable<T> = ReadOnlyProperty<Any?, Variable<T>>

    public typealias WritableVariable<T> = ReadWriteProperty<Any?, Variable<T>>

    ///////////////////////////////////////////////////////////////////////////
    // Local variables
    ///////////////////////////////////////////////////////////////////////////

    public fun declare(init: Boolean): WritableVariable<Boolean>

    public fun declare(init: Byte): WritableVariable<Byte>

    public fun declare(init: Short): WritableVariable<Short>

    public fun declare(init: Int): WritableVariable<Int>

    public fun declare(init: Long): WritableVariable<Long>

    public fun declare(init: Float): WritableVariable<Float>

    public fun declare(init: Double): WritableVariable<Double>

    public fun declare(init: ByteArray): WritableVariable<ByteArray>

    public fun declare(init: String): WritableVariable<String>

    public fun declare(init: String?): WritableVariable<String?>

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