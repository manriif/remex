package shuttle.client.adapter

import shuttle.adapters.Descriptor
import shuttle.adapters.ExportAdapter
import shuttle.adapters.Exporter
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.BuiltinType.Companion.boolean
import shuttle.client.compiler.reference.BuiltinType.Companion.byte
import shuttle.client.compiler.reference.BuiltinType.Companion.byteArray
import shuttle.client.compiler.reference.BuiltinType.Companion.char
import shuttle.client.compiler.reference.BuiltinType.Companion.double
import shuttle.client.compiler.reference.BuiltinType.Companion.float
import shuttle.client.compiler.reference.BuiltinType.Companion.int
import shuttle.client.compiler.reference.BuiltinType.Companion.long
import shuttle.client.compiler.reference.BuiltinType.Companion.short
import shuttle.client.compiler.reference.BuiltinType.Companion.string
import shuttle.client.compiler.reference.FlowCollectorReferenceImpl
import shuttle.client.compiler.reference.FlowReferenceImpl
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.compiler.reference.operand.ElementExportTarget
import shuttle.client.compiler.reference.operand.ExportTarget
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.field.FieldGetter
import shuttle.closeable.UnsafeCloseableScope
import shuttle.primitive.BooleanPrimitive
import shuttle.primitive.ByteArrayPrimitive
import shuttle.primitive.BytePrimitive
import shuttle.primitive.CharPrimitive
import shuttle.primitive.DoublePrimitive
import shuttle.primitive.FloatPrimitive
import shuttle.primitive.FlowCollectorPrimitive
import shuttle.primitive.FlowPrimitive
import shuttle.primitive.IntPrimitive
import shuttle.primitive.LongPrimitive
import shuttle.primitive.OptionalPrimitive
import shuttle.primitive.Primitive
import shuttle.primitive.ShortPrimitive
import shuttle.primitive.StringPrimitive
import shuttle.value.ValueType
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1

