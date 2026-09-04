package shuttle.client.imports

import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ConsumingImporterScope<Input>(private val ):
    ImportResolver.Scope<Input>,
    UnsafeCloseableScope() {

    override fun <T> import(resolver: ImportResolver<Input, T>) =
        notClosed { ResolvableImport(property) }
    
    private fun <T> importResolved(property: KProperty1<Input, T>, type: ValueType<T>) =
        notClosed { ConsumingImport(pullMap, property, type) }

    override fun import(resolver: ImportResolver<Input, Boolean>) =
        importResolved(resolver, ValueType.OfBoolean)

    override fun import(resolver: ImportResolver<Input, Byte>) =
        importResolved(property, ValueType.OfByte)

    override fun import(resolver: ImportResolver<Input, Short>) =
        importResolved(property, ValueType.OfShort)

    override fun import(resolver: ImportResolver<Input, Int>) =
        importResolved(property, ValueType.OfInt)

    override fun import(resolver: ImportResolver<Input, Long>) =
        importResolved(property, ValueType.OfLong)

    override fun import(resolver: ImportResolver<Input, Float>) =
        importResolved(property, ValueType.OfFloat)

    override fun import(resolver: ImportResolver<Input, Double>) =
        importResolved(property, ValueType.OfDouble)

    override fun import(resolver: ImportResolver<Input, Char>) =
        importResolved(property, ValueType.OfChar)

    override fun import(resolver: ImportResolver<Input, String>) =
        importResolved(property, ValueType.OfString)

    override fun import(resolver: ImportResolver<Input, String?>) =
        importResolved(property, ValueType.OfNullableString)

    override fun import(resolver: ImportResolver<Input, ByteArray>) =
        importResolved(property, ValueType.OfByteArray)
}