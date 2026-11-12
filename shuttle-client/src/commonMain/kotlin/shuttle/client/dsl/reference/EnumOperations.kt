@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.client.compiler.reference.impl
import shuttle.client.compiler.reference.transfer
import shuttle.client.dsl.enumLiteral
import shuttle.reference.BooleanReference
import shuttle.reference.EnumReference
import shuttle.reference.IntReference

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
