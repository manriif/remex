package remex.adapter

import kotlin.reflect.KProperty1
import remex.annotation.RemexGeneratedApi
import remex.reference.CompositeReference
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.Reference
import remex.reference.TripleReference

/**
 * Receives the description of an import. See [Descriptor].
 *
 * @param Import the type of the twin
 */
@RemexGeneratedApi
public interface DescriptorScope<Import> {

    /**
     * Gives a property whose leaves [descriptor] describes.
     */
    public fun <T> property(
        property: KProperty1<Import, T>,
        descriptor: Descriptor<T>
    )

    /**
     * Gives a property that is a single leaf.
     */
    public fun property(property: KProperty1<Import, Reference>)

    /**
     * Gives a nullable property: its presence leaf, then the leaves of its value.
     */
    public fun <T> optionalProperty(
        property: KProperty1<Import, OptionalReference<T>>,
        descriptor: Descriptor<T>
    )

    /**
     * Gives a value of a type parameter of a function: one leaf that holds the leaves of
     * [descriptor].
     */
    public fun <T> genericProperty(property: KProperty1<Import, T>, descriptor: Descriptor<T>)

    /**
     * Gives a pair: the leaves of each part, in order.
     */
    public fun <A, B> pair(
        property: KProperty1<Import, PairReference<A, B>>,
        first: Descriptor<A>,
        second: Descriptor<B>
    )

    /**
     * Gives a triple: the leaves of each part, in order.
     */
    public fun <A, B, C> triple(
        property: KProperty1<Import, TripleReference<A, B, C>>,
        first: Descriptor<A>,
        second: Descriptor<B>,
        third: Descriptor<C>
    )

    /**
     * Gives a composite, whose leaves are those of its transfer.
     */
    public fun <T, M : Mapper<*, *>, P> composite(
        property: KProperty1<Import, CompositeReference<T, M>>,
        transfer: InOutAdapter<*, P>
    )
}
