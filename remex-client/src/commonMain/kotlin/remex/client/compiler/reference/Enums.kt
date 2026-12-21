package remex.client.compiler.reference

import remex.reference.EnumReference
import remex.reference.IntReference

internal val <E : Enum<E>> EnumReference<E>.ordinal: IntReference
    get() = when (val transfer = transfer) {
        is IntReference -> transfer
        else -> error("An enum is held as the position of its entry")
    }