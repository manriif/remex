package remex.reference

import remex.adapter.Descriptor
import remex.adapter.DescriptorScope
import remex.adapter.ImportAdapter
import remex.adapter.Importer
import remex.adapter.self

// Adapts a nullable value to function inputs, behind its presence, from the adapter of what it
// holds. Remex uses it for a defaulted nullable field, whose value is itself optional.
public class OptionalAdapter<T, I>(
    public val adapter: ImportAdapter<T, I>,
    private val descriptor: Descriptor<I>
) : ImportAdapter<T?, OptionalReference<I>>, Descriptor<OptionalReference<I>> {

    override fun Importer<T?>.create(): OptionalReference<I> = importOptionalModel(self(), adapter)

    override fun DescriptorScope<OptionalReference<I>>.describe() {
        optionalProperty(OptionalReference<I>::self, descriptor)
    }
}
