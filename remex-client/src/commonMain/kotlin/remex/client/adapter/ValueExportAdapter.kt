package remex.client.adapter

import remex.adapter.Converter
import remex.adapter.ExportAdapter
import remex.adapter.Exporter
import remex.annotation.RemexGeneratedApi

/**
 * Reads the output of a service function through the model that wraps it, and gives the value that
 * it wraps. The generated direct calls use it.
 */
@RemexGeneratedApi
public class ValueExportAdapter<Export, Wrapper, Value>(
    private val adapter: ExportAdapter<Export, Wrapper>,
    private val value: (Wrapper) -> Value
) : ExportAdapter<Export, Value> {

    override fun Exporter<Export>.describe(): Export = adapter.run { describe() }

    override fun Converter.convert(export: Export): Value = value(adapter.run { convert(export) })
}
