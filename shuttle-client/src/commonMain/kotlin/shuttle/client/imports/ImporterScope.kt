package shuttle.client.imports

import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ImporterScope<Input>(private val resolver: ImportResolver<*, Input>) :
    Importer.Scope<Input>,
    UnsafeCloseableScope() {

    override fun <T> import(property: KProperty1<Input, T>): Import.Resolvable<T> =
        resolver.import(property)

    override fun import(property: KProperty1<Input, Boolean>) =
        resolver.import(property, ValueType.OfBoolean)

    override fun import(property: KProperty1<Input, Byte>) =
        resolver.import(property, ValueType.OfByte)

    override fun import(property: KProperty1<Input, Short>) =
        resolver.import(property, ValueType.OfShort)

    override fun import(property: KProperty1<Input, Int>) =
        resolver.import(property, ValueType.OfInt)

    override fun import(property: KProperty1<Input, Long>) =
        resolver.import(property, ValueType.OfLong)

    override fun import(property: KProperty1<Input, Float>) =
        resolver.import(property, ValueType.OfFloat)

    override fun import(property: KProperty1<Input, Double>) =
        resolver.import(property, ValueType.OfDouble)

    override fun import(property: KProperty1<Input, Char>) =
        resolver.import(property, ValueType.OfChar)

    override fun import(property: KProperty1<Input, String>) =
        resolver.import(property, ValueType.OfString)

    override fun import(property: KProperty1<Input, String?>) =
        resolver.import(property, ValueType.OfNullableString)

    override fun import(property: KProperty1<Input, ByteArray>) =
        resolver.import(property, ValueType.OfByteArray)
}