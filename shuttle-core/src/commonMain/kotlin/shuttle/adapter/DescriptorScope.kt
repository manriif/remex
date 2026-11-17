package shuttle.adapter

import kotlin.reflect.KProperty1
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.reference.CompositeReference
import shuttle.reference.OptionalReference
import shuttle.reference.PairReference
import shuttle.reference.TripleReference
import shuttle.reference.Reference

@ShuttleGeneratedApi
public interface DescriptorScope<Model> {

    public fun <T> property(
        property: KProperty1<Model, T>,
        descriptor: Descriptor<T>
    )

    public fun property(property: KProperty1<Model, Reference>)

    // The presence leaf, then the leaves of the model.
    public fun <T> optionalProperty(
        property: KProperty1<Model, OptionalReference<T>>,
        descriptor: Descriptor<T>
    )

    // The leaves of each part, in order.
    public fun <A, B> pair(
        property: KProperty1<Model, PairReference<A, B>>,
        first: Descriptor<A>,
        second: Descriptor<B>
    )

    public fun <A, B, C> triple(
        property: KProperty1<Model, TripleReference<A, B, C>>,
        first: Descriptor<A>,
        second: Descriptor<B>,
        third: Descriptor<C>
    )

    // A value of a type parameter of a function: one leaf holding the leaves of the descriptor.
    public fun <T> genericProperty(property: KProperty1<Model, T>, descriptor: Descriptor<T>)

    // The leaves of a composite are those of its transfer.
    public fun <T, M : Mapper<*, *>, P> composite(
        property: KProperty1<Model, CompositeReference<T, M>>,
        transfer: TransferAdapter<*, P>
    )
}