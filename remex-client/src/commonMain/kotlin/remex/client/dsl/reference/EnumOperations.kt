@file:Suppress("FunctionName")

package remex.client.dsl.reference

import remex.client.compiler.reference.impl
import remex.client.compiler.reference.transfer
import remex.client.dsl.enumLiteral
import remex.reference.BooleanReference
import remex.reference.EnumReference
import remex.reference.IntReference

// An enum no composite maps, which programs hold as the position of its entry.
public interface EnumOperations {

    // The position of its entry, like Kotlin's ordinal.
    public val <E : Enum<E>> EnumReference<E>.Ordinal: IntReference
        get() = ordinal

    // Whether it is the entry, like Kotlin's ==, written for a when without subject.
    public infix fun <E : Enum<E>> EnumReference<E>.Is(entry: E): BooleanReference =
        impl.Equals(enumLiteral(entry))
}

internal val <E : Enum<E>> EnumReference<E>.ordinal: IntReference
    get() = when (val transfer = transfer) {
        is IntReference -> transfer
        else -> error("An enum is held as the position of its entry")
    }
