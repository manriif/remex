package shuttle.server.interpreter

import shuttle.internal.ShuttleBinary
import shuttle.internal.instruction.Instruction
import shuttle.internal.session.ProgramLayouts
import shuttle.internal.value.ValueType

// A program as the client installed it, decoded once and shared by its invocations.
internal class InstalledProgram(binary: ShuttleBinary) {

    val instructions: List<Instruction> = binary.code.instructions().toList()
    val constants: List<RuntimeValue> = binary.constants.map { RuntimeValue.of(it.type, it.value) }
    val locals: List<ValueType<*>> = binary.locals
    val layouts: ProgramLayouts = binary.layouts
}
