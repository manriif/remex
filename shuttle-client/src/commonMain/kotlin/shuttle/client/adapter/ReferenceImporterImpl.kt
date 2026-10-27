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

    override fun <T : Any, I> importModel(
        property: KProperty1<Input, T>,
        adapter: ImportAdapter<T, I>
    ): I = importNested(property) { scope -> adapter.run { scope.create() } }

    override fun <T : Any, I> importModel(
        property: KProperty1<Input, T>,
        adapter: ReferenceImportAdapter<T, I>
    ): I = importNested(property) { scope -> adapter.run { scope.create() } }

    private fun <T : Any, P : BuiltinReference<P>> importRegular(
        property: KProperty1<Input, T>,
        type: BuiltinType<T, P>
    ): P = importUnique(property.name) { path ->
        createField(path, type.valueType, getter.then(property), type::invoke)
    }

    override fun importBoolean(property: KProperty1<Input, Boolean>): BooleanReference =
        importRegular(property, BuiltinType.Boolean)

    override fun importByte(property: KProperty1<Input, Byte>): ByteReference =
        importRegular(property, BuiltinType.Byte)

    override fun importShort(property: KProperty1<Input, Short>): ShortReference =
        importRegular(property, BuiltinType.Short)

    override fun importInt(property: KProperty1<Input, Int>): IntReference =
        importRegular(property, BuiltinType.Int)

    override fun importLong(property: KProperty1<Input, Long>): LongReference =
        importRegular(property, BuiltinType.Long)

    override fun importFloat(property: KProperty1<Input, Float>): FloatReference =
        importRegular(property, BuiltinType.Float)

    override fun importDouble(property: KProperty1<Input, Double>): DoubleReference =
        importRegular(property, BuiltinType.Double)

    override fun importChar(property: KProperty1<Input, Char>): CharReference =
        importRegular(property, BuiltinType.Char)

    override fun importString(property: KProperty1<Input, String>): StringReference =
        importRegular(property, BuiltinType.String)

    override fun importByteArray(property: KProperty1<Input, ByteArray>): ByteArrayReference =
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

    override fun importOptionalBoolean(
        property: KProperty1<Input, Boolean?>
    ): Optional<BooleanReference> =
        importOptional(property, BuiltinType.Boolean)

    override fun importOptionalByte(property: KProperty1<Input, Byte?>): Optional<ByteReference> =
        importOptional(property, BuiltinType.Byte)

    override fun importOptionalShort(
        property: KProperty1<Input, Short?>
    ): Optional<ShortReference> =
        importOptional(property, BuiltinType.Short)

    override fun importOptionalInt(property: KProperty1<Input, Int?>): Optional<IntReference> =
        importOptional(property, BuiltinType.Int)

    override fun importOptionalLong(property: KProperty1<Input, Long?>): Optional<LongReference> =
        importOptional(property, BuiltinType.Long)

    override fun importOptionalFloat(
        property: KProperty1<Input, Float?>
    ): Optional<FloatReference> =
        importOptional(property, BuiltinType.Float)

    override fun importOptionalDouble(
        property: KProperty1<Input, Double?>
    ): Optional<DoubleReference> =
        importOptional(property, BuiltinType.Double)

    override fun importOptionalChar(property: KProperty1<Input, Char?>): Optional<CharReference> =
        importOptional(property, BuiltinType.Char)

    override fun importOptionalString(
        property: KProperty1<Input, String?>
    ): Optional<StringReference> =
        importOptional(property, BuiltinType.String)

    override fun importOptionalByteArray(
        property: KProperty1<Input, ByteArray?>
    ): Optional<ByteArrayReference> =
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

    override fun <T, E> importFlow(
        property: KProperty1<Input, Flow<T>>,
        adapter: ImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, E> importFlow(
        property: KProperty1<Input, Flow<T>>,
        adapter: ReferenceImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property) { scope ->
        adapter.run { scope.create() }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, E> importFlowCollector(
        property: KProperty1<Input, FlowCollector<T>>,
        adapter: ExportAdapter<E, T>
    ): FlowCollectorReference<E> = importUnique(property.name) {
        FlowCollectorReferenceImpl(source.collector(getter.then(property), adapter), adapter)
    }
}
