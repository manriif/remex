package shuttle.client.imports

import shuttle.client.compiler.references.Reference
import shuttle.closeable.UnsafeCloseableScope
import shuttle.descriptor.TypedProperty
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ImporterScope<Input>(private val resolver: Importer<Input>) :
    ImportMapper.Scope<Input>,
    UnsafeCloseableScope() {

    override fun <T> import(property: KProperty1<Input, T>): Reference.Input<T> =
        resolver.import(property)

    override fun import(property: KProperty1<Input, Boolean>) =
        resolver.import(TypedProperty(property, ValueType.OfBoolean))

    override fun import(property: KProperty1<Input, Byte>) =
        resolver.import(TypedProperty(property, ValueType.OfByte))

    override fun import(property: KProperty1<Input, Short>) =
        resolver.import(TypedProperty(property, ValueType.OfShort))

    override fun import(property: KProperty1<Input, Int>) =
        resolver.import(TypedProperty(property, ValueType.OfInt))

    override fun import(property: KProperty1<Input, Long>) =
        resolver.import(TypedProperty(property, ValueType.OfLong))

    override fun import(property: KProperty1<Input, Float>) =
        resolver.import(TypedProperty(property, ValueType.OfFloat))

    override fun import(property: KProperty1<Input, Double>) =
        resolver.import(TypedProperty(property, ValueType.OfDouble))

    override fun import(property: KProperty1<Input, Char>) =
        resolver.import(TypedProperty(property, ValueType.OfChar))

    override fun import(property: KProperty1<Input, String>) =
        resolver.import(TypedProperty(property, ValueType.OfString))

    override fun import(property: KProperty1<Input, String?>) =
        resolver.import(TypedProperty(property, ValueType.OfNullableString))

    override fun import(property: KProperty1<Input, ByteArray>) =
        resolver.import(TypedProperty(property, ValueType.OfByteArray))
}