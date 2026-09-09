package shuttle.server.interpreter

import shuttle.instruction.AbortInstruction
import shuttle.instruction.CallBuiltinInstruction
import shuttle.instruction.CallProxyInstruction
import shuttle.instruction.ConstantLoadInstruction
import shuttle.instruction.ExceptionCatchInstruction
import shuttle.instruction.ExceptionCheckBuiltinInstruction
import shuttle.instruction.ExceptionCheckProxyInstruction
import shuttle.instruction.ExceptionHandleInstruction
import shuttle.instruction.ExceptionThrowInstruction
import shuttle.instruction.ExportPushInstruction
import shuttle.instruction.ExportStoreInstruction
import shuttle.instruction.ImportLoadInstruction
import shuttle.instruction.ImportPullInstruction
import shuttle.instruction.InitializedLoadInstruction
import shuttle.instruction.InitializedStoreInstruction
import shuttle.instruction.Instruction
import shuttle.instruction.JumpToInstruction
import shuttle.instruction.JumpIfFalseInstruction
import shuttle.instruction.JumpIfTrueInstruction
import shuttle.instruction.ReturnInstruction
import shuttle.instruction.UninitializedLoadInstruction
import shuttle.instruction.UninitializedStoreInstruction
import shuttle.server.exception.ThrowableIdentifier

internal class Interpreter(
    private val instructions: Array<Instruction>,
    private val builtinThrowableIdentifiers: Map<Short, ThrowableIdentifier>,
    private val proxyThrowableIdentifier: Map<Short, ThrowableIdentifier>
) {

    var instructionPointer = 0

    ///////////////////////////////////////////////////////////////////////////
    // Looping
    ///////////////////////////////////////////////////////////////////////////

    suspend fun loop(handleException: (ExceptionHandleInstruction) -> Unit = {
        TODO("Not in catch section")
    }): Unit = try {
        while (instructionPointer < instructions.size) {
            when (val instruction = instructions[instructionPointer++]) {
                is CallBuiltinInstruction -> TODO()
                is CallProxyInstruction -> TODO()
                is JumpToInstruction -> TODO()
                is JumpIfFalseInstruction -> TODO()
                is JumpIfTrueInstruction -> TODO()
                is ExportPushInstruction -> TODO()
                is ImportPullInstruction -> TODO()
                is ConstantLoadInstruction -> TODO()
                is ImportLoadInstruction -> TODO()
                is InitializedLoadInstruction -> TODO()
                is UninitializedLoadInstruction -> TODO()
                is ExportStoreInstruction -> TODO()
                is InitializedStoreInstruction -> TODO()
                is UninitializedStoreInstruction -> TODO()
                AbortInstruction -> TODO()
                ReturnInstruction -> TODO()
                is ExceptionCatchInstruction -> loopCatching(instruction)
                is ExceptionHandleInstruction -> handleException(instruction)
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

    private suspend inline fun loopCatching(catch: ExceptionCatchInstruction) {
        var exception: Throwable? = null

        try {
            loop()
        } catch (_: CatchBlockComplete) {
        } catch (cause: Throwable) {
            exception = cause
        }

        // TODO: push to stack => true if exception is null, false otherwise
        instructionPointer = catch.handleInstructionIndex.toInt()

        loop { handle ->
            when (handle) {
                is ExceptionCheckBuiltinInstruction -> TODO()
                is ExceptionCheckProxyInstruction -> TODO()
                ExceptionThrowInstruction -> throw exception ?: TODO("Fatal error, bad instruction")
            }
        }
    }
}