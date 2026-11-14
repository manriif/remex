package shuttle.reference

import shuttle.adapter.Converter
import shuttle.adapter.DescriptorScope
import shuttle.adapter.Exporter
import shuttle.adapter.Importer
import shuttle.adapter.TransferAdapter
import shuttle.adapter.self
import shuttle.adapter.Mapper

// Adapts a composite to function inputs and outputs, through its mapper and the adapter of its
// transfer: a builtin adapter or the companion of a @FunctionTransfer model. M is the mapper of
// its hierarchy, a subtype going through a SubtypeMapper of it.
public class CompositeAdapter<T, M : Mapper<*, *>, X, P>(
    private val mapper: Mapper<T, X>,
    private val transfer: TransferAdapter<X, P>
) : TransferAdapter<T, CompositeReference<T, M>> {

    override fun Importer<T>.create(): CompositeReference<T, M> =
        importComposite(self(), mapper, transfer)

    override fun DescriptorScope<CompositeReference<T, M>>.describe() {
        composite(CompositeReference<T, M>::self, transfer)
    }

    override fun Exporter<CompositeReference<T, M>>.describe(): CompositeReference<T, M> =
        exportComposite(CompositeReference<T, M>::self, mapper, transfer)

    override fun Converter.convert(export: CompositeReference<T, M>): T =
        export.compositeValue(mapper, transfer)
}
