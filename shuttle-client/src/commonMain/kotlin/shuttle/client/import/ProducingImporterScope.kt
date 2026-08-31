package shuttle.client.import

import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ProducingImporterScope<Input>(private val pullMap: PullMap<Input>):
    Importer.Scope<Input>,
    UnsafeCloseableScope() {

    override fun <T> import(property: KProperty1<Input, T>) =
        notClosed { ProducingResolvableImport(property) }
    
    private fun <T> importResolved(property: KProperty1<Input, T>, type: ValueType<T>) =
        notClosed { ProducingImport(pullMap, property, type) }

    override fun import(property: KProperty1<Input, Boolean>) =
        importResolved(property, ValueType.OfBoolean)

    override fun import(property: KProperty1<Input, Byte>) =
        importResolved(property, ValueType.OfByte)

    override fun import(property: KProperty1<Input, Short>) =
        importResolved(property, ValueType.OfShort)

    override fun import(property: KProperty1<Input, Int>) =
        importResolved(property, ValueType.OfInt)

    override fun import(property: KProperty1<Input, Long>) =
        importResolved(property, ValueType.OfLong)

    override fun import(property: KProperty1<Input, Float>) =
        importResolved(property, ValueType.OfFloat)

    override fun import(property: KProperty1<Input, Double>) =
        importResolved(property, ValueType.OfDouble)

    override fun import(property: KProperty1<Input, Char>) =
        importResolved(property, ValueType.OfChar)

    override fun import(property: KProperty1<Input, String>) =
        importResolved(property, ValueType.OfString)

    override fun import(property: KProperty1<Input, String?>) =
        importResolved(property, ValueType.OfNullableString)

    override fun import(property: KProperty1<Input, ByteArray>) =
        importResolved(property, ValueType.OfByteArray)
}