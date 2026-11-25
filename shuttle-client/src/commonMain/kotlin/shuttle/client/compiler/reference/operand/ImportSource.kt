package shuttle.client.compiler.reference.operand

import shuttle.adapter.ClientCallbackAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.field.SealedEncoder
import shuttle.adapter.SealedType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.client.adapter.ReferenceImporterImpl
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand
import shuttle.client.field.FieldEncoder
import shuttle.client.field.FieldGetter
import shuttle.client.field.CollectionEncoder
import shuttle.client.field.GenericEncoder
import shuttle.client.field.MapEncoder
import shuttle.client.field.ResourceEncoder
import shuttle.client.field.ValueEncoder
import shuttle.client.stream.Stream
import shuttle.client.stream.StreamLayout
import shuttle.internal.value.ValueType
import shuttle.resource.ResourceHandle

internal sealed interface ImportSource<Root> {

    fun <T> field(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>
    ): Operand

    // A nullable resource is null for a nullable handle, or below an absent model.
    fun resource(
        path: String,
        getter: FieldGetter<Root, ResourceHandle<*>?>,
        nullable: Boolean
    ): Operand

    // A handle never comes from the client, only from the elements of a server collection.
    fun handle(path: String): Operand

    // The adapter of the elements finds their layout again in a model holding itself.
    fun <T> stream(
        getter: FieldGetter<Root, Flow<T>>,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand

    // A collection comes whole with the inputs, as the list of its elements. A nullable one is
    // null for a nullable collection, or below an absent model. The adapter of the elements finds
    // their layout again in a model holding itself.
    fun <T> list(
        path: String,
        kind: ValueType.Elements,
        getter: FieldGetter<Root, List<T>?>,
        nullable: Boolean,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand

    fun <K, V> map(
        path: String,
        getter: FieldGetter<Root, Map<K, V>?>,
        nullable: Boolean,
        keyAdapter: Any,
        valueAdapter: Any,
        convertKey: (ImportSource<K>) -> Unit,
        convertValue: (ImportSource<V>) -> Unit
    ): Operand

    fun <T> collector(
        getter: FieldGetter<Root, FlowCollector<T>?>,
        adapter: ExportAdapter<*, T>
    ): Operand

    // A callback of the client, which only an input holds, by its index among them.
    fun <F : Function<*>> callback(
        getter: FieldGetter<Root, F>,
        adapter: ClientCallbackAdapter<F>
    ): Operand

    // A sealed value comes with the inputs, as its case and the leaves of that case. A nullable
    // one is null for a nullable value, or below an absent model.
    fun <T> sealed(
        path: String,
        getter: FieldGetter<Root, T?>,
        type: SealedType<*>,
        nullable: Boolean
    ): Operand

    // A value of a type parameter of a function: one leaf holding the leaves of its adapter.
    fun <T> generic(
        path: String,
        getter: FieldGetter<Root, T>,
        adapter: ImportAdapter<*, *>,
        nullable: Boolean
    ): Operand
}

// Collects what the client needs to serve an element, in the same order as ElementImportSource.
private class RegistrationImportSource<Root> : ImportSource<Root> {

    val encoders = mutableListOf<FieldEncoder<Root>>()
    val streams = mutableListOf<Stream<Root, *>>()

    override fun <T> field(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>
    ): Operand {
        encoders.add(ValueEncoder(getter, valueType))
        return UnboundOperand
    }

    override fun resource(
        path: String,
        getter: FieldGetter<Root, ResourceHandle<*>?>,
        nullable: Boolean
    ): Operand {
        encoders.add(ResourceEncoder(getter, nullable))
        return UnboundOperand
    }

    override fun handle(path: String): Operand = error(HANDLE_FROM_CLIENT)

    override fun <T> stream(
        getter: FieldGetter<Root, Flow<T>>,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        streams.add(createStream(getter, adapter, convertElement))
        return UnboundOperand
    }

    override fun <T> list(
        path: String,
        kind: ValueType.Elements,
        getter: FieldGetter<Root, List<T>?>,
        nullable: Boolean,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        encoders += CollectionEncoder(getter, kind, adapter, nullable) {
            leafEncoders(convertElement)
        }

        return UnboundOperand
    }

    override fun <K, V> map(
        path: String,
        getter: FieldGetter<Root, Map<K, V>?>,
        nullable: Boolean,
        keyAdapter: Any,
        valueAdapter: Any,
        convertKey: (ImportSource<K>) -> Unit,
        convertValue: (ImportSource<V>) -> Unit
    ): Operand {
        encoders += MapEncoder(
            getter = getter,
            nullable = nullable,
            keyAdapter = keyAdapter,
            valueAdapter = valueAdapter,
            keys = { leafEncoders(convertKey) },
            values = { leafEncoders(convertValue) }
        )

        return UnboundOperand
    }

    override fun <T> collector(
        getter: FieldGetter<Root, FlowCollector<T>?>,
        adapter: ExportAdapter<*, T>
    ): Operand = error("A flow element cannot hold a flow collector")

    override fun <F : Function<*>> callback(
        getter: FieldGetter<Root, F>,
        adapter: ClientCallbackAdapter<F>
    ): Operand = error("A flow element cannot hold a callback")

    override fun <T> sealed(
        path: String,
        getter: FieldGetter<Root, T?>,
        type: SealedType<*>,
        nullable: Boolean
    ): Operand {
        encoders.add(SealedEncoder(getter, type, nullable))
        return UnboundOperand
    }

    override fun <T> generic(
        path: String,
        getter: FieldGetter<Root, T>,
        adapter: ImportAdapter<*, *>,
        nullable: Boolean
    ): Operand {
        encoders.add(GenericEncoder(getter, adapter, nullable))
        return UnboundOperand
    }
}

internal const val HANDLE_FROM_CLIENT = "A handle never comes from the client"

private object UnboundOperand : Operand {

    override fun emit(block: Block<*>) {
        error("A registration operand cannot be emitted")
    }
}

// The encoders of the leaves of a model, which holds no streams, in the order of its adapter.
internal fun <T> ImportAdapter<T, *>.encoders(): List<FieldEncoder<T>> = encoders { importer ->
    val _ = importer.create()
}

// Same, for the adapter of a case of a sealed hierarchy, which imports its value for a function or
// for a program.
@Suppress("UNCHECKED_CAST")
internal fun caseEncoders(adapter: Any): List<FieldEncoder<Any?>> = when (adapter) {
    is ReferenceImportAdapter<*, *> -> encoders { importer ->
        val _ = (adapter as ReferenceImportAdapter<Any?, *>).run { importer.create() }
    }

    is ImportAdapter<*, *> -> encoders { importer ->
        val _ = (adapter as ImportAdapter<Any?, *>).run { importer.create() }
    }

    else -> error("$adapter does not import a case")
}

private fun <T> encoders(create: (ReferenceImporterImpl<T, T>) -> Unit): List<FieldEncoder<T>> {
    val source = RegistrationImportSource<T>()

    ReferenceImporterImpl(source = source, getter = FieldGetter.self<T>()).use(create)

    check(source.streams.isEmpty()) { "A model of leaves only holds no stream" }

    return source.encoders
}

internal fun <Input, T> createStream(
    getter: FieldGetter<Input, Flow<T>>,
    adapter: Any,
    convertElement: (ImportSource<T>) -> Unit
): Stream<Input, T> = Stream(getter, adapter) { layoutOf(convertElement) }

// The encoders of the leaves of a collection element or a map key or value, which holds no flow.
internal fun <T> leafEncoders(convert: (ImportSource<T>) -> Unit): List<FieldEncoder<T>> {
    val layout = layoutOf(convert)

    check(layout.streams.isEmpty()) { "A collection element cannot hold a flow" }

    return layout.encoders
}

// The encoders of the leaves of the result of a callback, which holds no flow.
@Suppress("UNCHECKED_CAST")
internal fun resultEncoders(adapter: ImportAdapter<*, *>): List<FieldEncoder<Any?>> =
    leafEncoders { source ->
        ReferenceImporterImpl(source, FieldGetter.self()).use { importer ->
            val _ = (adapter as ImportAdapter<Any?, *>).run { importer.create() }
        }
    }

// The encoders and nested streams of an element, in convert order.
private fun <T> layoutOf(convertElement: (ImportSource<T>) -> Unit): StreamLayout<T> {
    val source = RegistrationImportSource<T>()
    convertElement(source)
    return StreamLayout(source.encoders, source.streams)
}
