package shuttle.client.program

import shuttle.ShuttleBinary
import shuttle.bytecode.DebugSymbols
import shuttle.client.export.Pusher
import shuttle.client.export.Exporter
import shuttle.client.import.Puller

internal class Program<Input, Export, Output>(
    val identifier: Short,
    val name: String,
    val export: Export,
    val exporter: Exporter<Export, Output>,
    val pullers: List<Puller<Input, *>>,
    val pushers: List<Pusher<*>>,
    val symbols: DebugSymbols?,
    val binary: ShuttleBinary
) {

    override fun toString(): String = buildString {
        fun <T : Any> Iterator<T>.appendEach(
            getSymbol: DebugSymbols.(Int) -> String,
            block: (value: T) -> String
        ) {
            var index = 0

            forEach { value ->
                val symbol = symbols?.getSymbol(index)?.let { "@$it" } ?: "<>"
                appendLine("\tindex=${index++}, ${block(value)}, symbol=$symbol")
            }
        }

        appendLine("Shuttle program\n")
        appendLine("Identifier: $identifier")
        appendLine("Name: $name")
        appendLine("Constants: [")

        binary.constants.iterator().appendEach(DebugSymbols::constant) { value ->
            "type=${value.type}, value=$value"
        }

        appendLine("]\nInitialized globals: [")

        binary.initializeds.iterator().appendEach(DebugSymbols::initialized) { value ->
            "type=${value.type}, initValue=$value"
        }

        appendLine("]\nUninitialized globals: [")

        binary.uninitializeds.iterator().appendEach(DebugSymbols::initialized) { type ->
            "type=${type}"
        }

        appendLine("]\nImports: [")

        binary.imports.iterator().appendEach(DebugSymbols::import) { type ->
            "type=${type}"
        }

        appendLine("]\nExports: [")

        binary.exports.iterator().appendEach(DebugSymbols::export) { type ->
            "type=${type}"
        }

        appendLine("]\n\nInstructions\n")

        binary.code.instructions().forEachIndexed { index, instruction ->
            appendLine("[$index]: $instruction")
        }
    }
}