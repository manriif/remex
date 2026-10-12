package shuttle.client.program

import shuttle.ShuttleBinary
import shuttle.bytecode.Symbols
import shuttle.client.adapter.ExportDecoder
import shuttle.client.adapter.ExportAdapter
import shuttle.client.adapter.ImportEncoder

internal class CompiledProgram<Input, Export, Output>(
    val identifier: Short,
    val name: String,
    val export: Export,
    val exportAdapter: ExportAdapter<Export, Output>,
    val encoders: Map<Short, ImportEncoder<Input, *>>,
    val decoders: Map<Short, ExportDecoder<*>>,
    val symbols: Symbols?,
    val binary: ShuttleBinary
) {

    override fun toString(): String = buildString {
        val bytecode = binary.code
        val header = bytecode.header()

        appendLine("Shuttle program\n")
        appendLine("Bytecode version: ${header.version}")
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

        appendLine("]\nInitialized globals: [")

        binary.initializeds.iterator().appendEach(Symbols::initialized) { value ->
            "type=${value.type}, initValue=$value"
        }

        appendLine("]\nUninitialized globals: [")

        binary.uninitializeds.iterator().appendEach(Symbols::initialized) { type ->
            "type=${type}"
        }

        appendLine("]\n\nInstructions\n")

        bytecode.instructions().forEachIndexed { index, instruction ->
            appendLine("[$index]: $instruction")
        }
    }
}