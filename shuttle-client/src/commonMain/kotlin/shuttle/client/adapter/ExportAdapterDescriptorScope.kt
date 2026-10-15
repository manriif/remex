package shuttle.client.adapter

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.compiler.variable.LocalVariable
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
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1
import shuttle.client.dsl.reference.OptionalReference as Optional

internal class ExportAdapterDescriptorScope<Export>(
    private val registry: VariableRegistry,
    private val exports: MutableMap<KProperty1<Export, Reference<*>>, LocalVariable<*>>
) : ExportAdapter.DescriptorScope<Export>,
    UnsafeCloseableScope() {

    private inline fun <T, R> createExport(
        property: KProperty1<Export, Reference<*>>,
        valueType: ValueType<T>,
        block: (Operand) -> R
    ) = notClosed {
        val variable = registry.createLocal(property.name, valueType)

        check(exports.put(property, variable) == null) {
            "Property $property was already exported"
        }

        block(variable)
    }

    private fun <T, P : PrimitiveReference<T, P>> export(
        property: KProperty1<Export, P>,
        type: PrimitiveType<T, P>
    ): P = createExport(property, type.valueType, type::invoke)

    private fun <T : Any, P : PrimitiveReference<T, P>> exportOptional(
        property: KProperty1<Export, Optional<P>>,
        type: PrimitiveType<T, P>
    ): Optional<P> = createExport(property, ValueType.nullable(type.valueType)) { operand ->
        OptionalReferenceImpl(type, operand)
    }

    override fun export(property: KProperty1<Export, BooleanReference>): BooleanReference =
        export(property, boolean)

    override fun export(property: KProperty1<Export, ByteReference>): ByteReference =
        export(property, byte)

    override fun export(property: KProperty1<Export, ShortReference>): ShortReference =
        export(property, short)

    override fun export(property: KProperty1<Export, IntReference>): IntReference =
        export(property, int)

    override fun export(property: KProperty1<Export, LongReference>): LongReference =
        export(property, long)

    override fun export(property: KProperty1<Export, FloatReference>): FloatReference =
        export(property, float)

    override fun export(property: KProperty1<Export, DoubleReference>): DoubleReference =
        export(property, double)

    override fun export(property: KProperty1<Export, CharReference>): CharReference =
        export(property, char)

    override fun export(property: KProperty1<Export, StringReference>): StringReference =
        export(property, string)

    override fun export(property: KProperty1<Export, ByteArrayReference>): ByteArrayReference =
        export(property, byteArray)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalBoolean")
    override fun export(
        property: KProperty1<Export, Optional<BooleanReference>>
    ): Optional<BooleanReference> =
        exportOptional(property, boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalByte")
    override fun export(
        property: KProperty1<Export, Optional<ByteReference>>
    ): Optional<ByteReference> = exportOptional(property, byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalShort")
    override fun export(
        property: KProperty1<Export, Optional<ShortReference>>
    ): Optional<ShortReference> = exportOptional(property, short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalInt")
    override fun export(
        property: KProperty1<Export, Optional<IntReference>>
    ): Optional<IntReference> = exportOptional(property, int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalLong")
    override fun export(
        property: KProperty1<Export, Optional<LongReference>>
    ): Optional<LongReference> = exportOptional(property, long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalFloat")
    override fun export(
        property: KProperty1<Export, Optional<FloatReference>>
    ): Optional<FloatReference> = exportOptional(property, float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalDouble")
    override fun export(
        property: KProperty1<Export, Optional<DoubleReference>>
    ): Optional<DoubleReference> = exportOptional(property, double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalChar")
    override fun export(
        property: KProperty1<Export, Optional<CharReference>>
    ): Optional<CharReference> = exportOptional(property, char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalString")
    override fun export(
        property: KProperty1<Export, Optional<StringReference>>
    ): Optional<StringReference> = exportOptional(property, string)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalByteArray")
    override fun export(
        property: KProperty1<Export, Optional<ByteArrayReference>>
    ): Optional<ByteArrayReference> = exportOptional(property, byteArray)
}