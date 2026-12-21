package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.OptionalReference

/**
 * Adapts a nullable value that a program may leave out, from the adapter of its nullable type:
 * a nullable parameter with a default, or such a field of a `@Defaulted` model. It crosses as its
 * presence, then its value, so that one left out differs from one given as `null`.
 *
 * @property adapter the adapter of the value when it is given
 */
@RemexGeneratedApi
public class DefaultedAdapter<T, R>(public val adapter: Adapter<T, R>) :
    Adapter<T, OptionalReference<R>> {

    override fun LeafReader.read(): T {
        val _ = readNullableBoolean()
        return with(adapter) { read() }
    }

    // A direct call gives every argument, so the value is present.
    override fun LeafWriter.write(value: T) {
        writeNullableBoolean(true)
        with(adapter) { write(value) }
    }

    override fun Leaves.absent() {
        absent(1)
        with(adapter) { absent() }
    }
}
