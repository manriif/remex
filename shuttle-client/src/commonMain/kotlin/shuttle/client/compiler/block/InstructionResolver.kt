package shuttle.client.compiler.block

import shuttle.client.compiler.Label

internal interface InstructionResolver {

    val Label.index: Short
}