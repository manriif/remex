package remex.adapter

/**
 * Adapts a model that an invocation takes to its import, the twin that holds its fields as
 * references.
 *
 * Remex generates it on the companion of each input model.
 *
 * @param Input the type of the model
 * @param Import the type of its twin
 */
public fun interface ImportAdapter<Input, Import> {

    /**
     * Creates the twin of the input, importing each of its properties in order.
     */
    public fun Importer<Input>.create(): Import
}
