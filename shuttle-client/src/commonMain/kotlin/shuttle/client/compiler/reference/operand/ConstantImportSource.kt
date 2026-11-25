package shuttle.client.compiler.reference.operand

import shuttle.adapter.ClientCallbackAdapter
import shuttle.adapter.SealedType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import shuttle.adapter.ExportAdapter
import shuttle.adapter.ImportAdapter
import shuttle.client.compiler.block.InstructionOperand.Companion.toOperand
import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.literal.LiteralOperand
import shuttle.client.field.FieldGetter
import shuttle.internal.instruction.NullLiteralInstruction
import shuttle.internal.session.Leaf
import shuttle.internal.session.leaf
import shuttle.internal.value.ValueType
import shuttle.resource.ResourceHandle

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
        getter: FieldGetter<Root, Flow<T>>,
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
