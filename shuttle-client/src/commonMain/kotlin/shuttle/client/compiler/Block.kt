package shuttle.client.compiler

import shuttle.client.compiler.instructions.InstructionResolver
import kotlin.jvm.JvmInline

internal interface Block {

    val name: String

    fun <R> block(
        marker: Marker,
        block: Block.() -> R
    ): R

    fun addInstruction(resolver: InstructionResolver)

    @JvmInline
    value class Marker(val name: String)
}