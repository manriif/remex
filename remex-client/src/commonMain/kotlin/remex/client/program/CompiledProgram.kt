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
package remex.client.program

import remex.adapter.Adapter
import remex.adapter.LeafCodec
import remex.client.compiler.SourceFrame
import remex.client.field.MessageLeafWriter
import remex.client.session.ClientSession
import remex.client.stream.GivenStreams
import remex.internal.Protocol
import remex.internal.RemexBinary
import remex.internal.bytecode.Symbol
import remex.internal.bytecode.Symbols
import remex.internal.hash
import remex.internal.session.Layout
import remex.transport.Writer

internal class CompiledProgram<Input, Export, Output>(
    val identifier: Short,
    val name: String,
    val encoder: LeafCodec<Input>,
    val exportAdapter: Adapter<Output, Export>,
    val inputs: List<Layout>,
    val outputs: List<Layout>,
    val symbols: Symbols,
    val frames: List<SourceFrame?>,
    val binary: RemexBinary
) {

    /**
     * What the client installs it by first, sending its binary only to a server missing it.
     */
    val hash: ByteArray by lazy { binary.hash().bytes }

    /**
     * Writes an [input], its leaves in the order of the program, each by its layout. What the
     * input gives the server by its place is kept in [streams].
     */
    fun write(writer: Writer, input: Input, session: ClientSession, streams: GivenStreams) {
        val leaves = MessageLeafWriter(writer, binary.layouts.table, session, streams)

        leaves.begin(inputs)
        with(encoder) { leaves.write(input) }
        leaves.end()
    }

    /**
     * Where the program raised a throwable, innermost frame first, when it has source positions.
     * The origin is the instruction raising it, then the instructions that started its task, like
     * the Call whose function called a lambda. A task shows its frames up to its own, then those of
     * what started it. A task written without positions shows the frames it was written in, which
     * hold where it starts already.
     */
    fun stackTrace(origin: List<Int>): ProgramStackTrace? {
        val trace = mutableListOf<ProgramFrame>()

        for ([index, instruction] in origin.withIndex()) {
            val outermost = index == origin.lastIndex
            var frame = frames.getOrNull(instruction)
            var started = false

            while (frame != null && !started) {
                frame.programFrame()?.let { trace += it }
                started = !outermost && frame.call.task
                frame = frame.caller
            }

            if (!started) {
                break
            }
        }

        return if (trace.isEmpty()) null else ProgramStackTrace(trace)
    }

    override fun toString(): String = buildString {
        append("Program $name, identifier $identifier")
        appendLine(", protocol version ${Protocol.VERSION}, ${binary.code.size} bytes")

        appendTable("Constants", binary.constants.mapIndexed { index, value ->
            val literal = value.toString()
            val symbol = symbols.constant(index)?.takeIf { it.name != literal }

            listOf(
                "C$index",
                value.type.toString(),
                literal,
                symbol?.name.orEmpty(),
                symbol.scopeText()
            )
        })

        appendTable("Locals", binary.locals.mapIndexed { index, type ->
            val symbol = symbols.local(index)

            listOf(
                "L$index",
                type.toString(),
                symbol?.name.orEmpty(),
                symbol.scopeText()
            )
        })

        appendInstructions()
    }

    // The instructions a source line wrote follow the frames writing it, like a stack trace a
    // failure there shows. Labels may also be placed after the last instruction.
    private fun StringBuilder.appendInstructions() {
        val instructions = binary.code.instructions().toList()
        val lines = instructions.map { it.toString(symbols).split('\n') }
        val width = instructions.size.toString().length
        val codeWidth = lines.maxOfOrNull { it.first().length } ?: 0
        var shown = emptyList<ProgramFrame>()

        appendLine()
        appendLine("Instructions")

        for (index in 0..instructions.size) {
            val writing = sourceFrames(index)

            if (writing.isNotEmpty() && writing != shown) {
                appendLine()
                writing.forEach { appendLine("at $it") }
                shown = writing
            }

            symbols.instruction(index).forEach { label ->
                appendLine("${label.name}:  ${label.scopeText()}".trimEnd())
            }

            val [code, description] = lines.getOrNull(index) ?: continue
            val number = index.toString().padStart(width)

            appendLine("  $number  ${code.padEnd(codeWidth)}  $description".trimEnd())
        }
    }

    // The frames writing an instruction that tell their line, innermost first.
    private fun sourceFrames(instruction: Int): List<ProgramFrame> =
        generateSequence(frames.getOrNull(instruction)) { it.caller }
            .mapNotNull { it.programFrame() }
            .toList()

    // The frame of a stack trace, for a frame telling its line.
    private fun SourceFrame.programFrame(): ProgramFrame? =
        position?.let { [file, line] -> ProgramFrame(call.function, file, line) }

    private fun Symbol?.scopeText(): String =
        if (this == null || scope.isEmpty()) "" else "($scope)"

    private fun StringBuilder.appendTable(title: String, rows: List<List<String>>) {
        appendLine()
        appendLine(title)

        val widths = rows.firstOrNull()?.indices?.map { column ->
            rows.maxOf { it[column].length }
        }

        rows.forEach { row ->
            val cells = row.mapIndexed { column, cell ->
                cell.padEnd(widths!![column])
            }

            appendLine(cells.joinToString("  ", prefix = "  ").trimEnd())
        }
    }
}

