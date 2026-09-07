package shuttle.client.program

import shuttle.ShuttleBinary
import shuttle.bytecode.DebugSymbols
import shuttle.client.exports.Pusher
import shuttle.client.exports.ExportMapper
import shuttle.client.imports.Puller

internal class Program<Input, Export, Output>(
    val identifier: Short,
    val name: String,
    val export: Export,
    val exportMapper: ExportMapper<Export, Output>,
    val pullers: Map<Short, Puller<Input, *>>,
    val pushers: Map<Short, Pusher<*>>,
    val symbols: DebugSymbols?,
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
            getSymbol: DebugSymbols.(Int) -> String,
            block: (value: T) -> String
        ) {
            var index = 0

            forEach { value ->
                val symbol = symbols?.getSymbol(index)?.let { "@$it" } ?: "<>"
                appendLine("\tindex=${index++}, ${block(value)}, symbol=$symbol")
            }
        }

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

        binary.importeds.iterator().appendEach(DebugSymbols::imported) { type ->
            "type=${type}"
        }

        appendLine("]\nExports: [")

        binary.exporteds.iterator().appendEach(DebugSymbols::exported) { type ->
            "type=${type}"
        }

        appendLine("]\n\nInstructions\n")

        bytecode.instructions().forEachIndexed { index, instruction ->
            appendLine("[$index]: $instruction")
        }
    }
}