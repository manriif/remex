package shuttle.client.compiler

import shuttle.client.reference.Variable

internal interface CompilationMetadata {

    val Variable<*>.index: Short
    val InstructionMarker.index: Short
}