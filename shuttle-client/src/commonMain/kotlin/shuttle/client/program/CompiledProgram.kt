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
    val hash: ByteArray by lazy { binary.hash() }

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
                frame.position?.let { trace += ProgramFrame(frame.call.function, it.file, it.line) }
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
        val bytecode = binary.code
        val instructions = bytecode.instructions().toList()

        append("Program $name, identifier $identifier")
        appendLine(", protocol version ${Protocol.VERSION}, ${bytecode.size} bytes")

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

        appendLine()
        appendLine("Instructions")

        val width = instructions.size.toString().length

        // Labels may also be placed after the last instruction.
        for (index in 0..instructions.size) {
            symbols.instruction(index).forEach { label ->
                appendLine("${label.name}:  ${label.scopeText()}".trimEnd())
            }

            val (code, description) = instructions.getOrNull(index)
                ?.toString(symbols)
                ?.split('\n')
                ?: continue

            appendLine("  ${index.toString().padStart(width)}  $code")
            appendLine("  ${" ".repeat(width)}  $description")
        }
    }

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