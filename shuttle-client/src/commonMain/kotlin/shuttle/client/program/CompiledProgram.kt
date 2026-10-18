package shuttle.client.program

import shuttle.ShuttleBinary
import shuttle.adapters.ExportAdapter
import shuttle.bytecode.Symbols
import shuttle.client.field.FieldDecoder
import shuttle.client.field.FieldEncoder
  import shuttle.client.stream.Stream
import shuttle.client.stream.StreamCollector

internal class CompiledProgram<Input, Export, Output>(
    val identifier: Short,
    val name: String,
    val export: Export,
    val exportAdapter: ExportAdapter<Export, Output>,
    val encoders: Map<Short, FieldEncoder<Input, *>>,
    val decoders: Map<Short, FieldDecoder<*>>,
    val streams: List<Stream<Input, *>>,
    val collectors: List<StreamCollector<Input, *>>,
    val symbols: Symbols?,
    val binary: ShuttleBinary
) {

    override fun toString(): String = buildString {
        val bytecode = binary.code
        val header = bytecode.header()

        appendLine("Shuttle program\n")
        appendLine("Bytecode version: ${header.version}")
        appendLine("Size: ${bytecode.size}")
        appendLine("Identifier: $identifier")
        appendLine("Name: $name\n")
        appendLine("Constants: [")

        fun <T : Any> Iterator<T>.appendEach(
            getSymbol: Symbols.(Int) -> String,
            block: (value: T) -> String
        ) {
            var index = 0

            forEach { value ->
                val symbol = symbols?.getSymbol(index)?.let { "@$it" } ?: "<>"
                appendLine("\tindex=${index++}, ${block(value)}, symbol=$symbol")
            }
        }

        binary.constants.iterator().appendEach(Symbols::constant) { value ->
            "type=${value.type}, value=$value"
        }

        appendLine("]\nLocals: [")

        binary.locals.iterator().appendEach(Symbols::local) { type ->
            "type=${type}"
        }

        appendLine("]\n\nInstructions\n")

        bytecode.instructions().forEachIndexed { index, instruction ->
            appendLine("[$index]: $instruction")
        }
    }
}