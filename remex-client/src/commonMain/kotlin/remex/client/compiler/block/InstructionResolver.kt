package remex.client.compiler.block

import remex.adapter.Mapper
import remex.client.compiler.Label

internal interface InstructionResolver {

    val Label.index: Short

    /**
     * The key a service of the client declared the composite of the mapper under.
     */
    val Mapper<*, *>.compositeKey: Long
}