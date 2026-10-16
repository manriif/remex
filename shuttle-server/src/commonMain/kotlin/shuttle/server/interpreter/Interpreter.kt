package shuttle.server.interpreter

import shuttle.instruction.AbortRuntimeInstruction
import shuttle.instruction.BuiltinCallInstruction
import shuttle.instruction.ProxyCallInstruction
import shuttle.instruction.ConstantLoadVariableInstruction
import shuttle.instruction.CatchEnterExceptionInstruction
import shuttle.instruction.BuiltinCheckExceptionInstruction
import shuttle.instruction.CatchLeaveExceptionInstruction
import shuttle.instruction.CheckExceptionInstruction
import shuttle.instruction.ExceptionInstruction
import shuttle.instruction.ProxyCheckExceptionInstruction
import shuttle.instruction.HandleExceptionInstruction
import shuttle.instruction.ThrowExceptionInstruction
import shuttle.instruction.LocalPushVariableInstruction
import shuttle.instruction.ExportStoreVariableInstruction
import shuttle.instruction.ImportLoadVariableInstruction
import shuttle.instruction.LocalPullVariableInstruction
import shuttle.instruction.Instruction
import shuttle.instruction.ToJumpInstruction
import shuttle.instruction.IfFalseJumpInstruction
import shuttle.instruction.IfNotNullJumpInstruction
import shuttle.instruction.IfNullJumpInstruction
import shuttle.instruction.IfTrueJumpInstruction
import shuttle.instruction.LocalLoadVariableInstruction
import shuttle.instruction.LocalStoreVariableInstruction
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
                is LocalPushVariableInstruction -> TODO()
                is LocalPullVariableInstruction -> TODO()
                is ConstantLoadVariableInstruction -> TODO()
                is ImportLoadVariableInstruction -> TODO()
                is LocalLoadVariableInstruction -> TODO()
                is ExportStoreVariableInstruction -> TODO()
                is LocalStoreVariableInstruction -> TODO()
                AbortRuntimeInstruction -> TODO()
                is ExceptionInstruction -> when(instruction) {
                    is CatchLeaveExceptionInstruction -> TODO()
                    is CatchEnterExceptionInstruction -> TODO()
                    is CheckExceptionInstruction -> TODO()
                    ThrowExceptionInstruction -> TODO()
                }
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