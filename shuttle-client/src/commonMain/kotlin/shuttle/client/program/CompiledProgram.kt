package shuttle.client.program

import shuttle.ShuttleBinary
import shuttle.adapter.ExportAdapter
import shuttle.bytecode.Symbols
import shuttle.bytecode.Symbol
import shuttle.client.field.FieldDecoder
import shuttle.client.compiler.literal.quoted
import shuttle.client.field.FieldEncoder
  import shuttle.client.stream.Stream
import shuttle.client.stream.StreamCollector
import shuttle.value.ValueType

internal class CompiledProgram<Input, Export, Output>(
    val identifier: Short,
    val name: String,
    val export: Export,
    val exportAdapter: ExportAdapter<Export, Output>,
    val encoders: Map<Short, FieldEncoder<Input, *>>,
    val decoders: Map<Short, FieldDecoder<*>>,
    val streams: List<Stream<Input, *>>,
    val collectors: List<StreamCollector<Input, *>>,
    val symbols: Symbols,
    val binary: ShuttleBinary
) {

    override fun toString(): String = buildString {
        val bytecode = binary.code
        val instructions = bytecode.instructions().toList()

        append("Program $name, identifier $identifier")
        appendLine(", bytecode version ${bytecode.header().version}, ${bytecode.size} bytes")

        appendTable("Constants", binary.constants.mapIndexed { index, value ->
            val text = value.toString()
            val literal = if (value.type == ValueType.OfString) text.quoted() else text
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