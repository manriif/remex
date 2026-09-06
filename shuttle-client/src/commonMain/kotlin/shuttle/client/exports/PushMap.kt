package shuttle.client.exports

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.value.ValueType
import kotlin.jvm.JvmInline

@JvmInline
internal value class PushMap(private val map: MutableMap<Short, Pusher<*>>) {

    fun <T> export(
        compilation: Compilation,
        name: String,
        type: ValueType<T>
    ): NamedExport<T> {
        val export = NamedExport<T>("${compilation.name}#${name}")
        val variable = compilation.variables.createExported(name, type)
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