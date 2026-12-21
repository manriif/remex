package remex.adapter

import remex.annotation.RemexGeneratedApi

/**
 * Describes the twin of a model: its fields in order, each with the adapter of its type.
 *
 * Remex generates it on the companion of a model, and on the adapter of a generic one.
 *
 * @param Reference the type of the twin
 */
public interface TwinDescriptor<Reference> {

    /**
     * Gives the name of the model, then each field in order, and builds a twin of what [scope]
     * returns. The fields are those of [twin]. Without one they have no value yet, so the scope
     * makes them.
     */
    @RemexGeneratedApi
    public fun fields(scope: FieldScope, twin: Reference?): Reference
}

/**
 * Receives the fields of a twin. See [TwinDescriptor.fields].
 */
@RemexGeneratedApi
public interface FieldScope {

    /**
     * Gives the name of the model.
     */
    public fun model(name: String)

    /**
     * Gives a field with the adapter of its type, and returns the value that the new twin holds.
     * A nullable field that a program may leave out has a [DefaultedAdapter].
     */
    public fun <R> field(name: String, value: R?, adapter: Adapter<*, R>): R
}
