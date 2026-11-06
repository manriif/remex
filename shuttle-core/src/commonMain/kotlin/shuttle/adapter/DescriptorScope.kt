package shuttle.adapter

import kotlin.reflect.KProperty1
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.primitive.CompositePrimitive
import shuttle.primitive.OptionalModelPrimitive
import shuttle.primitive.Primitive

@ShuttleGeneratedApi
public interface DescriptorScope<Model> {

    public fun <T> property(
        property: KProperty1<Model, T>,
        descriptor: Descriptor<T>
    )

    public fun property(property: KProperty1<Model, Primitive>)

    // The presence leaf, then the leaves of the model.
    public fun <T> optionalProperty(
        property: KProperty1<Model, OptionalModelPrimitive<T>>,
        descriptor: Descriptor<T>
    )

    // The leaves of a composite are those of its transfer.
    public fun <T, M : Mapper<T, *>, P> composite(
        property: KProperty1<Model, CompositePrimitive<T, M>>,
        transfer: TransferAdapter<*, P>
    )
}