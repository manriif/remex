package shuttle.client.compiler.literal

import shuttle.client.compiler.block.Block
import shuttle.client.compiler.block.Operand

internal class StringLiteralOperand(private val value: String) : Operand {

    override fun emit(block: Block<*>) {
        block.variables.stringLiteral(value).emit(block)
    }
}
// Writes the string as a Kotlin literal.
internal fun String.quoted(): String = buildString {
    append('"')

    this@quoted.forEach { char ->
        when (char) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\t' -> append("\\t")
            else -> append(char)
        }
    }

    append('"')
}
