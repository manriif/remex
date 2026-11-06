package shuttle.primitive

import shuttle.adapter.Converter
import shuttle.adapter.DescriptorScope
import shuttle.adapter.Exporter
import shuttle.adapter.Importer
import shuttle.adapter.TransferAdapter
import shuttle.adapter.self
import shuttle.adapter.Mapper
import kotlin.reflect.KProperty1

// Adapts a composite to function inputs and outputs, through its mapper and the adapter of its
// transfer: a builtin adapter or the companion of a @FunctionTransfer model.
public class CompositeAdapter<T, M : Mapper<T, X>, X, P>(
    private val mapper: M,
    private val transfer: TransferAdapter<X, P>
) : TransferAdapter<T, CompositePrimitive<T, M>> {

    override fun Importer<T>.create(): CompositePrimitive<T, M> =
        importComposite(self(), mapper, transfer)

    override fun DescriptorScope<CompositePrimitive<T, M>>.describe() {
        composite(CompositePrimitive<T, M>::self, transfer)
    }

    override fun Exporter<CompositePrimitive<T, M>>.describe(): CompositePrimitive<T, M> =
        exportComposite(CompositePrimitive<T, M>::self, transfer)

    override fun Converter.convert(export: CompositePrimitive<T, M>): T =
        export.compositeValue(mapper, transfer)

    // The value itself, for a type parameter that has no property reference of its own.
    @Suppress("UNCHECKED_CAST")
    private fun self(): KProperty1<T, T> = Any?::self as KProperty1<T, T>
}
