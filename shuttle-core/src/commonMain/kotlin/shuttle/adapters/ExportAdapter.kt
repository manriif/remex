package shuttle.adapters

public interface ExportAdapter<Export, Output> {

    public fun Exporter<Export>.describe(): Export

    public fun Converter.convert(export: Export): Output
}
