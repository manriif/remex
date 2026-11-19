package shuttle.client.adapter

import shuttle.client.compiler.reference.ClientCallbackReferenceImpl
import shuttle.internal.value.ValueType
import shuttle.reference.ClientCallbackReference
import shuttle.adapter.ClientCallbackAdapter
import shuttle.client.compiler.reference.SealedReferenceImpl
import shuttle.reference.SealedReference
import shuttle.adapter.SealedType
import shuttle.reference.HandleReference
import shuttle.handle.ServerHandle
import shuttle.client.compiler.reference.HandleReferenceImpl
import shuttle.client.compiler.reference.TripleReferenceImpl
import shuttle.client.compiler.reference.PairReferenceImpl
import shuttle.reference.TripleReference
import shuttle.reference.PairReference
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
import shuttle.client.compiler.reference.ArrayReferenceImpl
import shuttle.client.compiler.reference.ListReferenceImpl
import shuttle.client.compiler.reference.SetReferenceImpl
import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.compiler.reference.OptionalReferenceImpl
import shuttle.client.compiler.reference.ResourceReferenceImpl
import shuttle.client.compiler.reference.operand.ElementImportSource
import shuttle.client.compiler.reference.operand.ImportSource
import shuttle.client.field.FieldGetter
import shuttle.client.field.NullableBoolean
import shuttle.client.field.orNullable
import shuttle.client.stream.StreamSource
import shuttle.resource.ResourceHandle
import shuttle.utils.closeable.UnsafeCloseableScope
import shuttle.reference.BuiltinReference
import shuttle.reference.ArrayReference
import shuttle.reference.ListReference
import shuttle.reference.MapReference
import shuttle.client.compiler.reference.MapReferenceImpl
import shuttle.reference.SetReference
import shuttle.reference.OptionalReference
import shuttle.reference.BooleanReference
import shuttle.reference.ByteReference
import shuttle.reference.ShortReference
import shuttle.reference.IntReference
import shuttle.reference.LongReference
import shuttle.reference.FloatReference
import shuttle.reference.DoubleReference
import shuttle.reference.CharReference
import shuttle.reference.StringReference
import shuttle.reference.ByteArrayReference
import shuttle.reference.FlowReference
import shuttle.reference.FlowCollectorReference
import shuttle.reference.ResourceReference
import shuttle.reference.CompositeReference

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
    ): OptionalReference<P> = import(property) { path ->
        val operand = field(path, ValueType.nullable(type.valueType), getter.then(property))
        OptionalReferenceImpl.of(type, operand)
    }

    override fun importOptionalBoolean(
        property: KProperty1<Input, Boolean?>
    ): OptionalReference<BooleanReference> =
        importOptional(property, BuiltinType.Boolean)

    override fun importOptionalByte(
        property: KProperty1<Input, Byte?>
    ): OptionalReference<ByteReference> =
        importOptional(property, BuiltinType.Byte)

    override fun importOptionalShort(
        property: KProperty1<Input, Short?>
    ): OptionalReference<ShortReference> =
        importOptional(property, BuiltinType.Short)

    override fun importOptionalInt(
        property: KProperty1<Input, Int?>
    ): OptionalReference<IntReference> =
        importOptional(property, BuiltinType.Int)

    override fun importOptionalLong(
        property: KProperty1<Input, Long?>
    ): OptionalReference<LongReference> =
        importOptional(property, BuiltinType.Long)

    override fun importOptionalFloat(
        property: KProperty1<Input, Float?>
    ): OptionalReference<FloatReference> =
        importOptional(property, BuiltinType.Float)

    override fun importOptionalDouble(
        property: KProperty1<Input, Double?>
    ): OptionalReference<DoubleReference> =
        importOptional(property, BuiltinType.Double)

    override fun importOptionalChar(
        property: KProperty1<Input, Char?>
    ): OptionalReference<CharReference> =
        importOptional(property, BuiltinType.Char)

    override fun importOptionalString(
        property: KProperty1<Input, String?>
    ): OptionalReference<StringReference> =
        importOptional(property, BuiltinType.String)

    override fun importOptionalByteArray(
        property: KProperty1<Input, ByteArray?>
    ): OptionalReference<ByteArrayReference> =
        importOptional(property, BuiltinType.ByteArray)

    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    // A flow, a collection or an array, read by the program as a flow.
    private fun <T, E> importFlowReference(
        property: KProperty1<Input, *>,
        streamSource: FieldGetter<Root, StreamSource<T>>,
        adapter: Any,
        convertElement: (ReferenceImporterImpl<T, T>) -> E
    ): FlowReference<E> = import(property) { path ->
        val convert = { elementSource: ImportSource<T> ->
            ReferenceImporterImpl(
                source = elementSource,
                getter = FieldGetter.self(),
                parentPath = path
            ).use(convertElement)
        }

        val handle = source.stream(streamSource, adapter) { elementSource ->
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
    ): FlowReference<E> = importFlowReference(property, flowSource(property), adapter) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, E> importFlow(
        property: KProperty1<Input, Flow<T>>,
        adapter: ReferenceImportAdapter<T, E>
    ): FlowReference<E> = importFlowReference(property, flowSource(property), adapter) { scope ->
        adapter.run { scope.create() }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Collection
    ///////////////////////////////////////////////////////////////////////////

    // A list, a set or an array comes whole with the inputs, as the list of its elements, which
    // the program reads from its handle.
    private fun <T, E, C> importCollection(
        property: KProperty1<Input, *>,
        elements: FieldGetter<Root, List<T>?>,
        valueType: ValueType.Elements,
        kind: (Operand, (ElementHandle) -> E) -> C,
        adapter: Any,
        convertElement: (ReferenceImporterImpl<T, T>) -> E
    ): C = import(property) { path ->
        val convert = { elementSource: ImportSource<T> ->
            ReferenceImporterImpl(
                source = elementSource,
                getter = FieldGetter.self(),
                parentPath = path
            ).use(convertElement)
        }

        val handle = source.list(path, valueType, elements, nullable, adapter) { elementSource ->
            val _ = convert(elementSource)
        }

        kind(handle) { element -> convert(ElementImportSource(element)) }
    }

    // A map comes whole as its entries, each a key then a value.
    private fun <K, V, KI, VI> importEntries(
        property: KProperty1<Input, Map<K, V>>,
        keyAdapter: Any,
        valueAdapter: Any,
        convertKey: (ReferenceImporterImpl<K, K>) -> KI,
        convertValue: (ReferenceImporterImpl<V, V>) -> VI
    ): MapReference<KI, VI> = import(property) { path ->
        val keyOf = { keySource: ImportSource<K> ->
            ReferenceImporterImpl(keySource, FieldGetter.self<K>(), path).use(convertKey)
        }

        val valueOf = { valueSource: ImportSource<V> ->
            ReferenceImporterImpl(valueSource, FieldGetter.self<V>(), path).use(convertValue)
        }

        val handle = source.map(
            path = path,
            getter = getter.then<Map<K, V>?>(property),
            nullable = nullable,
            keyAdapter = keyAdapter,
            valueAdapter = valueAdapter,
            convertKey = { keySource -> val _ = keyOf(keySource) },
            convertValue = { valueSource -> val _ = valueOf(valueSource) }
        )

        MapReferenceImpl(
            operand = handle,
            key = { element -> keyOf(ElementImportSource(element)) },
            value = { element, firstField -> valueOf(ElementImportSource(element, firstField)) }
        )
    }

    override fun <K, V, KI, VI> importMap(
        property: KProperty1<Input, Map<K, V>>,
        key: ImportAdapter<K, KI>,
        value: ImportAdapter<V, VI>
    ): MapReference<KI, VI> = importEntries(
        property = property,
        keyAdapter = key,
        valueAdapter = value,
        convertKey = { scope -> key.run { scope.create() } },
        convertValue = { scope -> value.run { scope.create() } }
    )

    override fun <K, V, KI, VI> importMap(
        property: KProperty1<Input, Map<K, V>>,
        key: ReferenceImportAdapter<K, KI>,
        value: ReferenceImportAdapter<V, VI>
    ): MapReference<KI, VI> = importEntries(
        property = property,
        keyAdapter = key,
        valueAdapter = value,
        convertKey = { scope -> key.run { scope.create() } },
        convertValue = { scope -> value.run { scope.create() } }
    )

    private fun <T, E> importedList(
        property: KProperty1<Input, List<T>>,
        adapter: Any,
        convert: (ReferenceImporterImpl<T, T>) -> E
    ): ListReference<E> = importCollection(
        property = property,
        elements = getter.then<List<T>?>(property),
        valueType = ValueType.OfList,
        kind = ::ListReferenceImpl,
        adapter = adapter,
        convertElement = convert
    )

    private fun <T, E> importedSet(
        property: KProperty1<Input, Set<T>>,
        adapter: Any,
        convert: (ReferenceImporterImpl<T, T>) -> E
    ): SetReference<E> = importCollection(
        property = property,
        elements = getter.then<Set<T>?>(property).map { it?.toList() },
        valueType = ValueType.OfSet,
        kind = ::SetReferenceImpl,
        adapter = adapter,
        convertElement = convert
    )

    private fun <T, E> importedArray(
        property: KProperty1<Input, Array<T>>,
        adapter: Any,
        convert: (ReferenceImporterImpl<T, T>) -> E
    ): ArrayReference<E> = importCollection(
        property = property,
        elements = getter.then<Array<T>?>(property).map { it?.asList() },
        valueType = ValueType.OfList,
        kind = ::ArrayReferenceImpl,
        adapter = adapter,
        convertElement = convert
    )

    override fun <T, E> importList(
        property: KProperty1<Input, List<T>>,
        adapter: ImportAdapter<T, E>
    ): ListReference<E> = importedList(property, adapter) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, E> importList(
        property: KProperty1<Input, List<T>>,
        adapter: ReferenceImportAdapter<T, E>
    ): ListReference<E> = importedList(property, adapter) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, E> importSet(
        property: KProperty1<Input, Set<T>>,
        adapter: ImportAdapter<T, E>
    ): SetReference<E> = importedSet(property, adapter) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, E> importSet(
        property: KProperty1<Input, Set<T>>,
        adapter: ReferenceImportAdapter<T, E>
    ): SetReference<E> = importedSet(property, adapter) { scope ->
        adapter.run { scope.create() }
    }

    override fun <T, E> importArray(
        property: KProperty1<Input, Array<T>>,
        adapter: ImportAdapter<T, E>
    ): ArrayReference<E> = importedArray(property, adapter) { scope ->
        adapter.run { scope.create() }
    }

    override fun <P, T, E> importPrimitiveArray(
        property: KProperty1<Input, P>,
        elements: (P) -> List<T>,
        adapter: ImportAdapter<T, E>
    ): ArrayReference<E> = importCollection(
        property = property,
        elements = getter.then<P?>(property).map { it?.let(elements) },
        valueType = ValueType.OfList,
        kind = ::ArrayReferenceImpl,
        adapter = adapter,
        convertElement = { scope -> adapter.run { scope.create() } }
    )

    override fun <T, E> importArray(
        property: KProperty1<Input, Array<T>>,
        adapter: ReferenceImportAdapter<T, E>
    ): ArrayReference<E> = importedArray(property, adapter) { scope ->
        adapter.run { scope.create() }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Pair and Triple
    ///////////////////////////////////////////////////////////////////////////

    // Each part is imported like a nested model, under the path of the field.
    private fun <T, I> importPart(
        path: String,
        name: String,
        getter: FieldGetter<Root, T>,
        create: (ReferenceImporterImpl<Root, T>) -> I
    ): I = ReferenceImporterImpl(source, getter, "$path.$name", nullable).use(create)

    private fun <A, B, AI, BI> importedPair(
        property: KProperty1<Input, Pair<A, B>>,
        first: (ReferenceImporterImpl<Root, A>) -> AI,
        second: (ReferenceImporterImpl<Root, B>) -> BI
    ): PairReference<AI, BI> = import(property) { path ->
        val pair = getter.then(property)

        PairReferenceImpl(
            importPart(path, "first", pair.then(Pair<A, B>::first), first),
            importPart(path, "second", pair.then(Pair<A, B>::second), second)
        )
    }

    private fun <A, B, C, AI, BI, CI> importedTriple(
        property: KProperty1<Input, Triple<A, B, C>>,
        first: (ReferenceImporterImpl<Root, A>) -> AI,
        second: (ReferenceImporterImpl<Root, B>) -> BI,
        third: (ReferenceImporterImpl<Root, C>) -> CI
    ): TripleReference<AI, BI, CI> = import(property) { path ->
        val triple = getter.then(property)

        TripleReferenceImpl(
            importPart(path, "first", triple.then(Triple<A, B, C>::first), first),
            importPart(path, "second", triple.then(Triple<A, B, C>::second), second),
            importPart(path, "third", triple.then(Triple<A, B, C>::third), third)
        )
    }

    override fun <A, B, AI, BI> importPair(
        property: KProperty1<Input, Pair<A, B>>,
        first: ImportAdapter<A, AI>,
        second: ImportAdapter<B, BI>
    ): PairReference<AI, BI> = importedPair(
        property = property,
        first = { scope -> first.run { scope.create() } },
        second = { scope -> second.run { scope.create() } }
    )

    override fun <A, B, AI, BI> importPair(
        property: KProperty1<Input, Pair<A, B>>,
        first: ReferenceImportAdapter<A, AI>,
        second: ReferenceImportAdapter<B, BI>
    ): PairReference<AI, BI> = importedPair(
        property = property,
        first = { scope -> first.run { scope.create() } },
        second = { scope -> second.run { scope.create() } }
    )

    override fun <A, B, C, AI, BI, CI> importTriple(
        property: KProperty1<Input, Triple<A, B, C>>,
        first: ImportAdapter<A, AI>,
        second: ImportAdapter<B, BI>,
        third: ImportAdapter<C, CI>
    ): TripleReference<AI, BI, CI> = importedTriple(
        property = property,
        first = { scope -> first.run { scope.create() } },
        second = { scope -> second.run { scope.create() } },
        third = { scope -> third.run { scope.create() } }
    )

    override fun <A, B, C, AI, BI, CI> importTriple(
        property: KProperty1<Input, Triple<A, B, C>>,
        first: ReferenceImportAdapter<A, AI>,
        second: ReferenceImportAdapter<B, BI>,
        third: ReferenceImportAdapter<C, CI>
    ): TripleReference<AI, BI, CI> = importedTriple(
        property = property,
        first = { scope -> first.run { scope.create() } },
        second = { scope -> second.run { scope.create() } },
        third = { scope -> third.run { scope.create() } }
    )

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    override fun <T, E> importFlowCollector(
        property: KProperty1<Input, FlowCollector<T>>,
        adapter: ExportAdapter<E, T>
    ): FlowCollectorReference<E> = import(property) {
        val collector = getter.then<FlowCollector<T>?>(property)
        FlowCollectorReferenceImpl.of(source.collector(collector, adapter), adapter)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Client callback
    ///////////////////////////////////////////////////////////////////////////

    override fun <F : Function<*>> importClientCallback(
        property: KProperty1<Input, F>,
        adapter: ClientCallbackAdapter<F>
    ): ClientCallbackReference<F> = import(property) {
        ClientCallbackReferenceImpl(source.callback(getter.then(property), adapter))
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

    override fun <T> importHandle(
        property: KProperty1<Input, ServerHandle<T>>
    ): HandleReference<T> = import(property) { path -> HandleReferenceImpl(source.handle(path)) }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed
    ///////////////////////////////////////////////////////////////////////////

    private fun <M> importedSealed(
        property: KProperty1<Input, M?>,
        type: SealedType<*>,
        optional: Boolean
    ): SealedReference<M> = import(property) { path ->
        val held = optional || nullable
        SealedReferenceImpl(source.sealed(path, getter.then(property), type, held), held, type)
    }

    override fun <M : Any> importSealed(
        property: KProperty1<Input, M>,
        type: SealedType<M>
    ): SealedReference<M> = importedSealed(property, type, optional = false)

    override fun <M : Any> importOptionalSealed(
        property: KProperty1<Input, M?>,
        type: SealedType<M>
    ): SealedReference<M?> = importedSealed(property, type, optional = true)

    ///////////////////////////////////////////////////////////////////////////
    // Generic
    ///////////////////////////////////////////////////////////////////////////

    // One leaf, the group, the value read back from its fields through the adapter.
    override fun <T, I> importGeneric(
        property: KProperty1<Input, T>,
        adapter: ImportAdapter<T, I>
    ): I = import(property) { path ->
        val group = source.generic(path, getter.then(property), adapter, nullable)
        val element = ElementImportSource<T>(ElementHandle(group::emit))

        ReferenceImporterImpl(element, FieldGetter.self<T>()).use { importer ->
            adapter.run { importer.create() }
        }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    // The value is mapped, then imported like its transfer, under the path of the field.
    override fun <T, M : Mapper<*, *>, X, P> importComposite(
        property: KProperty1<Input, T>,
        mapper: Mapper<T, X>,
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

        CompositeReferenceImpl(inner, mapper)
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
