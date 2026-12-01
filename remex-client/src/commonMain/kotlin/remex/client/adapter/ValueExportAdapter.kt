package remex.client.adapter

import remex.adapter.Converter
import remex.adapter.ExportAdapter
import remex.adapter.Exporter
import remex.annotation.RemexGeneratedApi

/**
 * The output of a function declared in a service body, received through the model wrapping it
 * and converted to the value it wraps.
 */
@RemexGeneratedApi
public class ValueExportAdapter<Export, Wrapper, Value>(
    private val adapter: ExportAdapter<Export, Wrapper>,
    private val value: (Wrapper) -> Value
) : ExportAdapter<Export, Value> {

    override fun Exporter<Export>.describe(): Export = adapter.run { describe() }

    override fun Converter.convert(export: Export): Value = value(adapter.run { convert(export) })
}
