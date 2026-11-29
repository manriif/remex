package remex.adapter

/**
 * Describes the twin of an output, which is enough to read its fields.
 *
 * An abstract fault has only this, since it is caught but never received.
 *
 * @param Export the type of the twin
 */
public interface ExportDescriptor<Export> {

    /**
     * Lays out the fields of the twin, in order, and returns a twin made of them.
     */
    public fun Exporter<Export>.describe(): Export
}
