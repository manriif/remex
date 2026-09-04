package shuttle.client.imports

import shuttle.client.named.NamedInstance
import shuttle.closeable.UnsafeCloseableScope
import shuttle.codec.Descriptor
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class ImportDescriptorScope<Input>(
    private val resolver: ImportResolver<Input>,
    private val imports: MutableList<NamedInstance<ResolvedImport<Input, *>>
) : Descriptor.Scope<Input>,
    UnsafeCloseableScope() {

    private fun <T> import(
        property: KProperty1<Input, T>,
        type: ValueType<T>,
    ) {
        imports.add(resolver.import(property, type))
    }

    override fun declare(property: KProperty1<Input, Boolean>) =
        import(property, ValueType.OfBoolean)

    override fun declare(property: KProperty1<Input, Byte>) =
        import(property, ValueType.OfByte)

    override fun declare(property: KProperty1<Input, Short>) =
        import(property, ValueType.OfShort)

    override fun declare(property: KProperty1<Input, Int>) =
        import(property, ValueType.OfInt)

    override fun declare(property: KProperty1<Input, Long>) =
        import(property, ValueType.OfLong)

    override fun declare(property: KProperty1<Input, Float>) =
        import(property, ValueType.OfFloat)

    override fun declare(property: KProperty1<Input, Double>) =
        import(property, ValueType.OfDouble)

    override fun declare(property: KProperty1<Input, Char>) =
        import(property, ValueType.OfChar)

    override fun declare(property: KProperty1<Input, String>) =
        import(property, ValueType.OfString)

    override fun declare(property: KProperty1<Input, String?>) =
        import(property, ValueType.OfNullableString)

    override fun declare(property: KProperty1<Input, ByteArray>) =
        import(property, ValueType.OfByteArray)
}