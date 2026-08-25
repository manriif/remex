package shuttle.client.program.compile

import shuttle.instruction.Instruction
import shuttle.instruction.ProcedureCall
import shuttle.instruction.ProcedureScope

internal interface ProcedureInstructionResolver : InstructionResolver {

    class Call(
        private val scope: ProcedureScope,
        private val identifier: Short
    ) : ProcedureInstructionResolver {

        override fun ProgramCompiler.resolve(): Instruction =
            ProcedureCall(scope, identifier)
    }
}