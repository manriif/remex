package shuttle.client.compiler.reference.operand

import shuttle.client.stream.InputCallback
import shuttle.adapter.ClientCallbackAdapter
import shuttle.client.adapter.ReferenceImportAdapter
import shuttle.client.field.SealedEncoder
import shuttle.adapter.SealedType
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.client.adapter.ReferenceImporterImpl
import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralOperand
import shuttle.client.compiler.variable.PullOperand
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.field.FieldEncoder
import shuttle.client.field.FieldGetter
import shuttle.client.field.ImportField
import shuttle.client.field.CollectionEncoder
import shuttle.client.field.GenericEncoder
import shuttle.client.field.MapEncoder
import shuttle.client.field.ResourceEncoder
import shuttle.client.field.resourceType
import shuttle.client.field.ValueEncoder
import shuttle.client.stream.Stream
import shuttle.client.stream.StreamCollector
import shuttle.client.stream.StreamLayout
import shuttle.client.stream.StreamSource
import shuttle.internal.instruction.ImportCallbackLambdaInstruction
import shuttle.internal.instruction.ImportCollectorStreamInstruction
import shuttle.internal.instruction.ImportStreamInstruction
import shuttle.internal.instruction.NullLiteralInstruction
import shuttle.internal.session.Leaf
import shuttle.internal.session.leaf
import shuttle.internal.toShortChecking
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
        getter: FieldGetter<Root, StreamSource<T>>,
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

internal class RootImportSource<Root>(
    private val registry: VariableRegistry,
    private val imports: MutableList<ImportField<Root>>,
    private val streams: MutableList<Stream<Root, *>>,
    private val collectors: MutableList<StreamCollector<Root, *>>,
    private val callbacks: MutableList<InputCallback<Root, *>>
) : ImportSource<Root> {

    override fun <T> field(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>
    ): Operand {
        val variable = registry.createLocal(path, valueType)
        imports.add(ImportField(variable, ValueEncoder(getter, valueType)))
        return PullOperand(variable)
    }

    override fun resource(
        path: String,
        getter: FieldGetter<Root, ResourceHandle<*>?>,
        nullable: Boolean
    ): Operand {
        val variable = registry.createLocal(path, resourceType(nullable))
        imports.add(ImportField(variable, ResourceEncoder(getter, nullable)))
        return PullOperand(variable)
    }

    override fun handle(path: String): Operand = error(HANDLE_FROM_CLIENT)

    override fun <T> stream(
        getter: FieldGetter<Root, StreamSource<T>>,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        val identifier = streams.size.toShortChecking {
            "Reached the maximum number of streams"
        }

        streams.add(createStream(getter, adapter, convertElement))
        return ImportStreamInstruction(identifier).toOperand()
    }

    override fun <T> list(
        path: String,
        kind: ValueType.Elements,
        getter: FieldGetter<Root, List<T>?>,
        nullable: Boolean,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        val encoder = CollectionEncoder(getter, kind, adapter, nullable) {
            leafEncoders(convertElement)
        }

        return imported(path, if (nullable) ValueType.nullable(kind) else kind, encoder)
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
        val type = if (nullable) ValueType.nullable(ValueType.OfMap) else ValueType.OfMap

        val encoder = MapEncoder(
            getter = getter,
            nullable = nullable,
            keyAdapter = keyAdapter,
            valueAdapter = valueAdapter,
            keys = { leafEncoders(convertKey) },
            values = { leafEncoders(convertValue) }
        )

        return imported(path, type, encoder)
    }

    private fun imported(path: String, type: ValueType<*>, encoder: FieldEncoder<Root>): Operand {
        val variable = registry.createLocal(path, type)
        imports.add(ImportField(variable, encoder))
        return PullOperand(variable)
    }

    override fun <T> collector(
        getter: FieldGetter<Root, FlowCollector<T>?>,
        adapter: ExportAdapter<*, T>
    ): Operand {
        val identifier = collectors.size.toShortChecking {
            "Reached the maximum number of flow collectors"
        }

        collectors.add(StreamCollector(getter, adapter))
        return ImportCollectorStreamInstruction(identifier).toOperand()
    }

    override fun <F : Function<*>> callback(
        getter: FieldGetter<Root, F>,
        adapter: ClientCallbackAdapter<F>
    ): Operand {
        val identifier = callbacks.size.toShortChecking {
            "Reached the maximum number of callbacks"
        }

        callbacks.add(InputCallback(getter, adapter))
        return ImportCallbackLambdaInstruction(identifier).toOperand()
    }

    override fun <T> sealed(
        path: String,
        getter: FieldGetter<Root, T?>,
        type: SealedType<*>,
        nullable: Boolean
    ): Operand {
        val valueType = if (nullable) ValueType.nullable(ValueType.OfSealed) else ValueType.OfSealed
        return imported(path, valueType, SealedEncoder(getter, type, nullable))
    }

    override fun <T> generic(
        path: String,
        getter: FieldGetter<Root, T>,
        adapter: ImportAdapter<*, *>,
        nullable: Boolean
    ): Operand {
        val valueType = if (nullable) ValueType.nullable(ValueType.OfSealed) else ValueType.OfSealed
        return imported(path, valueType, GenericEncoder(getter, adapter, nullable))
    }
}

