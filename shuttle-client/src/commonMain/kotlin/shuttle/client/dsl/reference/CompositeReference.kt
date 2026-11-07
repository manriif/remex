package shuttle.client.dsl.reference

import shuttle.adapter.Mapper
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.OptionalPrimitive

// A composite as programs hold it: its transfer, a builtin reference or the twin of a model.
// It is its own optional, like a builtin, so it fills a nullable field as it is.
public abstract class CompositeReference<T, M : Mapper<T, *>> internal constructor() :
    CompositePrimitive<T, M>,
    OptionalPrimitive<CompositeReference<T, M>> {

    public abstract infix fun Equals(other: CompositePrimitive<T, M>): BooleanReference

    public abstract infix fun NotEquals(other: CompositePrimitive<T, M>): BooleanReference

    // The members of its transfer, like a data class.
    public abstract fun ToString(): StringReference
}
