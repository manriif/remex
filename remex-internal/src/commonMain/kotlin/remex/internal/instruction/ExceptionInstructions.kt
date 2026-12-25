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
 * The instructions that create, check and read throwables.
 */
public sealed class ExceptionInstruction : Instruction()

/**
 * The instructions that read a throwable through its handle.
 */
public sealed class HandleExceptionInstruction : ExceptionInstruction()

///////////////////////////////////////////////////////////////////////////
// Catch
///////////////////////////////////////////////////////////////////////////

/**
 * Pushes a handler on the current task.
 * An exception thrown before the matching CatchLeave truncates the operand stack to its depth at
 * CatchEnter, pushes the throwable and jumps to the handler.
 */
public class CatchEnterExceptionInstruction(public val handlerInstructionIndex: Short) :
    ExceptionInstruction() {

    override val instructionId: InstructionId
        get() = ExceptionCatchEnter

    override fun toString(symbols: Symbols?): String {
        val description = "Catch the exceptions at ${symbols.labelName(handlerInstructionIndex)}"
        return format(description, handlerInstructionIndex)
    }

    internal companion object Codec : InstructionCodec<CatchEnterExceptionInstruction> {

        override fun BufferWriter.write(value: CatchEnterExceptionInstruction) {
            writeShort(value.handlerInstructionIndex)
        }

        override fun BufferReader.read() = CatchEnterExceptionInstruction(
            handlerInstructionIndex = readShort()
        )
    }
}

/**
 * Pops the innermost handler of the current task.
 */
public object CatchLeaveExceptionInstruction : ExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCatchLeave

    override fun toString(symbols: Symbols?): String =
        format("Stop catching the exceptions")
}

///////////////////////////////////////////////////////////////////////////
// Create
///////////////////////////////////////////////////////////////////////////

/**
 * Pops the data leaves of a fault, the first one on top like call arguments, then the cause, a
 * throwable handle or null. Pushes a new throwable handle.
 *
 * @property namespace the namespace of the service that declares the fault
 * @property identifier the identifier of the fault in its service
 */
public class CreateExceptionInstruction(
    public val namespace: Short,
    public val identifier: Short
) : ExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCreate

    override fun toString(symbols: Symbols?): String =
        format("Create fault $identifier of service $namespace", namespace, identifier)

    internal companion object Codec : InstructionCodec<CreateExceptionInstruction> {

        override fun BufferWriter.write(value: CreateExceptionInstruction) {
            writeShort(value.namespace)
            writeShort(value.identifier)
        }

        override fun BufferReader.read() = CreateExceptionInstruction(
            namespace = readShort(),
            identifier = readShort()
        )
    }
}

///////////////////////////////////////////////////////////////////////////
// Pull
///////////////////////////////////////////////////////////////////////////

/**
 * Pops a throwable handle and pushes the data leaf at the index, read as the given fault.
 * The throwable is that fault or a descendant, and the index follows the fault's Export order.
 *
 * @property namespace the namespace of the service that declares the fault
 * @property identifier the identifier of the fault in its service
 * @property field the index of the data leaf, in the order of the twin of the fault
 */
public class PullExceptionInstruction(
    public val namespace: Short,
    public val identifier: Short,
    public val field: Short
) : HandleExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionPull

    override fun toString(symbols: Symbols?): String {
        val description =
            "Read field $field of the exception as fault $identifier of service $namespace"

        return format(description, namespace, identifier, field)
    }

    internal companion object Codec : InstructionCodec<PullExceptionInstruction> {

        override fun BufferWriter.write(value: PullExceptionInstruction) {
            writeShort(value.namespace)
            writeShort(value.identifier)
            writeShort(value.field)
        }

        override fun BufferReader.read() = PullExceptionInstruction(
            namespace = readShort(),
            identifier = readShort(),
            field = readShort()
        )
    }
}

///////////////////////////////////////////////////////////////////////////
// Check / Throw
///////////////////////////////////////////////////////////////////////////

/**
 * Pops a throwable handle and pushes whether it is the given fault or one of its descendants.
 *
 * @property namespace the namespace of the service that declares the fault
 * @property identifier the identifier of the fault in its service
 */
public class CheckExceptionInstruction(
    public val namespace: Short,
    public val identifier: Short
) : HandleExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCheck

    override fun toString(symbols: Symbols?): String {
        val description = "Check whether the exception is fault $identifier of service $namespace"
        return format(description, namespace, identifier)
    }

    internal companion object Codec : InstructionCodec<CheckExceptionInstruction> {

        override fun BufferWriter.write(value: CheckExceptionInstruction) {
            writeShort(value.namespace)
            writeShort(value.identifier)
        }

        override fun BufferReader.read() = CheckExceptionInstruction(
            namespace = readShort(),
            identifier = readShort()
        )
    }
}

/**
 * Pops a throwable handle and pushes it when it is the given fault or one of its descendants.
 * Otherwise it pushes null, like Kotlin's as?, or when strict fails like as, with a
 * ClassCastException.
 *
 * @property namespace the namespace of the service that declares the fault
 * @property identifier the identifier of the fault in its service
 * @property strict whether a throwable of another fault fails instead of giving `null`
 */
public class CastExceptionInstruction(
    public val namespace: Short,
    public val identifier: Short,
    public val strict: Boolean
) : HandleExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCast

    override fun toString(symbols: Symbols?): String {
        val otherwise = if (strict) "fail" else "push null"
        val description =
            "Keep the exception if it is fault $identifier of service $namespace, else $otherwise"

        return format(description, namespace, identifier, strict)
    }

    internal companion object Codec : InstructionCodec<CastExceptionInstruction> {

        override fun BufferWriter.write(value: CastExceptionInstruction) {
            writeShort(value.namespace)
            writeShort(value.identifier)
            writeByte(if (value.strict) 1 else 0)
        }

        override fun BufferReader.read() = CastExceptionInstruction(
            namespace = readShort(),
            identifier = readShort(),
            strict = readByte() != 0.toByte()
        )
    }
}

/**
 * Pops a throwable handle and pushes the handle of its cause, or null, like Kotlin's cause.
 */
public data object CauseExceptionInstruction : HandleExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionCause

    override fun toString(symbols: Symbols?): String =
        format("Read the cause of the exception")
}

/**
 * Pops a throwable handle and pushes its message, or null, like Kotlin's message.
 */
public data object MessageExceptionInstruction : HandleExceptionInstruction() {

    override val instructionId: InstructionId
        get() = InstructionId.ExceptionMessage

    override fun toString(symbols: Symbols?): String =
        format("Read the message of the exception")
}

/**
 * Pops a throwable handle and throws it.
 */
public object ThrowExceptionInstruction : HandleExceptionInstruction() {

    override val instructionId: InstructionId
        get() = ExceptionThrow

    override fun toString(symbols: Symbols?): String =
        format("Throw the exception")
}