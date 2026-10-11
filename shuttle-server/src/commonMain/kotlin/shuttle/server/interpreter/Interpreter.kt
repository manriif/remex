package shuttle.server.interpreter

import shuttle.instruction.AbortRuntimeInstruction
import shuttle.instruction.BuiltinCallInstruction
import shuttle.instruction.ProxyCallInstruction
import shuttle.instruction.ConstantLoadVariableInstruction
import shuttle.instruction.CatchEnterExceptionInstruction
import shuttle.instruction.BuiltinCheckExceptionInstruction
import shuttle.instruction.ProxyCheckExceptionInstruction
import shuttle.instruction.HandleExceptionInstruction
import shuttle.instruction.ThrowExceptionInstruction
import shuttle.instruction.UninitializedPushVariableInstruction
import shuttle.instruction.ExportStoreVariableInstruction
import shuttle.instruction.ImportLoadVariableInstruction
import shuttle.instruction.UninitializedPullVariableInstruction
import shuttle.instruction.InitializedLoadVariableInstruction
import shuttle.instruction.InitializedStoreVariableInstruction
import shuttle.instruction.Instruction
import shuttle.instruction.ToJumpInstruction
import shuttle.instruction.IfFalseJumpInstruction
import shuttle.instruction.IfNotNullJumpInstruction
import shuttle.instruction.IfNullJumpInstruction
import shuttle.instruction.IfTrueJumpInstruction
import shuttle.instruction.UninitializedLoadVariableInstruction
import shuttle.instruction.UninitializedStoreVariableInstruction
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

    suspend fun loop(handleException: (HandleExceptionInstruction) -> Unit = {
        TODO("Not in catch section")
    }): Unit = try {
        while (instructionPointer < instructions.size) {
            when (val instruction = instructions[instructionPointer++]) {
                is BuiltinCallInstruction -> TODO()
                is ProxyCallInstruction -> TODO()
                is ToJumpInstruction -> TODO()
                is IfFalseJumpInstruction -> TODO()
                is IfTrueJumpInstruction -> TODO()
                is IfNullJumpInstruction -> TODO()
                is IfNotNullJumpInstruction -> TODO()
                is UninitializedPushVariableInstruction -> TODO()
                is UninitializedPullVariableInstruction -> TODO()
                is ConstantLoadVariableInstruction -> TODO()
                is ImportLoadVariableInstruction -> TODO()
                is InitializedLoadVariableInstruction -> TODO()
                is UninitializedLoadVariableInstruction -> TODO()
                is ExportStoreVariableInstruction -> TODO()
                is InitializedStoreVariableInstruction -> TODO()
                is UninitializedStoreVariableInstruction -> TODO()
                AbortRuntimeInstruction -> TODO()
                is CatchEnterExceptionInstruction -> loopCatching(instruction)
                is HandleExceptionInstruction -> handleException(instruction)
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

    private suspend inline fun loopCatching(catch: CatchEnterExceptionInstruction) {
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
                is BuiltinCheckExceptionInstruction -> TODO()
                is ProxyCheckExceptionInstruction -> TODO()
                ThrowExceptionInstruction -> throw exception ?: TODO("Fatal error, bad instruction")
            }
        }
    }
}