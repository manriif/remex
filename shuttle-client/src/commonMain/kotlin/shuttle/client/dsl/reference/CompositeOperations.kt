@file:Suppress("FunctionName")

package shuttle.client.dsl.reference

import shuttle.adapter.Mapper
import shuttle.client.compiler.reference.impl
import shuttle.reference.BooleanReference
import shuttle.reference.CompositeReference
import shuttle.reference.StringReference

// A composite as programs hold it: its transfer, a builtin reference or the twin of a model.
public interface CompositeOperations {

    public infix fun <T, M : Mapper<T, *>> CompositeReference<T, M>.Equals(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.Equals(other)

    public infix fun <T, M : Mapper<T, *>> CompositeReference<T, M>.NotEquals(
        other: CompositeReference<T, M>
    ): BooleanReference = impl.NotEquals(other)

    // The members of its transfer, like a data class.
    public fun <T, M : Mapper<T, *>> CompositeReference<T, M>.ToString(): StringReference =
        impl.ToString()
}
