package remex.adapter

import remex.annotation.FunctionInOut
import remex.annotation.RemexGeneratedApi
import remex.reference.CompositeReference

/**
 * Adapts a composite to the inputs and outputs of functions, through its mapper and the adapter
 * of its transfer: a builtin adapter or the companion of a [FunctionInOut] model.
 *
 * @param M the type of the mapper of the hierarchy of the composite. A subtype goes through a
 * [SubtypeMapper] of it.
 */
@RemexGeneratedApi
public class CompositeAdapter<T, M : Mapper<*, *>, X, P>(
    private val mapper: Mapper<T, X>,
    private val transfer: InOutAdapter<X, P>
) : InOutAdapter<T, CompositeReference<T, M>> {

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
