package remex.adapter

/**
 * Adapts the export of an invocation, the twin of a model that it returns or emits, to that
 * model.
 *
 * Remex generates it on the companion of each output model.
 *
 * @param Export the type of the twin
 * @param Output the type of the model
 */
public interface ExportAdapter<Export, Output> : ExportDescriptor<Export> {

    /**
     * Converts a received [export] back to its model.
     */
    public fun Converter.convert(export: Export): Output
}
