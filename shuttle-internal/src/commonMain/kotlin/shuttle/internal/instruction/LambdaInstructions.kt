package shuttle.internal.instruction

import shuttle.internal.bytecode.BufferReader
import shuttle.internal.bytecode.BufferWriter
import shuttle.internal.bytecode.Symbols

// A lambda is a handle a program passes to a service function, which calls it. It never leaves
// the server.
public sealed class LambdaInstruction : Instruction()

/**
 * Pushes a handle of a callback of the client, by its index among the callbacks of the input. A
 * service function calls it back, each call a round trip to the client.
 */
public class ImportCallbackLambdaInstruction(public val callback: Short) : LambdaInstruction() {

    override val instructionId: InstructionId
        get() = LambdaImportCallback

    override fun toString(symbols: Symbols?): String =
        format("Import callback $callback of the input", callback)

    internal companion object Codec : InstructionCodec<ImportCallbackLambdaInstruction> {

        override fun BufferWriter.write(value: ImportCallbackLambdaInstruction) {
            writeShort(value.callback)
        }

        override fun BufferReader.read() = ImportCallbackLambdaInstruction(readShort())
    }
}

/**
 * Creates a lambda whose body starts at the next instruction, with a copy of the current frame.
 * Each call runs the body as a task, its arguments on the stack like the results of a call. The
 * body ends the task with its result fields on the stack like call arguments, the first on top.
 * The current task pushes the lambda handle and continues at the end index.
 */
public class CreateLambdaInstruction(public val endIndex: Short) : LambdaInstruction() {

    override val instructionId: InstructionId
        get() = LambdaCreate

    override fun toString(symbols: Symbols?): String {
        val end = symbols.labelName(endIndex)
        return format("Create a lambda of the next instructions, then continue at $end", endIndex)
    }

    internal companion object Codec : InstructionCodec<CreateLambdaInstruction> {

        override fun BufferWriter.write(value: CreateLambdaInstruction) {
            writeShort(value.endIndex)
        }

        override fun BufferReader.read(): CreateLambdaInstruction = CreateLambdaInstruction(
            endIndex = readShort()
        )
    }
}
