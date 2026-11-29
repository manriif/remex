package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.OptionalReference

/**
 * Adapts a nullable value of a function input, behind its presence, from the adapter of what it
 * holds. Remex uses it for a defaulted nullable field, whose value is itself optional.
 *
 * @property adapter the adapter of the value when it is present
 */
@RemexGeneratedApi
public class OptionalAdapter<T, I>(
    public val adapter: ImportAdapter<T, I>,
    private val descriptor: Descriptor<I>
) : ImportAdapter<T?, OptionalReference<I>>, Descriptor<OptionalReference<I>> {

    override fun Importer<T?>.create(): OptionalReference<I> = importOptionalModel(self(), adapter)

    override fun DescriptorScope<OptionalReference<I>>.describe() {
        optionalProperty(OptionalReference<I>::self, descriptor)
    }
}
