package shuttle.client.imports

import shuttle.client.compiler.Compilation
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.ReadableVariable
import shuttle.value.ValueType
import kotlin.reflect.KProperty1

internal class PullMap<Input>(
    private val compilation: Compilation,
    private val map: MutableMap<Short, Puller<Input, *>>,
) {

    fun <T> createVariable(
        name: String,
        type: ValueType<T>,
        property: KProperty1<Input, T>
    ): ReadableVariable<T> {
        val variable = compilation.variables.createImported(name, type)
        val puller = Puller(property, variable.type)

        check(map.put(variable.index, puller) == null) {
            "A puller is already associated with the given variable"
        }

        compilation.currentBlock.addInstruction(VariableInstructionResolver.Pull(variable))
        return variable
    }
}