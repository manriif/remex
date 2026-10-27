package shuttle.server.interpreter

import shuttle.codec.Encoder
import shuttle.codec.encode
import shuttle.instruction.CallInstruction
import shuttle.instruction.ConstantLoadVariableInstruction
import shuttle.instruction.EchoRuntimeInstruction
import shuttle.instruction.Instruction
import shuttle.instruction.LocalLoadVariableInstruction
import shuttle.instruction.LocalPullVariableInstruction
import shuttle.instruction.LocalPushVariableInstruction
import shuttle.instruction.LocalStoreVariableInstruction
import shuttle.server.function.ServerFunction
import shuttle.value.ValueType
import kotlin.coroutines.cancellation.CancellationException

// Runs one invocation of an installed program, from its first instruction to its last.
internal class Interpreter(
    private val program: InstalledProgram,
    private val host: InvocationHost
) {

    private val locals = arrayOfNulls<RuntimeValue>(program.locals.size)
    private val stack = ArrayDeque<RuntimeValue>()
    private val exports = mutableListOf<Export>()

    // The exports, in the order the program pushed them.
    suspend fun run(): List<Export> {
        program.instructions.forEach { execute(it) }
        return exports
    }

    private suspend fun execute(instruction: Instruction) {
        when (instruction) {
            is ConstantLoadVariableInstruction -> {
                stack.addLast(program.constants[instruction.index.toInt()])
            }

            is LocalLoadVariableInstruction -> stack.addLast(local(instruction.index))
            is LocalStoreVariableInstruction -> {
                locals[instruction.index.toInt()] = stack.removeLast()
            }

            is LocalPullVariableInstruction -> {
                locals[instruction.index.toInt()] = host.import(instruction.index)
            }

            is LocalPushVariableInstruction -> {
                val index = instruction.index
                exports += Export(program.locals[index.toInt()], local(index))
            }

            is CallInstruction -> call(instruction)
            is EchoRuntimeInstruction -> host.echo(stack.removeLast().asString())
            else -> error("Instruction ${instruction::class.simpleName} is not supported yet")
        }
    }

    // A failure of the function is a service failure, unless it is a cancellation.
    private suspend fun call(instruction: CallInstruction) {
        val function = host.function(instruction.namespace, instruction.identifier)

        try {
            function.call(StackArgumentReader(stack), StackResultWriter(stack))
        } catch (cause: CancellationException) {
            throw cause
        } catch (cause: Throwable) {
            throw ServiceFailure(instruction.namespace, cause)
        }
    }

    private fun local(index: Short): RuntimeValue =
        checkNotNull(locals[index.toInt()]) { "Local $index is not initialized" }
}

///////////////////////////////////////////////////////////////////////////
// Host
///////////////////////////////////////////////////////////////////////////

// What an invocation reaches outside its program.
internal interface InvocationHost {

    // The value the client sent for the local.
    fun import(index: Short): RuntimeValue

    suspend fun echo(message: String)

    fun function(namespace: Short, identifier: Short): ServerFunction
}

// A service function failed. Its namespace tells whose faults are tried first.
internal class ServiceFailure(
    val namespace: Short,
    override val cause: Throwable
) : Exception(cause)

// A pushed export, encoded with the type of its local.
internal class Export(private val type: ValueType<*>, private val value: RuntimeValue) {

    @Suppress("UNCHECKED_CAST")
    fun encode(scope: Encoder.Scope) {
        (type as ValueType<Any?>).encode(scope, value.value)
    }
}
