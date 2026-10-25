package shuttle.client.adapter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.FlowCollectorReferenceImpl
import shuttle.client.compiler.reference.FlowReferenceImpl
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.compiler.reference.operand.ElementImportSource
import shuttle.client.compiler.reference.operand.ImportSource
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.field.FieldGetter
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.value.ValueType
import kotlin.jvm.JvmName
import kotlin.reflect.KProperty1
import shuttle.client.dsl.reference.OptionalReference as Optional

internal class ReferenceImporterImpl<Root, Input>(
    private val source: ImportSource<Root>,
    private val getter: FieldGetter<Root, Input>,
    private val registeredPaths: MutableSet<String> = mutableSetOf(),
    private val parentPath: String? = null
) : ReferenceImporter<Input>,
    UnsafeCloseableScope() {

    private inline fun <R> importUnique(
        path: String,
        block: (path: String) -> R
    ): R = notClosed {
        val path = parentPath?.let { "$it.${path}" } ?: path

        check(registeredPaths.add(path)) {
            "Property at $path was already imported"
        }

        block(path)
    }

    private inline fun <T, R> createField(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>,
        block: (Operand) -> R
    ): R = block(source.field(path, valueType, getter))

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <T : Any, I> importNested(
        property: KProperty1<Input, T>,
        create: (ReferenceImporterImpl<Root, T>) -> I
    ): I = importUnique(property.name) { path ->
        ReferenceImporterImpl(
            source = source,
            getter = getter.then(property),
            registeredPaths = registeredPaths,
            parentPath = path
        ).use(create)
    }

    override fun <T : Any, I> import(
        property: KProperty1<Input, T>,
        adapter: ImportAdapter<T, I>
    ): I = importNested(property) { scope -> adapter.run { scope.create() } }

    override fun <T : Any, I> import(
        property: KProperty1<Input, T>,
        adapter: ReferenceImportAdapter<T, I>
    ): I = importNested(property) { scope -> adapter.run { scope.create() } }

    private fun <T : Any, P : BuiltinReference<P>> importRegular(
        property: KProperty1<Input, T>,
        type: BuiltinType<T, P>
    ): P = importUnique(property.name) { path ->
        createField(path, type.valueType, getter.then(property), type::invoke)
    }

    override fun import(property: KProperty1<Input, Boolean>): BooleanReference =
        importRegular(property, BuiltinType.Boolean)

    override fun import(property: KProperty1<Input, Byte>): ByteReference =
        importRegular(property, BuiltinType.Byte)

    override fun import(property: KProperty1<Input, Short>): ShortReference =
        importRegular(property, BuiltinType.Short)

    override fun import(property: KProperty1<Input, Int>): IntReference =
        importRegular(property, BuiltinType.Int)

    override fun import(property: KProperty1<Input, Long>): LongReference =
        importRegular(property, BuiltinType.Long)

    override fun import(property: KProperty1<Input, Float>): FloatReference =
        importRegular(property, BuiltinType.Float)

    override fun import(property: KProperty1<Input, Double>): DoubleReference =
        importRegular(property, BuiltinType.Double)

    override fun import(property: KProperty1<Input, Char>): CharReference =
        importRegular(property, BuiltinType.Char)

    override fun import(property: KProperty1<Input, String>): StringReference =
        importRegular(property, BuiltinType.String)

    override fun import(property: KProperty1<Input, ByteArray>): ByteArrayReference =
        importRegular(property, BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Optional
    ///////////////////////////////////////////////////////////////////////////

    private fun <T : Any, P : BuiltinReference<P>> importOptional(
        property: KProperty1<Input, T?>,
        type: BuiltinType<T, P>
    ): Optional<P> = importUnique(property.name) { path ->
        createField(path, ValueType.nullable(type.valueType), getter.then(property)) { operand ->
            OptionalReferenceImpl(type, operand)
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalBoolean")
    override fun import(property: KProperty1<Input, Boolean?>): Optional<BooleanReference> =
        importOptional(property, BuiltinType.Boolean)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalByte")
    override fun import(property: KProperty1<Input, Byte?>): Optional<ByteReference> =
        importOptional(property, BuiltinType.Byte)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalShort")
    override fun import(property: KProperty1<Input, Short?>): Optional<ShortReference> =
        importOptional(property, BuiltinType.Short)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalInt")
    override fun import(property: KProperty1<Input, Int?>): Optional<IntReference> =
        importOptional(property, BuiltinType.Int)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalLong")
    override fun import(property: KProperty1<Input, Long?>): Optional<LongReference> =
        importOptional(property, BuiltinType.Long)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalFloat")
    override fun import(property: KProperty1<Input, Float?>): Optional<FloatReference> =
        importOptional(property, BuiltinType.Float)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalDouble")
    override fun import(property: KProperty1<Input, Double?>): Optional<DoubleReference> =
        importOptional(property, BuiltinType.Double)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalChar")
    override fun import(property: KProperty1<Input, Char?>): Optional<CharReference> =
        importOptional(property, BuiltinType.Char)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalString")
    override fun import(property: KProperty1<Input, String?>): Optional<StringReference> =
        importOptional(property, BuiltinType.String)

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importOptionalByteArray")
    override fun import(property: KProperty1<Input, ByteArray?>): Optional<ByteArrayReference> =
        importOptional(property, BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    private fun <T, E> importFlowReference(
        property: KProperty1<Input, Flow<T>>,
        convertElement: (ReferenceImporterImpl<T, T>) -> E
    ): FlowReference<E> = importUnique(property.name) { path ->
        val convert = { elementSource: ImportSource<T> ->
            ReferenceImporterImpl(
                source = elementSource,
                getter = FieldGetter.self(),
                parentPath = path
            ).use(convertElement)
        }

        val handle = source.stream(getter.then(property)) { elementSource ->
            val _ = convert(elementSource)
        }

        FlowReferenceImpl(handle) { iteration ->
            convert(ElementImportSource(iteration))
        }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlow")
    override fun <T, E> import(
        property: KProperty1<Input, Flow<T>>,
        adapter: ImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property) { scope ->
        adapter.run { scope.create() }
    }

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlow")
    override fun <T, E> import(
        property: KProperty1<Input, Flow<T>>,
        adapter: ReferenceImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property) { scope ->
        adapter.run { scope.create() }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("importFlowCollector")
    override fun <T, E> import(
        property: KProperty1<Input, FlowCollector<T>>,
        adapter: ExportAdapter<E, T>
    ): FlowCollectorReference<E> = importUnique(property.name) {
        FlowCollectorReferenceImpl(source.collector(getter.then(property), adapter), adapter)
    }
}
