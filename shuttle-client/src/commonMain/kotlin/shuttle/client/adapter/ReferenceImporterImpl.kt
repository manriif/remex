package shuttle.client.adapter

import kotlin.reflect.KProperty1
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.adapter.Mapper
import shuttle.adapter.TransferAdapter
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.reference.BuiltinType
import shuttle.client.compiler.reference.CompositeReferenceImpl
import shuttle.client.compiler.reference.FlowCollectorReferenceImpl
import shuttle.client.compiler.reference.FlowReferenceImpl
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.compiler.reference.ResourceReferenceImpl
import shuttle.client.compiler.reference.operand.ElementImportSource
import shuttle.client.compiler.reference.operand.ImportSource
import shuttle.client.dsl.reference.BooleanReference
import shuttle.client.dsl.reference.BuiltinReference
import shuttle.client.dsl.reference.ByteArrayReference
import shuttle.client.dsl.reference.ByteReference
import shuttle.client.dsl.reference.CharReference
import shuttle.client.dsl.reference.CompositeReference
import shuttle.client.dsl.reference.DoubleReference
import shuttle.client.dsl.reference.FloatReference
import shuttle.client.dsl.reference.FlowCollectorReference
import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.IntReference
import shuttle.client.dsl.reference.LongReference
import shuttle.client.dsl.reference.OptionalReference
import shuttle.client.dsl.reference.OptionalReference as Optional
import shuttle.client.dsl.reference.ResourceReference
import shuttle.client.dsl.reference.ShortReference
import shuttle.client.dsl.reference.StringReference
import shuttle.client.field.FieldGetter
import shuttle.client.field.NullableBoolean
import shuttle.client.field.orNullable
import shuttle.client.stream.StreamSource
import shuttle.resource.ResourceHandle
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.value.ValueType

