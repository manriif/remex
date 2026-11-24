package shuttle.client.program

import shuttle.adapter.ExportAdapter
import shuttle.client.compiler.SourceFrame
import shuttle.client.field.FieldEncoder
import shuttle.client.stream.Stream
import shuttle.client.stream.InputCallback
import shuttle.client.stream.StreamCollector
import shuttle.internal.Protocol
import shuttle.internal.ShuttleBinary
import shuttle.internal.bytecode.Symbol
import shuttle.internal.bytecode.Symbols
import shuttle.internal.hash
import shuttle.internal.session.Layout

internal class CompiledProgram<Input, Export, Output>(
    val identifier: Short,
    val name: String,
    val exportAdapter: ExportAdapter<Export, Output>,
    val encoders: Map<Short, FieldEncoder<Input>>,
    val outputs: List<Layout>,
    val streams: List<Stream<Input, *>>,
    val collectors: List<StreamCollector<Input, *>>,
    val callbacks: List<InputCallback<Input, *>>,
    val symbols: Symbols,
    val frames: List<SourceFrame?>,
    val binary: ShuttleBinary
) {

    // What the client installs it by first, sending its binary only to a server missing it.
    val hash: ByteArray by lazy { binary.hash().bytes }

    // Where the program raised a throwable, innermost frame first, when it has source positions.
    // The origin is the instruction raising it, then the instructions that started its task, like
    // the Call whose function called a lambda. A task shows its frames up to its own, then those of
    // what started it. A task written without positions shows the frames it was written in, which
    // hold where it starts already.
    fun stackTrace(origin: List<Int>): ProgramStackTrace? {
        val trace = mutableListOf<ProgramFrame>()

        for ((index, instruction) in origin.withIndex()) {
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

            val (code, description) = lines.getOrNull(index) ?: continue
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
        position?.let { ProgramFrame(call.function, it.file, it.line) }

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

