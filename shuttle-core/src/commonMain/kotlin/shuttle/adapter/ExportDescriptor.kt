package shuttle.adapter

// Describes the Export twin, which is enough to read its fields.
// An abstract fault has only this, it is caught but never received.
public interface ExportDescriptor<Export> {

    public fun Exporter<Export>.describe(): Export
}