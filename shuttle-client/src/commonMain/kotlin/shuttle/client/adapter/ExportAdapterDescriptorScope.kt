package shuttle.client.adapter

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.FlowReferenceImpl
import shuttle.client.compiler.reference.PrimitiveType
import shuttle.client.compiler.reference.PrimitiveType.Companion.boolean
import shuttle.client.compiler.reference.PrimitiveType.Companion.byte
import shuttle.client.compiler.reference.PrimitiveType.Companion.byteArray
import shuttle.client.compiler.reference.PrimitiveType.Companion.char
import shuttle.client.compiler.reference.PrimitiveType.Companion.double
import shuttle.client.compiler.reference.PrimitiveType.Companion.float
import shuttle.client.compiler.reference.PrimitiveType.Companion.int
import shuttle.client.compiler.reference.PrimitiveType.Companion.long
import shuttle.client.compiler.reference.PrimitiveType.Companion.short
import shuttle.client.compiler.reference.PrimitiveType.Companion.string
import shuttle.client.compiler.reference.operand.ElementExportTarget
import shuttle.client.compiler.reference.operand.ExportTarget
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.Reference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.field.FieldGetter
import shuttle.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1

internal class ExportAdapterDescriptorScope<Root, Export>(
    private val getter: FieldGetter<Root, Export>,
    private val target: ExportTarget<Root>,
    private val registeredPaths: MutableSet<String> = mutableSetOf(),
    private val parentPath: String? = null
) : ReferenceExportAdapter.DescriptorScope<Export>,
    UnsafeCloseableScope() {

    private inline fun <R> exportUnique(
        path: String,
        block: (path: String) -> R
    ): R = notClosed {
        val path = parentPath?.let { "$it.${path}" } ?: path

        check(registeredPaths.add(path)) {
            "Property at $path was already exported"
        }

        block(path)
    }

    private inline fun <R> createExport(
        path: String,
        valueType: ValueType<*>,
        getter: FieldGetter<Root, Reference>,
        block: (Operand) -> R
    ): R = block(target.leaf(path, valueType, getter))

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> export(
        property: KProperty1<Export, T>,
        adapter: ReferenceExportAdapter<T, *>
    ): T = exportUnique(property.name) { path ->
        ExportAdapterDescriptorScope(
            getter = getter.then(property),
            target = target,
            registeredPaths = registeredPaths,
            parentPath = path
        ).use { scope ->
            adapter.run { scope.describe() }
        }
    }

    private fun <P : BuiltinReference<P>> exportRegular(
        property: KProperty1<Export, Reference>,
        type: PrimitiveType<*, P>
    ): P = exportUnique(property.name) { path ->
        createExport(path, type.valueType, getter.then(property), type::invoke)
    }

    override fun export(property: KProperty1<Export, BooleanReference>): BooleanReference =
        exportRegular(property, boolean)

    override fun export(property: KProperty1<Export, ByteReference>): ByteReference =
        exportRegular(property, byte)

    override fun export(property: KProperty1<Export, ShortReference>): ShortReference =
        exportRegular(property, short)

    override fun export(property: KProperty1<Export, IntReference>): IntReference =
        exportRegular(property, int)

    override fun export(property: KProperty1<Export, LongReference>): LongReference =
        exportRegular(property, long)

    override fun export(property: KProperty1<Export, FloatReference>): FloatReference =
        exportRegular(property, float)

    override fun export(property: KProperty1<Export, DoubleReference>): DoubleReference =
        exportRegular(property, double)

    override fun export(property: KProperty1<Export, CharReference>): CharReference =
        exportRegular(property, char)

    override fun export(property: KProperty1<Export, StringReference>): StringReference =
        exportRegular(property, string)

    override fun export(property: KProperty1<Export, ByteArrayReference>): ByteArrayReference =
        exportRegular(property, byteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    private fun <P : BuiltinReference<P>> exportOptional(
        property: KProperty1<Export, Reference>,
        type: PrimitiveType<*, P>
    ): OptionalReference<P> = exportUnique(property.name) { path ->
        createExport(path, ValueType.nullable(type.valueType), getter.then(property)) { operand ->
            OptionalReferenceImpl(type, operand)
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalBoolean")
    override fun export(
        property: KProperty1<Export, OptionalReference<BooleanReference>>
    ): OptionalReference<BooleanReference> = exportOptional(property, boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalByte")
    override fun export(
        property: KProperty1<Export, OptionalReference<ByteReference>>
    ): OptionalReference<ByteReference> = exportOptional(property, byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalShort")
    override fun export(
        property: KProperty1<Export, OptionalReference<ShortReference>>
    ): OptionalReference<ShortReference> =
        exportOptional(property, short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalInt")
    override fun export(
        property: KProperty1<Export, OptionalReference<IntReference>>
    ): OptionalReference<IntReference> =
        exportOptional(property, int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalLong")
    override fun export(
        property: KProperty1<Export, OptionalReference<LongReference>>
    ): OptionalReference<LongReference> =
        exportOptional(property, long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalFloat")
    override fun export(
        property: KProperty1<Export, OptionalReference<FloatReference>>
    ): OptionalReference<FloatReference> = exportOptional(property, float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalDouble")
    override fun export(
        property: KProperty1<Export, OptionalReference<DoubleReference>>
    ): OptionalReference<DoubleReference> = exportOptional(property, double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalChar")
    override fun export(
        property: KProperty1<Export, OptionalReference<CharReference>>
    ): OptionalReference<CharReference> = exportOptional(property, char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalString")
    override fun export(
        property: KProperty1<Export, OptionalReference<StringReference>>
    ): OptionalReference<StringReference> = exportOptional(property, string)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalByteArray")
    override fun export(
        property: KProperty1<Export, OptionalReference<ByteArrayReference>>
    ): OptionalReference<ByteArrayReference> = exportOptional(property, byteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    private fun <E> exportFlowReference(
        property: KProperty1<Export, Reference>,
        describeElement: (ExportAdapterDescriptorScope<E, E>) -> E
    ): FlowReference<E> = exportUnique(property.name) { path ->
        createExport(path, ValueType.OfFlow, getter.then(property)) { handle ->
            FlowReferenceImpl(handle) { iteration ->
                ExportAdapterDescriptorScope(
                    getter = FieldGetter.self<E>(),
                    target = ElementExportTarget(iteration),
                    parentPath = path
                ).use(describeElement)
            }
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlow")
    override fun <E> export(
        property: KProperty1<Export, FlowReference<E>>,
        adapter: ReferenceExportAdapter<E, *>
    ): FlowReference<E> = exportFlowReference(property) { scope ->
        adapter.run { scope.describe() }
    }

    private fun <T : Any, P : BuiltinReference<P>> exportFlow(
        property: KProperty1<Export, Reference>,
        type: PrimitiveType<T, P>
    ): FlowReference<P> = exportFlowReference(property) { scope ->
        scope.exportUnique("value") { path ->
            scope.createExport(path, type.valueType, { it }, type::invoke)
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowBoolean")
    override fun export(
        property: KProperty1<Export, FlowReference<BooleanReference>>
    ): FlowReference<BooleanReference> = exportFlow(property, boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowByte")
    override fun export(
        property: KProperty1<Export, FlowReference<ByteReference>>
    ): FlowReference<ByteReference> = exportFlow(property, byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowShort")
    override fun export(
        property: KProperty1<Export, FlowReference<ShortReference>>
    ): FlowReference<ShortReference> = exportFlow(property, short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowInt")
    override fun export(
        property: KProperty1<Export, FlowReference<IntReference>>
    ): FlowReference<IntReference> = exportFlow(property, int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowLong")
    override fun export(
        property: KProperty1<Export, FlowReference<LongReference>>
    ): FlowReference<LongReference> = exportFlow(property, long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowFloat")
    override fun export(
        property: KProperty1<Export, FlowReference<FloatReference>>
    ): FlowReference<FloatReference> = exportFlow(property, float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowDouble")
    override fun export(
        property: KProperty1<Export, FlowReference<DoubleReference>>
    ): FlowReference<DoubleReference> = exportFlow(property, double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowChar")
    override fun export(
        property: KProperty1<Export, FlowReference<CharReference>>
    ): FlowReference<CharReference> = exportFlow(property, char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowString")
    override fun export(
        property: KProperty1<Export, FlowReference<StringReference>>
    ): FlowReference<StringReference> = exportFlow(property, string)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowByteArray")
    override fun export(
        property: KProperty1<Export, FlowReference<ByteArrayReference>>
    ): FlowReference<ByteArrayReference> = exportFlow(property, byteArray)

    private fun <P : BuiltinReference<P>> exportOptionalFlow(
        property: KProperty1<Export, Reference>,
        type: PrimitiveType<*, P>
    ): FlowReference<OptionalReference<P>> = exportFlowReference(property) { scope ->
        scope.exportUnique("value") { path ->
            scope.createExport(path, ValueType.nullable(type.valueType), { it }) { operand ->
                OptionalReferenceImpl(type, operand)
            }
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalBoolean")
    override fun export(
        property: KProperty1<Export, FlowReference<OptionalReference<BooleanReference>>>
    ): FlowReference<OptionalReference<BooleanReference>> = exportOptionalFlow(property, boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalByte")
    override fun export(
        property: KProperty1<Export, FlowReference<OptionalReference<ByteReference>>>
    ): FlowReference<OptionalReference<ByteReference>> = exportOptionalFlow(property, byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalShort")
    override fun export(
        property: KProperty1<Export, FlowReference<OptionalReference<ShortReference>>>
    ): FlowReference<OptionalReference<ShortReference>> = exportOptionalFlow(property, short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalInt")
    override fun export(
        property: KProperty1<Export, FlowReference<OptionalReference<IntReference>>>
    ): FlowReference<OptionalReference<IntReference>> = exportOptionalFlow(property, int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalLong")
    override fun export(
        property: KProperty1<Export, FlowReference<OptionalReference<LongReference>>>
    ): FlowReference<OptionalReference<LongReference>> = exportOptionalFlow(property, long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalFloat")
    override fun export(
        property: KProperty1<Export, FlowReference<OptionalReference<FloatReference>>>
    ): FlowReference<OptionalReference<FloatReference>> = exportOptionalFlow(property, float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalDouble")
    override fun export(
        property: KProperty1<Export, FlowReference<OptionalReference<DoubleReference>>>
    ): FlowReference<OptionalReference<DoubleReference>> = exportOptionalFlow(property, double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalChar")
    override fun export(
        property: KProperty1<Export, FlowReference<OptionalReference<CharReference>>>
    ): FlowReference<OptionalReference<CharReference>> = exportOptionalFlow(property, char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalString")
    override fun export(
        property: KProperty1<Export, FlowReference<OptionalReference<StringReference>>>
    ): FlowReference<OptionalReference<StringReference>> = exportOptionalFlow(property, string)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalByteArray")
    override fun export(
        property: KProperty1<Export, FlowReference<OptionalReference<ByteArrayReference>>>
    ): FlowReference<OptionalReference<ByteArrayReference>> = exportOptionalFlow(property, byteArray)
}