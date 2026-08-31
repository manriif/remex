package shuttle.client.program

import shuttle.ShuttleBinary
import shuttle.bytecode.DebugSymbols
import shuttle.client.export.ExportDecoder
import shuttle.client.export.ExportMapper
import shuttle.client.import.ImportEncoder

internal class Program<Imports, Exports, Output>(
    val identifier: Short,
    val name: String,
    val export: Exports,
    val mapper: ExportMapper<Exports, Output>,
    val encoders: List<ImportEncoder<Imports, *>>,
    val decoders: List<ExportDecoder<*>>,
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