// Below a nullable model, the importer is nullable: its leaves are absent with the model.
internal class ReferenceImporterImpl<Root, Input>(
    private val source: ImportSource<Root>,
    private val getter: FieldGetter<Root, Input>,
    private val parentPath: String? = null,
    private val nullable: Boolean = false
) : ReferenceImporter<Input>,
    UnsafeCloseableScope() {

    @Suppress("UNCHECKED_CAST")
    private fun <T> field(path: String, type: ValueType<T>, getter: FieldGetter<Root, T>): Operand {
        val leafType = if (nullable) type.orNullable() as ValueType<T> else type
        return source.field(path, leafType, getter)
    }

    // The path names the local of the field.
    private inline fun <R> import(
        property: KProperty1<Input, *>,
        block: (path: String) -> R
    ): R = notClosed {
        block(parentPath?.let { "$it.${property.name}" } ?: property.name)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Regular
    ///////////////////////////////////////////////////////////////////////////

    private inline fun <T : Any, I> importNested(
        property: KProperty1<Input, T>,
        create: (ReferenceImporterImpl<Root, T>) -> I
    ): I = import(property) { path ->
        ReferenceImporterImpl(
            source = source,
            getter = getter.then(property),
            parentPath = path,
            nullable = nullable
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
    ): P = import(property) { path ->
        type(field(path, type.valueType, getter.then(property)))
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
    ): Optional<P> = import(property) { path ->
        val operand = field(path, ValueType.nullable(type.valueType), getter.then(property))
        OptionalReferenceImpl.of(type, operand)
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

    // A flow, a collection or an array, read by the program as a flow.
    private fun <T, E> importFlowReference(
        property: KProperty1<Input, *>,
        streamSource: FieldGetter<Root, StreamSource<T>>,
        convertElement: (ReferenceImporterImpl<T, T>) -> E
    ): FlowReference<E> = import(property) { path ->
        val convert = { elementSource: ImportSource<T> ->
            ReferenceImporterImpl(
                source = elementSource,
                getter = FieldGetter.self(),
                parentPath = path
            ).use(convertElement)
        }

        val handle = source.stream(streamSource) { elementSource ->
            val _ = convert(elementSource)
        }

        FlowReferenceImpl(handle) { iteration ->
            convert(ElementImportSource(iteration))
        }
    }

    private fun <T> flowSource(
        property: KProperty1<Input, Flow<T>>
    ): FieldGetter<Root, StreamSource<T>> = getter.then(property).map { StreamSource.OfFlow(it) }

    override fun <T, E> importFlow(
        property: KProperty1<Input, Flow<T>>,
        adapter: ImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property, flowSource(property)) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, E> importFlow(
        property: KProperty1<Input, Flow<T>>,
        adapter: ReferenceImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property, flowSource(property)) { scope ->
        adapter.run { scope.create() }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    // A collection is read in place, each collection of the flow iterates it anew.
    private fun <T> iterableSource(
        property: KProperty1<Input, Iterable<T>>
    ): FieldGetter<Root, StreamSource<T>> =
        getter.then(property).map { StreamSource.OfIterator(it.iterator()) }

    private fun <T> arraySource(
        property: KProperty1<Input, Array<T>>
    ): FieldGetter<Root, StreamSource<T>> =
        getter.then(property).map { StreamSource.OfIterator(it.iterator()) }

    override fun <T, E> importIterable(
        property: KProperty1<Input, Iterable<T>>,
        adapter: ImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property, iterableSource(property)) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, E> importIterable(
        property: KProperty1<Input, Iterable<T>>,
        adapter: ReferenceImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property, iterableSource(property)) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, E> importArray(
        property: KProperty1<Input, Array<T>>,
        adapter: ImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property, arraySource(property)) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, E> importArray(
        property: KProperty1<Input, Array<T>>,
        adapter: ReferenceImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property, arraySource(property)) { scope ->
        adapter.run { scope.create() }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, E> importFlowCollector(
        property: KProperty1<Input, FlowCollector<T>>,
        adapter: ExportAdapter<E, T>
    ): FlowCollectorReference<E> = import(property) {
        FlowCollectorReferenceImpl.of(source.collector(getter.then(property), adapter), adapter)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    // The handle travels as its id, checked against the session sending it.
    override fun <T> importResource(
        property: KProperty1<Input, ResourceHandle<T>>
    ): ResourceReference<T> = import(property) { path ->
        ResourceReferenceImpl(source.resource(path, getter.then(property), nullable))
    }

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    // The value is mapped, then imported like its transfer, under the path of the field.
    override fun <T, M : Mapper<T, X>, X, P> importComposite(
        property: KProperty1<Input, T>,
        mapper: M,
        transfer: TransferAdapter<X, P>
    ): CompositeReference<T, M> = import(property) { path ->
        @Suppress("UNCHECKED_CAST")
        val inner = ReferenceImporterImpl(
            source = source,
            getter = getter.then(property).map { value -> value?.let(mapper::map) as X },
            parentPath = path,
            nullable = nullable
        ).use { scope ->
            transfer.run { scope.create() }
        }

        CompositeReferenceImpl(inner)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Optional model
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, I> importOptionalModel(
        property: KProperty1<Input, T?>,
        adapter: ImportAdapter<T, I>
    ): OptionalReference<I> = importOptional<T, I>(property, given = false) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, I> importOptionalModel(
        property: KProperty1<Input, T?>,
        adapter: ReferenceImportAdapter<T, I>
    ): OptionalReference<I> = importOptional<T, I>(property, given = false) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, I> importDefaulted(
        property: KProperty1<Input, T>,
        adapter: ImportAdapter<T, I>
    ): OptionalReference<I> = importOptional<T, I>(property, given = true) { scope ->
        adapter.run { scope.create() }
    }

    // The presence, true or null, then the model with every leaf nullable.
    // A given field is present with the model holding it, even when its value is null.
    private inline fun <T, I> importOptional(
        property: KProperty1<Input, *>,
        given: Boolean,
        create: (ReferenceImporterImpl<Root, T>) -> I
    ): OptionalReference<I> = import(property) { path ->
        val value = getter.then(property)

        val present = if (given) {
            getter.map { if (it == null) null else true }
        } else {
            value.map { if (it == null) null else true }
        }

        val presence = field("$path?", NullableBoolean, present)

        @Suppress("UNCHECKED_CAST")
        val model = ReferenceImporterImpl(
            source = source,
            getter = value as FieldGetter<Root, T>,
            parentPath = path,
            nullable = true
        ).use(create)

        OptionalReferenceImpl.presence(presence, model)
    }
}