internal class ExporterImpl<Root, Export>(
    private val getter: FieldGetter<Root, Export>,
    private val target: ExportTarget<Root>,
    private val registeredPaths: MutableSet<String> = mutableSetOf(),
    private val parentPath: String? = null
) : Exporter<Export>,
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
        getter: FieldGetter<Root, Primitive>,
        block: (Operand) -> R
    ): R = block(target.leaf(path, valueType, getter))

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    override fun <T> export(
        property: KProperty1<Export, T>,
        adapter: ExportAdapter<T, *>
    ): T = exportUnique(property.name) { path ->
        ExporterImpl(
            getter = getter.then(property),
            target = target,
            registeredPaths = registeredPaths,
            parentPath = path
        ).use { scope ->
            adapter.run { scope.describe() }
        }
    }

    private fun <P : BuiltinReference<P>> exportRegular(
        property: KProperty1<Export, Primitive>,
        type: BuiltinType<*, P>
    ): P = exportUnique(property.name) { path ->
        createExport(path, type.valueType, getter.then(property), type::invoke)
    }

    override fun export(property: KProperty1<Export, BooleanPrimitive>): BooleanPrimitive =
        exportRegular(property, boolean)

    override fun export(property: KProperty1<Export, BytePrimitive>): BytePrimitive =
        exportRegular(property, byte)

    override fun export(property: KProperty1<Export, ShortPrimitive>): ShortPrimitive =
        exportRegular(property, short)

    override fun export(property: KProperty1<Export, IntPrimitive>): IntPrimitive =
        exportRegular(property, int)

    override fun export(property: KProperty1<Export, LongPrimitive>): LongPrimitive =
        exportRegular(property, long)

    override fun export(property: KProperty1<Export, FloatPrimitive>): FloatPrimitive =
        exportRegular(property, float)

    override fun export(property: KProperty1<Export, DoublePrimitive>): DoublePrimitive =
        exportRegular(property, double)

    override fun export(property: KProperty1<Export, CharPrimitive>): CharPrimitive =
        exportRegular(property, char)

    override fun export(property: KProperty1<Export, StringPrimitive>): StringPrimitive =
        exportRegular(property, string)

    override fun export(property: KProperty1<Export, ByteArrayPrimitive>): ByteArrayPrimitive =
        exportRegular(property, byteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    private fun <P : BuiltinReference<P>> exportOptional(
        property: KProperty1<Export, Primitive>,
        type: BuiltinType<*, P>
    ): OptionalReference<P> = exportUnique(property.name) { path ->
        createExport(path, ValueType.nullable(type.valueType), getter.then(property)) { operand ->
            OptionalReferenceImpl(type, operand)
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalBoolean")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<BooleanPrimitive>>
    ): OptionalPrimitive<BooleanPrimitive> = exportOptional(property, boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalByte")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<BytePrimitive>>
    ): OptionalPrimitive<BytePrimitive> = exportOptional(property, byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalShort")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<ShortPrimitive>>
    ): OptionalPrimitive<ShortPrimitive> = exportOptional(property, short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalInt")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<IntPrimitive>>
    ): OptionalPrimitive<IntPrimitive> = exportOptional(property, int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalLong")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<LongPrimitive>>
    ): OptionalPrimitive<LongPrimitive> = exportOptional(property, long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalFloat")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<FloatPrimitive>>
    ): OptionalPrimitive<FloatPrimitive> = exportOptional(property, float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalDouble")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<DoublePrimitive>>
    ): OptionalPrimitive<DoublePrimitive> = exportOptional(property, double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalChar")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<CharPrimitive>>
    ): OptionalPrimitive<CharPrimitive> = exportOptional(property, char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalString")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<StringPrimitive>>
    ): OptionalPrimitive<StringPrimitive> = exportOptional(property, string)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportOptionalByteArray")
    override fun export(
        property: KProperty1<Export, OptionalPrimitive<ByteArrayPrimitive>>
    ): OptionalPrimitive<ByteArrayPrimitive> = exportOptional(property, byteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    private fun <E> exportFlowReference(
        property: KProperty1<Export, Primitive>,
        describeElement: (ExporterImpl<E, E>) -> E
    ): FlowReference<E> = exportUnique(property.name) { path ->
        createExport(path, ValueType.OfFlow, getter.then(property)) { handle ->
            FlowReferenceImpl(handle) { iteration ->
                ExporterImpl(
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
        property: KProperty1<Export, FlowPrimitive<E>>,
        adapter: ExportAdapter<E, *>
    ): FlowPrimitive<E> = exportFlowReference(property) { scope ->
        adapter.run { scope.describe() }
    }

    private fun <P : BuiltinReference<P>> exportFlow(
        property: KProperty1<Export, Primitive>,
        type: BuiltinType<*, P>
    ): FlowReference<P> = exportFlowReference(property) { scope ->
        scope.exportUnique("value") { path ->
            scope.createExport(path, type.valueType, { it }, type::invoke)
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowBoolean")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<BooleanPrimitive>>
    ): FlowPrimitive<BooleanPrimitive> = exportFlow(property, boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowByte")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<BytePrimitive>>
    ): FlowPrimitive<BytePrimitive> = exportFlow(property, byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowShort")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<ShortPrimitive>>
    ): FlowPrimitive<ShortPrimitive> = exportFlow(property, short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowInt")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<IntPrimitive>>
    ): FlowPrimitive<IntPrimitive> = exportFlow(property, int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowLong")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<LongPrimitive>>
    ): FlowPrimitive<LongPrimitive> = exportFlow(property, long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowFloat")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<FloatPrimitive>>
    ): FlowPrimitive<FloatPrimitive> = exportFlow(property, float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowDouble")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<DoublePrimitive>>
    ): FlowPrimitive<DoublePrimitive> = exportFlow(property, double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowChar")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<CharPrimitive>>
    ): FlowPrimitive<CharPrimitive> = exportFlow(property, char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowString")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<StringPrimitive>>
    ): FlowPrimitive<StringPrimitive> = exportFlow(property, string)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowByteArray")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<ByteArrayPrimitive>>
    ): FlowPrimitive<ByteArrayPrimitive> = exportFlow(property, byteArray)

    private fun <P : BuiltinReference<P>> exportOptionalFlow(
        property: KProperty1<Export, Primitive>,
        type: BuiltinType<*, P>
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
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<BooleanPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<BooleanPrimitive>> = exportOptionalFlow(property, boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalByte")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<BytePrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<BytePrimitive>> = exportOptionalFlow(property, byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalShort")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<ShortPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<ShortPrimitive>> = exportOptionalFlow(property, short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalInt")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<IntPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<IntPrimitive>> = exportOptionalFlow(property, int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalLong")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<LongPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<LongPrimitive>> = exportOptionalFlow(property, long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalFloat")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<FloatPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<FloatPrimitive>> = exportOptionalFlow(property, float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalDouble")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<DoublePrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<DoublePrimitive>> = exportOptionalFlow(property, double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalChar")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<CharPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<CharPrimitive>> = exportOptionalFlow(property, char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalString")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<StringPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<StringPrimitive>> = exportOptionalFlow(property, string)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowOptionalByteArray")
    override fun export(
        property: KProperty1<Export, FlowPrimitive<OptionalPrimitive<ByteArrayPrimitive>>>
    ): FlowPrimitive<OptionalPrimitive<ByteArrayPrimitive>> = exportOptionalFlow(property, byteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    private fun <E> exportCollector(
        property: KProperty1<Export, Primitive>
    ): FlowCollectorReference<E> = exportUnique(property.name) { path ->
        createExport(path, ValueType.OfFlowCollector, getter.then(property)) { handle ->
            FlowCollectorReferenceImpl(handle)
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollector")
    override fun <E> export(
        property: KProperty1<Export, FlowCollectorPrimitive<E>>,
        descriptor: Descriptor<E>
    ): FlowCollectorPrimitive<E> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorBoolean")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<BooleanPrimitive>>
    ): FlowCollectorPrimitive<BooleanPrimitive> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorByte")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<BytePrimitive>>
    ): FlowCollectorPrimitive<BytePrimitive> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorShort")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<ShortPrimitive>>
    ): FlowCollectorPrimitive<ShortPrimitive> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorInt")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<IntPrimitive>>
    ): FlowCollectorPrimitive<IntPrimitive> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorLong")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<LongPrimitive>>
    ): FlowCollectorPrimitive<LongPrimitive> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorFloat")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<FloatPrimitive>>
    ): FlowCollectorPrimitive<FloatPrimitive> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorDouble")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<DoublePrimitive>>
    ): FlowCollectorPrimitive<DoublePrimitive> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorChar")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<CharPrimitive>>
    ): FlowCollectorPrimitive<CharPrimitive> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorString")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<StringPrimitive>>
    ): FlowCollectorPrimitive<StringPrimitive> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorByteArray")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<ByteArrayPrimitive>>
    ): FlowCollectorPrimitive<ByteArrayPrimitive> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalBoolean")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<BooleanPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<BooleanPrimitive>> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalByte")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<BytePrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<BytePrimitive>> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalShort")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<ShortPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<ShortPrimitive>> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalInt")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<IntPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<IntPrimitive>> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalLong")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<LongPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<LongPrimitive>> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalFloat")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<FloatPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<FloatPrimitive>> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalDouble")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<DoublePrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<DoublePrimitive>> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalChar")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<CharPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<CharPrimitive>> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalString")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<StringPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<StringPrimitive>> = exportCollector(property)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("exportFlowCollectorOptionalByteArray")
    override fun export(
        property: KProperty1<Export, FlowCollectorPrimitive<OptionalPrimitive<ByteArrayPrimitive>>>
    ): FlowCollectorPrimitive<OptionalPrimitive<ByteArrayPrimitive>> = exportCollector(property)
}
