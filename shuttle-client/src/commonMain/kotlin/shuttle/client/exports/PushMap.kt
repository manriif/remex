package shuttle.client.exports

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.WritableVariable
import shuttle.value.ValueType

internal class PushMap(
    private val compilation: Compilation,
    private val map: MutableMap<Short, Pusher<*>>
) {

    fun <T> register(
        export: NamedExport<T>,
        type: ValueType<T>
    ): WritableVariable<T> {
        val variable = compilation.variables.createExported(export.name, type)
        val pusher = Pusher(export, variable.type)

        check(map.put(variable.index, pusher) == null) {
            "A pusher is already associated with the given variable"
        }

        compilation.currentBlock.addInstruction(VariableInstructionResolver.Push(variable))
        return variable
    }
}