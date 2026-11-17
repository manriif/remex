package shuttle.client.compiler.block

import shuttle.adapter.Mapper
import shuttle.client.compiler.Label

internal interface InstructionResolver {

    val Label.index: Short

    // The key a service of the client declared the composite of the mapper under.
    val Mapper<*, *>.compositeKey: Long
}