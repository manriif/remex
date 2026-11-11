package shuttle.client.adapter

import shuttle.adapter.Converter
import shuttle.adapter.ExportAdapter
import shuttle.adapter.Exporter
import shuttle.annotation.ShuttleGeneratedApi

// The output of a function declared in a service body, received through the model wrapping it
// and converted to the value it wraps.
@ShuttleGeneratedApi
public class ValueExportAdapter<Export, Wrapper, Value>(
    private val adapter: ExportAdapter<Export, Wrapper>,
    private val value: (Wrapper) -> Value
) : ExportAdapter<Export, Value> {

    override fun Exporter<Export>.describe(): Export = adapter.run { describe() }

    override fun Converter.convert(export: Export): Value = value(adapter.run { convert(export) })
}
