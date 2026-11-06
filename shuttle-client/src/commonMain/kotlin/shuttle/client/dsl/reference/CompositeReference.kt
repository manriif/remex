package shuttle.client.dsl.reference

import shuttle.adapter.Mapper
import shuttle.primitive.CompositePrimitive

// A composite as programs hold it: its transfer, a builtin reference or the twin of a model.
public abstract class CompositeReference<T, M : Mapper<T, *>> internal constructor() :
    CompositePrimitive<T, M> {

    public abstract infix fun Equals(other: CompositePrimitive<T, M>): BooleanReference

    public abstract infix fun NotEquals(other: CompositePrimitive<T, M>): BooleanReference
}
