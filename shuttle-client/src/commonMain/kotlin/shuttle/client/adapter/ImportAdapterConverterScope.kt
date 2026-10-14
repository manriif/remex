package shuttle.client.adapter

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.compiler.variable.PullOperand
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReferenceImpl
import shuttle.client.dsl.reference.PrimitiveReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1
import shuttle.client.dsl.reference.OptionalReference as Optional

internal class ImportAdapterConverterScope<Input>(
    private val registry: VariableRegistry,
    private val entries: MutableCollection<ImportEntry<Input, *>>
) : ImportAdapter.ConverterScope<Input>,
    UnsafeCloseableScope() {

    private val registeredProperties = mutableSetOf<KProperty1<Input, *>>()

    private inline fun <T, R> createImport(
        property: KProperty1<Input, T>,
        valueType: ValueType<T>,
        block: (Operand) -> R
    ): R = notClosed {
        check(registeredProperties.add(property)) {
            "Property $property was already imported"
        }

        val variable = registry.createLocal(property.name, valueType)
        entries.add(ImportEntry(property, variable))
        block(PullOperand(variable))
    }

    private fun <T, P : PrimitiveReference<T, P>> import(
        property: KProperty1<Input, T>,
        type: PrimitiveType<T, P>
    ): P = createImport(property, type.valueType, type::invoke)

    private fun <T : Any, P : PrimitiveReference<T, P>> importOptional(
        property: KProperty1<Input, T?>,
        type: PrimitiveType<T, P>
    ): Optional<P> = createImport(property, ValueType.nullable(type.valueType)) { operand ->
        OptionalReferenceImpl(type, operand)
    }

    override fun import(property: KProperty1<Input, Boolean>): BooleanReference =
        import(property, boolean)

    override fun import(property: KProperty1<Input, Byte>): ByteReference =
        import(property, byte)

    override fun import(property: KProperty1<Input, Short>): ShortReference =
        import(property, short)

    override fun import(property: KProperty1<Input, Int>): IntReference =
        import(property, int)

    override fun import(property: KProperty1<Input, Long>): LongReference =
        import(property, long)

    override fun import(property: KProperty1<Input, Float>): FloatReference =
        import(property, float)

    override fun import(property: KProperty1<Input, Double>): DoubleReference =
        import(property, double)

    override fun import(property: KProperty1<Input, Char>): CharReference =
        import(property, char)

    override fun import(property: KProperty1<Input, String>): StringReference =
        import(property, string)

    override fun import(property: KProperty1<Input, ByteArray>): ByteArrayReference =
        import(property, byteArray)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalBoolean")
    override fun import(property: KProperty1<Input, Boolean?>): Optional<BooleanReference> =
        importOptional(property, boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalByte")
    override fun import(property: KProperty1<Input, Byte?>): Optional<ByteReference> =
        importOptional(property, byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalShort")
    override fun import(property: KProperty1<Input, Short?>): Optional<ShortReference> =
        importOptional(property, short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalInt")
    override fun import(property: KProperty1<Input, Int?>): Optional<IntReference> =
        importOptional(property, int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalLong")
    override fun import(property: KProperty1<Input, Long?>): Optional<LongReference> =
        importOptional(property, long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalFloat")
    override fun import(property: KProperty1<Input, Float?>): Optional<FloatReference> =
        importOptional(property, float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalDouble")
    override fun import(property: KProperty1<Input, Double?>): Optional<DoubleReference> =
        importOptional(property, double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalChar")
    override fun import(property: KProperty1<Input, Char?>): Optional<CharReference> =
        importOptional(property, char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalString")
    override fun import(property: KProperty1<Input, String?>): Optional<StringReference> =
        importOptional(property, string)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalByteArray")
    override fun import(property: KProperty1<Input, ByteArray?>): Optional<ByteArrayReference> =
        importOptional(property, byteArray)
}