package shuttle.client.imports

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.instructions.VariableInstructionResolver
import shuttle.client.compiler.references.ReadableVariable
import shuttle.value.ValueType
import kotlin.jvm.JvmInline

@JvmInline
internal value class PullMap<Input>(private val map: MutableMap<Short, Puller<Input, *>>) {

    fun <T> createVariable(
        block: Block,
        name: String,
        type: ValueType<T>,
        resolver: PullResolver<Input, T>
    ): ReadableVariable<T> {
        val variable = block.variables.createImported(name, type)
        val puller = Puller(resolver, variable.type)

        check(map.put(variable.index, puller) == null) {
            "A puller is already associated with the given variable"
        }

        block.addInstruction(VariableInstructionResolver.Pull(variable))
        return variable
    }
}