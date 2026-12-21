package remex.adapter

import remex.annotation.RemexGeneratedApi
import kotlin.reflect.KClass

/**
 * The leaves of values in order, which a [LeafReader] reads and a [LeafWriter] writes. It holds
 * what both sides of a [LeafCodec] share: the fields of a model that cross, and the leaves of an
 * absent value.
 */
@RemexGeneratedApi
public interface Leaves {

    /**
     * Which of the [fields] of the [model] the client knows, by the position of the server. A
     * field that it does not know has no leaves. The client knows them all.
     */
    public fun knownFields(model: KClass<*>, fields: Int): BooleanArray

    /**
     * Passes the [leaves] of an absent value, which are all null: a reader skips them, a writer
     * writes them.
     */
    public fun absent(leaves: Int)

    /**
     * Passes an absent flow. An element of a flow lays out the flows that it holds apart from its
     * leaves, so a flow is passed on its own.
     */
    public fun absentFlow()

    /**
     * Passes an absent flow collector, which the client gives by its place among those of the
     * input.
     */
    public fun absentFlowCollector()

    /**
     * Passes an absent callback, which the client gives by its place among those of the input.
     */
    public fun absentCallback()

    /**
     * Passes an absent value of a type parameter, by the [shape] of its type argument. A
     * [nullable] one has a presence too, unless the argument takes the null itself.
     */
    public fun absentGeneric(shape: Int, nullable: Boolean)
}
