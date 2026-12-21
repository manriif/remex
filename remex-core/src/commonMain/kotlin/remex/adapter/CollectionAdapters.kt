package remex.adapter

import remex.annotation.RemexGeneratedApi
import remex.reference.ArrayReference
import remex.reference.ListReference
import remex.reference.MapReference
import remex.reference.SetReference

/**
 * Adapts a list, from the adapter of its elements. A collection crosses whole, as one leaf.
 *
 * @property element the adapter of the elements
 */
@RemexGeneratedApi
public class ListAdapter<T, R>(public val element: Adapter<T, R>) :
    LeafAdapter<List<T>, ListReference<R>> {

    private val reader = element.reader()
    private val writer = element.writer()

    override fun LeafReader.read(): List<T> = readList(reader)

    override fun LeafWriter.write(value: List<T>) {
        writeList(value, writer)
    }

    override fun Leaves.absent() {
        absent(1)
    }

    override fun equals(other: Any?): Boolean =
        other is ListAdapter<*, *> && other.element == element

    override fun hashCode(): Int = 31 * element.hashCode() + 1
}

/**
 * Adapts a set, from the adapter of its elements.
 *
 * @property element the adapter of the elements
 */
@RemexGeneratedApi
public class SetAdapter<T, R>(public val element: Adapter<T, R>) :
    LeafAdapter<Set<T>, SetReference<R>> {

    private val reader = element.reader()
    private val writer = element.writer()

    override fun LeafReader.read(): Set<T> = readSet(reader)

    override fun LeafWriter.write(value: Set<T>) {
        writeSet(value, writer)
    }

    override fun Leaves.absent() {
        absent(1)
    }

    override fun equals(other: Any?): Boolean =
        other is SetAdapter<*, *> && other.element == element

    override fun hashCode(): Int = 31 * element.hashCode() + 2
}

/**
 * Adapts an array, from the adapter of its elements. It crosses as the list of its elements.
 *
 * An array needs its class to be built, which only the code that names its type knows, so that
 * code gives both conversions.
 *
 * @param A the type of the array, like `Array<String>` or `IntArray`
 * @property element the adapter of the elements
 */
@RemexGeneratedApi
public class ArrayAdapter<A, T, R>(
    public val element: Adapter<T, R>,
    private val asList: (A) -> List<T>,
    private val toArray: (List<T>) -> A
) : LeafAdapter<A, ArrayReference<R>> {

    private val reader = element.reader()
    private val writer = element.writer()

    override fun LeafReader.read(): A = toArray(readList(reader))

    override fun LeafWriter.write(value: A) {
        writeList(asList(value), writer)
    }

    override fun Leaves.absent() {
        absent(1)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Companion
    ///////////////////////////////////////////////////////////////////////////

    public companion object {

        /**
         * Returns the adapter of an `Array` whose elements [element] adapts, built back through
         * [toArray].
         */
        public fun <T, R> of(
            element: Adapter<T, R>,
            toArray: (List<T>) -> Array<T>
        ): ArrayAdapter<Array<T>, T, R> = ArrayAdapter(element, { it.asList() }, toArray)
    }
}

/**
 * Adapts a map, from the adapters of its keys and of its values. It crosses whole, as one leaf.
 *
 * @property key the adapter of the keys
 * @property value the adapter of the values
 */
@RemexGeneratedApi
public class MapAdapter<K, V, KR, VR>(
    public val key: Adapter<K, KR>,
    public val value: Adapter<V, VR>
) : LeafAdapter<Map<K, V>, MapReference<KR, VR>> {

    private val keyReader = key.reader()
    private val keyWriter = key.writer()
    private val valueReader = value.reader()
    private val valueWriter = value.writer()

    override fun LeafReader.read(): Map<K, V> = readMap(keyReader, valueReader)

    override fun LeafWriter.write(value: Map<K, V>) {
        writeMap(value, keyWriter, valueWriter)
    }

    override fun Leaves.absent() {
        absent(1)
    }

    override fun equals(other: Any?): Boolean =
        other is MapAdapter<*, *, *, *> && other.key == key && other.value == value

    override fun hashCode(): Int = 31 * (31 * key.hashCode() + value.hashCode()) + 3
}

///////////////////////////////////////////////////////////////////////////
// Elements
///////////////////////////////////////////////////////////////////////////

/**
 * Reads each element of a collection or of a stream with its adapter.
 */
internal fun <T> LeafCodec<T>.reader(): (LeafReader) -> T = { elements -> elements.read() }

/**
 * Writes each element of a collection or of a stream with its adapter.
 */
internal fun <T> LeafCodec<T>.writer(): (T, LeafWriter) -> Unit =
    { value, elements -> elements.write(value) }
