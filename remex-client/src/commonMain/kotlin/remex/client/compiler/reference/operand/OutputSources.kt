package remex.client.compiler.reference.operand

import remex.adapter.LeafAdapter
import remex.client.compiler.block.Operand
import remex.client.compiler.variable.LocalVariable
import remex.client.compiler.variable.VariableRegistry
import remex.client.toShortChecking
import remex.internal.instruction.PullExceptionInstruction

/**
 * The output of an invocable. Each leaf gets a temporary local, which the invocable writes
 * before it returns. The [locals] are kept in the order of the leaves.
 */
internal class LocalsSource(
    private val registry: VariableRegistry,
    private val locals: MutableList<LocalVariable<*>>
) : LeafSource {

    override fun leaf(path: String, adapter: LeafAdapter<*, *>, nullable: Boolean): Operand =
        registry.createLocal(path, leafType(adapter, nullable), temporary = true).also(locals::add)
}

/**
 * The data of a fault. Each leaf is read from the [throwable] when used, as the fault of the
 * [identifier].
 */
internal class ThrowableSource(
    private val throwable: Operand,
    private val namespace: Short,
    private val identifier: Short
) : LeafSource {

    private var field = 0

    override fun leaf(path: String, adapter: LeafAdapter<*, *>, nullable: Boolean): Operand {
        val index = field++.toShortChecking { "Reached the maximum number of fault fields" }

        return Operand { block ->
            throwable.emit(block)
            block.addInstruction(PullExceptionInstruction(namespace, identifier, index))
        }
    }
}
