package shuttle.client.compiler.reference.operand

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
import shuttle.client.field.ListEncoder
import shuttle.client.field.ResourceEncoder
import shuttle.client.field.resourceType
import shuttle.client.field.ValueEncoder
import shuttle.client.stream.Stream
import shuttle.client.stream.StreamCollector
import shuttle.client.stream.StreamLayout
import shuttle.client.stream.StreamSource
import shuttle.instruction.ImportCollectorStreamInstruction
import shuttle.instruction.ImportStreamInstruction
import shuttle.instruction.NullLiteralInstruction
import shuttle.resource.ResourceHandle
import shuttle.session.Leaf
import shuttle.session.leaf
import shuttle.toShortChecking
import shuttle.value.ValueType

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

    fun <T> stream(
        getter: FieldGetter<Root, StreamSource<T>>,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand

    // A list comes whole with the inputs. A nullable one is null below an absent model.
    fun <T> list(
        path: String,
        getter: FieldGetter<Root, List<T>?>,
        nullable: Boolean,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand

    fun <T> collector(
        getter: FieldGetter<Root, FlowCollector<T>>,
        adapter: ExportAdapter<*, T>
    ): Operand
}

internal class RootImportSource<Root>(
    private val registry: VariableRegistry,
    private val imports: MutableList<ImportField<Root>>,
    private val streams: MutableList<Stream<Root, *>>,
    private val collectors: MutableList<StreamCollector<Root, *>>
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

    override fun <T> stream(
        getter: FieldGetter<Root, StreamSource<T>>,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        val identifier = streams.size.toShortChecking {
            "Reached the maximum number of streams"
        }

        streams.add(createStream(getter, convertElement))
        return ImportStreamInstruction(identifier).toOperand()
    }

    override fun <T> list(
        path: String,
        getter: FieldGetter<Root, List<T>?>,
        nullable: Boolean,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        val type = if (nullable) ValueType.nullable(ValueType.OfList) else ValueType.OfList
        val variable = registry.createLocal(path, type)
        val layout = layoutOf(convertElement)

        check(layout.streams.isEmpty()) { "A collection element cannot hold a flow" }

        imports.add(ImportField(variable, ListEncoder(getter, layout.encoders, nullable)))
        return PullOperand(variable)
    }

    override fun <T> collector(
        getter: FieldGetter<Root, FlowCollector<T>>,
        adapter: ExportAdapter<*, T>
    ): Operand {
        val identifier = collectors.size.toShortChecking {
            "Reached the maximum number of flow collectors"
        }

        collectors.add(StreamCollector(getter, adapter))
        return ImportCollectorStreamInstruction(identifier).toOperand()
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
            is Leaf.OfList -> error("A literal cannot hold a list")
        }
    }

    override fun resource(
        path: String,
        getter: FieldGetter<Root, ResourceHandle<*>?>,
        nullable: Boolean
    ): Operand = error("A literal cannot hold a resource")

    // An absent model, the shape of a typed null, holds no stream.
    override fun <T> stream(
        getter: FieldGetter<Root, StreamSource<T>>,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand = absent { "A literal cannot hold a flow" }

    override fun <T> list(
        path: String,
        getter: FieldGetter<Root, List<T>?>,
        nullable: Boolean,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand = absent { "A literal cannot hold a list" }

    override fun <T> collector(
        getter: FieldGetter<Root, FlowCollector<T>>,
        adapter: ExportAdapter<*, T>
    ): Operand = absent { "A literal cannot hold a flow collector" }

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

    override fun <T> stream(
        getter: FieldGetter<Root, StreamSource<T>>,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand = ImportNestedStreamOperand(iteration, nextPosition(streamPosition++))

    // A collection held by an element is one of its fields.
    override fun <T> list(
        path: String,
        getter: FieldGetter<Root, List<T>?>,
        nullable: Boolean,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand = StreamPullOperand(iteration, nextPosition(fieldPosition++))

    override fun <T> collector(
        getter: FieldGetter<Root, FlowCollector<T>>,
        adapter: ExportAdapter<*, T>
    ): Operand = error("A flow element cannot hold a flow collector")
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

    override fun <T> stream(
        getter: FieldGetter<Root, StreamSource<T>>,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        streams.add(createStream(getter, convertElement))
        return UnboundOperand
    }

    override fun <T> list(
        path: String,
        getter: FieldGetter<Root, List<T>?>,
        nullable: Boolean,
        convertElement: (ImportSource<T>) -> Unit
    ): Operand {
        val layout = layoutOf(convertElement)

        check(layout.streams.isEmpty()) { "A collection element cannot hold a flow" }

        encoders.add(ListEncoder(getter, layout.encoders, nullable))
        return UnboundOperand
    }

    override fun <T> collector(
        getter: FieldGetter<Root, FlowCollector<T>>,
        adapter: ExportAdapter<*, T>
    ): Operand = error("A flow element cannot hold a flow collector")
}

private object UnboundOperand : Operand {

    override fun emit(block: Block<*>) {
        error("A registration operand cannot be emitted")
    }
}

// The encoders of the leaves of a model, which holds no streams, in the order of its adapter.
internal fun <T> ImportAdapter<T, *>.encoders(): List<FieldEncoder<T>> {
    val source = RegistrationImportSource<T>()

    ReferenceImporterImpl(source = source, getter = FieldGetter.self<T>()).use { importer ->
        val _ = importer.create()
    }

    check(source.streams.isEmpty()) { "A model of leaves only holds no stream" }

    return source.encoders
}

private fun <Input, T> createStream(
    getter: FieldGetter<Input, StreamSource<T>>,
    convertElement: (ImportSource<T>) -> Unit
): Stream<Input, T> = Stream(getter) { layoutOf(convertElement) }

// The encoders and nested streams of an element, in convert order.
private fun <T> layoutOf(convertElement: (ImportSource<T>) -> Unit): StreamLayout<T> {
    val source = RegistrationImportSource<T>()
    convertElement(source)
    return StreamLayout(source.encoders, source.streams)
}

