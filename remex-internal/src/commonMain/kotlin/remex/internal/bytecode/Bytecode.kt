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
package remex.internal.bytecode

import remex.internal.codec.Codec
import remex.internal.instruction.Instruction
import remex.internal.instruction.readInstruction
import remex.transport.Reader
import remex.transport.Writer
import kotlin.jvm.JvmInline

/**
 * The instructions of a program, encoded.
 */
@Suppress("ArrayInDataClass")
@JvmInline
public value class Bytecode(private val code: ByteArray) {

    /**
     * The number of bytes of the bytecode.
     */
    public val size: Int
        get() = code.size

    /**
     * Decodes the instructions in order.
     *
     * @throws InvalidBytecodeException if an instruction is unknown, has an invalid operand, or is
     * cut short by the end of the bytes
     */
    public fun instructions(): Sequence<Instruction> = sequence {
        val reader = BufferReader(code)

        while (reader.hasRemaining) {
            yield(
                try {
                    reader.readInstruction()
                } catch (cause: Throwable) {
                    throw InvalidBytecodeException("Invalid instruction: ${cause.message}", cause)
                }
            )
        }
    }

    override fun toString(): String = code.contentToString()

    ///////////////////////////////////////////////////////////////////////////
    // Builder
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Adds instructions to a bytecode that it builds.
     */
    public interface Builder {

        /**
         * Adds [instruction] after the previous ones.
         */
        public fun addInstruction(instruction: Instruction)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object : Codec<Bytecode> {

        /**
         * Builds the bytecode of a program with [block]. Programs carry no version, since the
         * handshake checks the protocol once per session.
         */
        public fun build(block: Builder.() -> Unit): Bytecode = BytecodeBuilder().use { builder ->
            builder.apply(block).build()
        }

        override fun Writer.encode(value: Bytecode): Unit = writeByteArray(value.code)

        override fun Reader.decode(): Bytecode = Bytecode(readByteArray())
    }
}