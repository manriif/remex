package shuttle.client.compiler.block

import shuttle.client.compiler.reference.operand.ElementHandle
import shuttle.client.compiler.reference.twinOf
import shuttle.client.compiler.reference.sealed
import shuttle.client.compiler.reference.SealedReferenceImpl
import shuttle.reference.SealedReference
import shuttle.adapter.SealedTwin
import shuttle.client.compiler.reference.leavesOf
import shuttle.client.compiler.reference.mapLeaves
import shuttle.client.compiler.reference.operand.emitLeaf
import shuttle.client.compiler.variable.LocalVariable
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.field.ExportField

// Emits what a Return does before it jumps to the return label.
internal fun interface ReturnInterceptor<R> {

    fun intercept(block: Block<R>, value: R)
}

///////////////////////////////////////////////////////////////////////////
// Implementations
///////////////////////////////////////////////////////////////////////////

// Stores the exported fields of the returned value into their locals.
internal class ExportInterceptor<R>(private val exports: List<ExportField<R>>) :
    ReturnInterceptor<R> {

    override fun intercept(block: Block<R>, value: R) {
        exports.forEach { export ->
            export.getter.get(value).emitLeaf(block)
            export.variable.store(block)
        }
    }
}

// Stores the leaves of every returned value into cells, one per leaf, created by the first
// Return in the registry of the scope that awaits the task.
// A value of a sealed hierarchy is stored as one leaf, read back as a twin when every Return
// gives the same case.
internal class ResultInterceptor<T>(private val registry: VariableRegistry) : ReturnInterceptor<T> {

    var cells: List<LocalVariable<*>> = emptyList()
        private set

    private var shape: Any? = null
    private val cases = mutableSetOf<Any?>()

    // The returned value, its leaves read from the cells.
    @Suppress("UNCHECKED_CAST")
    val result: T?
        get() {
            val remaining = cells.iterator()
            val read = shape?.mapLeaves { remaining.next() } ?: return null
            val case = cases.singleOrNull()?.let { (read as SealedReferenceImpl<*>).type }
            val element = ElementHandle(cells.first()::emit)
            val twin = case?.let { twinOf(it.cases.single().adapter, element) }

            return (twin ?: read) as T
        }

    override fun intercept(block: Block<T>, value: T) {
        cases += (value as? SealedTwin<*, *>)?.let { it::class }
        val stored = if (value is SealedTwin<*, *>) value.sealed() else value
        val leaves = leavesOf(stored)

        if (shape == null) {
            cells = leaves.map { registry.createLocal("async", it.valueType, temporary = true) }
            shape = stored
        }

        check(leaves.size == cells.size) {
            "Every Return must give a value of the same shape"
        }

        leaves.zip(cells).forEach { (leaf, cell) ->
            leaf.operand.emit(block)
            cell.store(block)
        }
    }
}

// Return takes Nothing in a Launch or a Produce body, so it can never be called.
internal object NothingInterceptor : ReturnInterceptor<Nothing> {

    override fun intercept(block: Block<Nothing>, value: Nothing): Unit = value
}
