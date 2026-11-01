package shuttle.adapter

import shuttle.annotation.ShuttleGeneratedApi
import shuttle.primitive.Primitive
import kotlin.reflect.KProperty1

@ShuttleGeneratedApi
public interface DescriptorScope<Model> {

    public fun <T> property(
        property: KProperty1<Model, T>,
        descriptor: Descriptor<T>
    )

    public fun property(property: KProperty1<Model, Primitive>)
}