// Element fields and nested streams are identified by their position in convert order.
// Two flows converted by the same adapter share the same positions.
// Reads the fields of a value known when the program is built, as constants.
// It serves composite literals, whose transfers never hold streams, and the shapes of typed
// nulls, whose absent models hold none.
internal class ConstantImportSource<Root>(private val root: Root) : ImportSource<Root> {

    override fun <T> field(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>
    ): Operand {
        return when (val leaf = valueType.leaf(getter.get(root))) {
            null -> NullLiteralInstruction.toOperand()
            is Leaf.OfValue -> LiteralOperand(leaf.builtin)
            is Leaf.OfResource -> error("A literal cannot hold a resource")

            is Leaf.OfList, is Leaf.OfSet, is Leaf.OfMap -> {
                error("A literal cannot hold a collection")
            }

            is Leaf.OfFlow -> error("A literal cannot hold a flow")
            is Leaf.OfSealed -> error("A literal cannot hold a sealed value")
        }
    }

    override fun resource(
        path: String,
        getter: FieldGetter<Root, ResourceHandle<*>?>,
        nullable: Boolean
    ): Operand = error("A literal cannot hold a resource")

    // An absent model, the shape of a typed null, holds no handle.
    override fun handle(path: String): Operand = absent { "A literal cannot hold a handle" }

