package remex.server.interpreter

import remex.internal.RemexBinary
import remex.internal.instruction.Instruction
import remex.internal.session.ProgramLayouts
import remex.internal.value.ValueType

/**
 * A program as the client installed it, decoded once and shared by its invocations.
 */
internal class InstalledProgram(binary: RemexBinary) {

    val instructions: List<Instruction> = binary.code.instructions().toList()
    private val constants = binary.constants.map { RuntimeValue.of(it.type, it.value) }
    val locals: List<ValueType<*>> = binary.locals
    val layouts: ProgramLayouts = binary.layouts

    /**
     * A byte array is mutable, so each load of a literal gets its own copy.
     */
    fun constant(index: Short): RuntimeValue = when (val constant = constants[index.toInt()]) {
        is RuntimeValue.OfByteArray -> RuntimeValue.OfByteArray(constant.value.copyOf())
        else -> constant
    }
}
