package shuttle.client.dsl.reference

import shuttle.primitive.OptionalModelPrimitive

// A nullable model as programs hold it. Its twin is read through OrThrow, which checks it.
public abstract class OptionalModelReference<out M> internal constructor() :
    OptionalModelPrimitive<M> {

    public abstract fun IsNull(): BooleanReference

    public abstract fun IsNotNull(): BooleanReference
}