    // An absent model, the shape of a typed null, holds no stream.
    override fun <T> stream(
        getter: FieldGetter<Root, StreamSource<T>>,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand = absent { "A literal cannot hold a flow" }

    override fun <T> list(
        path: String,
        kind: ValueType.Elements,
        getter: FieldGetter<Root, List<T>?>,
        nullable: Boolean,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand = absent { "A literal cannot hold a collection" }

    override fun <K, V> map(
        path: String,
        getter: FieldGetter<Root, Map<K, V>?>,
        nullable: Boolean,
        keyAdapter: Any,
        valueAdapter: Any,
        convertKey: (ImportSource<K>) -> Unit,
        convertValue: (ImportSource<V>) -> Unit
    ): Operand = absent { "A literal cannot hold a map" }

    override fun <T> collector(
        getter: FieldGetter<Root, FlowCollector<T>?>,
        adapter: ExportAdapter<*, T>
    ): Operand = absent { "A literal cannot hold a flow collector" }

    override fun <F : Function<*>> callback(
        getter: FieldGetter<Root, F>,
        adapter: ClientCallbackAdapter<F>
    ): Operand = absent { "A literal cannot hold a callback" }

    override fun <T> sealed(
        path: String,
        getter: FieldGetter<Root, T?>,
        type: SealedType<*>,
        nullable: Boolean
    ): Operand = absent { "A literal cannot hold a sealed value" }

    override fun <T> generic(
        path: String,
        getter: FieldGetter<Root, T>,
        adapter: ImportAdapter<*, *>,
        nullable: Boolean
    ): Operand = absent { "A literal cannot hold a value of a type parameter" }

    private fun absent(message: () -> String): Operand {
        check(root == null, message)
        return NullLiteralInstruction.toOperand()
    }
}

// A value of an entry starts after its key.
internal class ElementImportSource<Root>(
    private val iteration: ElementHandle,
    firstField: Int = 0
) : ImportSource<Root> {

    private var fieldPosition = firstField
    private var streamPosition = 0

    private fun nextPosition(position: Int): Short = position.toShortChecking {
        "Reached the maximum number of element fields"
    }

    override fun <T> field(
        path: String,
        valueType: ValueType<T>,
        getter: FieldGetter<Root, T>
    ): Operand = StreamPullOperand(iteration, nextPosition(fieldPosition++))

    override fun resource(
        path: String,
        getter: FieldGetter<Root, ResourceHandle<*>?>,
        nullable: Boolean
    ): Operand = StreamPullOperand(iteration, nextPosition(fieldPosition++))

    override fun handle(path: String): Operand =
        StreamPullOperand(iteration, nextPosition(fieldPosition++))

    override fun <T> stream(
        getter: FieldGetter<Root, StreamSource<T>>,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand = ImportNestedStreamOperand(iteration, nextPosition(streamPosition++))

    // A collection or a map held by an element is one of its fields.
    override fun <T> list(
        path: String,
        kind: ValueType.Elements,
        getter: FieldGetter<Root, List<T>?>,
        nullable: Boolean,
        adapter: Any,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand = StreamPullOperand(iteration, nextPosition(fieldPosition++))

    override fun <K, V> map(
        path: String,
        getter: FieldGetter<Root, Map<K, V>?>,
        nullable: Boolean,
        keyAdapter: Any,
        valueAdapter: Any,
        convertKey: (ImportSource<K>) -> Unit,
        convertValue: (ImportSource<V>) -> Unit
    ): Operand = StreamPullOperand(iteration, nextPosition(fieldPosition++))

    override fun <T> collector(
        getter: FieldGetter<Root, FlowCollector<T>?>,
        adapter: ExportAdapter<*, T>
    ): Operand = error("A flow element cannot hold a flow collector")

    override fun <F : Function<*>> callback(
        getter: FieldGetter<Root, F>,
        adapter: ClientCallbackAdapter<F>
    ): Operand = error("A flow element cannot hold a callback")

    // A sealed value held by an element is one of its fields.
    override fun <T> sealed(
        path: String,
        getter: FieldGetter<Root, T?>,
        type: SealedType<*>,
        nullable: Boolean
    ): Operand = StreamPullOperand(iteration, nextPosition(fieldPosition++))

    override fun <T> generic(
        path: String,
        getter: FieldGetter<Root, T>,
        adapter: ImportAdapter<*, *>,
        nullable: Boolean
    ): Operand = StreamPullOperand(iteration, nextPosition(fieldPosition++))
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
        getter: FieldGetter<Root, StreamSource<T>>,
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

private const val HANDLE_FROM_CLIENT = "A handle never comes from the client"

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

private fun <Input, T> createStream(
    getter: FieldGetter<Input, StreamSource<T>>,
    adapter: Any,
    convertElement: (ImportSource<T>) -> Unit
): Stream<Input, T> = Stream(getter, adapter) { layoutOf(convertElement) }

// The encoders of the leaves of a collection element or a map key or value, which holds no flow.
private fun <T> leafEncoders(convert: (ImportSource<T>) -> Unit): List<FieldEncoder<T>> {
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

