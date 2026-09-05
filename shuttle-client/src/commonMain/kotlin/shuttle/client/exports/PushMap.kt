package shuttle.client.exports

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.value.ValueType

internal class PushMap(
    private val compilation: Compilation,
    private val map: MutableMap<Short, Pusher<*>>
) {

    fun <T> export(
        name: String,
        type: ValueType<T>
    ): NamedExport<T> {
        val export = NamedExport<T>(name)
        val variable = compilation.variables.createExported(, type)
        val pusher = Pusher(export, variable.type)

        check(map.put(variable.index, pusher) == null) {
            "A pusher is already associated with the given variable"
        }

        compilation.currentBlock.run {
            addInstruction(VariableInstructionResolver.Store(variable))
            addInstruction(VariableInstructionResolver.Push(variable))
        }

        return export
    }
}