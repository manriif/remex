package shuttle.client.compiler.reference.operand

import shuttle.client.compiler.block.Operand
import shuttle.client.compiler.variable.VariableRegistry
import shuttle.client.dsl.reference.Reference
import shuttle.client.field.ExportField
import shuttle.client.field.FieldGetter
import shuttle.toShortChecking
import shuttle.value.ValueType

internal sealed interface ExportTarget<Root> {

    fun leaf(
        path: String,
        valueType: ValueType<*>,
        getter: FieldGetter<Root, Reference<*>>
    ): Operand
}

internal class RootExportTarget<Root>(
    private val registry: VariableRegistry,
    private val exports: MutableList<ExportField<Root>>
) : ExportTarget<Root> {

    override fun leaf(
        path: String,
        valueType: ValueType<*>,
        getter: FieldGetter<Root, Reference<*>>
    ): Operand {
        val variable = registry.createLocal(path, valueType)
        exports.add(ExportField(getter, variable))
        return variable
    }
}

// The server decomposes its own elements, so a leaf is identified by its position in the description.
internal class ElementExportTarget<Root>(private val iteration: StreamIteration) : ExportTarget<Root> {

    private var position = 0

    override fun leaf(
        path: String,
        valueType: ValueType<*>,
        getter: FieldGetter<Root, Reference<*>>
    ): Operand {
        val field = position++.toShortChecking {
            "Reached the maximum number of flow element fields"
        }

        return StreamPullOperand(iteration, field)
    }
}
