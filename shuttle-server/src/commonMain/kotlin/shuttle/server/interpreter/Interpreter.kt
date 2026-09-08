package shuttle.server.interpreter

import shuttle.instruction.Abort
import shuttle.instruction.CallBuiltin
import shuttle.instruction.CallProxy
import shuttle.instruction.ConstantLoad
import shuttle.instruction.CatchEvalBuiltin
import shuttle.instruction.CatchEvalProxy
import shuttle.instruction.CatchEnd
import shuttle.instruction.CatchStart
import shuttle.instruction.CatchThrow
import shuttle.instruction.ExportPush
import shuttle.instruction.ExportStore
import shuttle.instruction.ImportLoad
import shuttle.instruction.ImportPull
import shuttle.instruction.InitializedLoad
import shuttle.instruction.InitializedStore
import shuttle.instruction.Instruction
import shuttle.instruction.Jump
import shuttle.instruction.JumpIfFalse
import shuttle.instruction.JumpIfTrue
import shuttle.instruction.Return
import shuttle.instruction.UninitializedLoad
import shuttle.instruction.UninitializedStore
import shuttle.server.exception.ThrowableIdentifier

internal class Interpreter(
    private val instructions: Array<Instruction>,
    private val builtinThrowIds: Map<Short, ThrowableIdentifier>,
    private val proxyThrowIds: Map<Short, ThrowableIdentifier>
) {

    val throwIds = mutableListOf<ThrowableIdentifier>()
    var instructionPointer = 0

    ///////////////////////////////////////////////////////////////////////////
    // Looping
    ///////////////////////////////////////////////////////////////////////////

    suspend fun loop(throwable: Throwable? = null): Unit = try {
        while (instructionPointer < instructions.size) {
            when (val instruction = instructions[instructionPointer++]) {
                is CallBuiltin -> TODO()
                is CallProxy -> TODO()
                is Jump -> TODO()
                is JumpIfFalse -> TODO()
                is JumpIfTrue -> TODO()
                is ExportPush -> TODO()
                is ImportPull -> TODO()
                is ConstantLoad -> TODO()
                is ImportLoad -> TODO()
                is InitializedLoad -> TODO()
                is UninitializedLoad -> TODO()
                is ExportStore -> TODO()
                is InitializedStore -> TODO()
                is UninitializedStore -> TODO()
                Abort -> TODO()
                Return -> TODO()
                CatchStart -> loopCatching()
                CatchEnd -> throw CatchBlockComplete()
                CatchThrow -> throw throwable ?: TODO("Invalid code")
                is CatchEvalBuiltin -> throwIds = builtinThrowIds[instruction.identifier]
                is CatchEvalProxy -> TODO()
            }
        }
    } catch (other: Throwable) {

    }

    suspend fun execute() {
        loop()
    }

    ///////////////////////////////////////////////////////////////////////////
    // Exception
    ///////////////////////////////////////////////////////////////////////////

    private class CatchBlockComplete : Throwable()

    private fun addThrowableIdentifier(throwId: ThrowableIdentifier) {
        throwId
    }

    private suspend inline fun loopCatching() {
        try {
            loop()
        } catch (_: CatchBlockComplete) {
            throwIds.clear()
        } catch (cause: Throwable) {
            if (throwIds.any { it.identify(cause) }) {

            }

                loop(cause)
        }

        TODO("CatchBlockComplete not dispatched")
    }
}