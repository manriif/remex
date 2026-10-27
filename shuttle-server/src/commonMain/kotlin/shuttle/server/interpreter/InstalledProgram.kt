package shuttle.server.interpreter

import shuttle.ShuttleBinary
import shuttle.bytecode.Bytecode
import shuttle.instruction.Instruction
import shuttle.value.ValueType

// A program as the client installed it, decoded once and shared by its invocations.
internal class InstalledProgram(binary: ShuttleBinary) {

    val instructions: List<Instruction> = binary.code.instructions().toList()
    val constants: List<RuntimeValue> = binary.constants.map { RuntimeValue.of(it.type, it.value) }
    val locals: List<ValueType<*>> = binary.locals.toList()

    init {
        val version = binary.code.header().version

        check(version == Bytecode.Version) {
            "Bytecode version $version is not supported, the server uses ${Bytecode.Version}"
        }
    }
}
