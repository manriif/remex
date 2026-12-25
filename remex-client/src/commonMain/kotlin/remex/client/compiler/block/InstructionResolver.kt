package remex.client.compiler.block

import remex.adapter.Mapper
import remex.adapter.TwinDescriptor
import remex.client.compiler.Label

internal interface InstructionResolver {

    val Label.index: Short

    /**
     * The key a service of the client declared the composite of the mapper under.
     */
    val Mapper<*, *>.compositeKey: Long

    /**
     * The key a service of the client crosses the comparable model of the descriptor under.
     */
    val TwinDescriptor<*>.modelKey: Long
}