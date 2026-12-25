/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.internal.instruction

import remex.internal.bytecode.BufferReader
import remex.internal.bytecode.BufferWriter
import remex.internal.bytecode.Symbols

/**
 * The instructions of lambdas. A lambda is a handle that a program passes to a service function,
 * which calls it. It never leaves the server.
 */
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

    internal companion object Codec : ShortOperandCodec<CreateLambdaInstruction>(
        operand = CreateLambdaInstruction::endIndex,
        instantiate = ::CreateLambdaInstruction
    )
}
