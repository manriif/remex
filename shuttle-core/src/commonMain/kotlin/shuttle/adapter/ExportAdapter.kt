package shuttle.adapter

// Also converts a received Export back to its model.
public interface ExportAdapter<Export, Output> : ExportDescriptor<Export> {

    public fun Converter.convert(export: Export): Output
}
