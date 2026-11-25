package shuttle.client.compiler.reference.operand

import shuttle.adapter.ClientCallbackAdapter
import shuttle.adapter.SealedType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.client.compiler.block.Operand
import shuttle.client.field.FieldGetter
import shuttle.client.toShortChecking
import shuttle.internal.value.ValueType
import shuttle.resource.ResourceHandle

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
        getter: FieldGetter<Root, Flow<T>>,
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
