package remex.server.interpreter

// A program holds Kotlin collections of elements. A list or an array is a List, a set a Set and
// a map a Map of key elements to value elements, so sets and maps find elements by their hash.
// Read as a collection, a map gives its entries, each the leaves of its key then of its value.

internal typealias Elements = Collection<Element>

/**
 * The entry of a map as one element, its key leaves then its value leaves.
 */
internal fun entryOf(key: Element, value: Element): Element = Element { key.leaves + value.leaves }

/**
 * Returns the key of an entry, made of its first [fields] leaves.
 */
internal fun Element.key(fields: Int): Element = Element { leaves.take(fields) }

/**
 * Returns the value of an entry, made of its leaves after the first [fields].
 */
internal fun Element.value(fields: Int): Element = Element { leaves.drop(fields) }

/**
 * The entries of a map, each made when read.
 */
internal class EntryElements(
    private val map: Map<Element, Element>
) : AbstractCollection<Element>() {

    override val size: Int
        get() = map.size

    override fun iterator(): Iterator<Element> = object : Iterator<Element> {

        private val entries = map.entries.iterator()

        override fun hasNext(): Boolean = entries.hasNext()

        override fun next(): Element = entries.next().let { (key, value) -> entryOf(key, value) }
    }
}

/**
 * The entries of a map as a set, each made when read, like Kotlin's entries. It finds an entry by
 * the hash of its key.
 */
internal class EntrySet(
    private val map: Map<Element, Element>,
    private val keyFields: Int
) : AbstractSet<Element>() {

    override val size: Int
        get() = map.size

    override fun iterator(): Iterator<Element> = EntryElements(map).iterator()

    override fun contains(element: Element): Boolean = map.holds(element, keyFields)
}

/**
 * The entries of a mutable map, which removing an entry changes. Like Kotlin, an entry is put in
 * the map, never added to its entries.
 */
internal class MutableEntrySet(
    private val map: MutableMap<Element, Element>,
    private val keyFields: Int
) : AbstractMutableSet<Element>() {

    override val size: Int
        get() = map.size

    override fun add(element: Element): Boolean =
        throw UnsupportedOperationException("An entry is put in its map")

    override fun iterator(): MutableIterator<Element> = object : MutableIterator<Element> {

        private val entries = map.entries.iterator()

        override fun hasNext(): Boolean = entries.hasNext()

        override fun next(): Element = entries.next().let { (key, value) -> entryOf(key, value) }

        override fun remove() = entries.remove()
    }

    override fun contains(element: Element): Boolean = map.holds(element, keyFields)

    override fun remove(element: Element): Boolean =
        map.holds(element, keyFields) && map.remove(element.key(keyFields)) != null
}

// Whether the map has the entry, its key mapped to its value.
private fun Map<Element, Element>.holds(entry: Element, keyFields: Int): Boolean =
    this[entry.key(keyFields)] == entry.value(keyFields)

/**
 * The pairs or entries of a collection as a new map, each element a key then a value.
 * A repeated key keeps its first place and its last value, like Kotlin's toMap.
 */
internal fun Elements.toElementMap(keyFields: Int): MutableMap<Element, Element> =
    associateTo(LinkedHashMap(size)) { element ->
        element.key(keyFields) to element.value(keyFields)
    }

///////////////////////////////////////////////////////////////////////////
// Returned collections
///////////////////////////////////////////////////////////////////////////

/**
 * The elements of a list a function returned, each converted to leaves when first read.
 * The list is kept as it is, so it is never copied. Its size is the one it had when returned.
 */
internal class ReturnedElements<T>(
    private val list: List<T>,
    private val leaves: (T) -> List<RuntimeValue>
) : AbstractList<Element>() {

    private val elements = arrayOfNulls<Element>(list.size)

    override val size: Int
        get() = elements.size

    /**
     * The elements read so far, null for the others.
     */
    val read: List<Element?>
        get() = elements.asList()

    override fun get(index: Int): Element =
        elements[index] ?: Element { leaves(list[index]) }.also { elements[index] = it }
}

/**
 * The elements of a set a function returned. A set finds an element by its hash, which needs its
 * leaves, so every element is converted once the set is first read.
 */
internal class ReturnedSet<T>(
    set: Set<T>,
    leaves: (T) -> List<RuntimeValue>
) : AbstractSet<Element>() {

    private val elements = lazy {
        set.mapTo(LinkedHashSet(set.size)) { item -> Element { leaves(item) } }
    }

    override val size: Int
        get() = elements.value.size

    /**
     * The elements, once read.
     */
    val read: Set<Element>?
        get() = if (elements.isInitialized()) elements.value else null

    override fun iterator(): Iterator<Element> = elements.value.iterator()

    override fun contains(element: Element): Boolean = element in elements.value
}

/**
 * The entries of a map a function returned. Every key is converted once the map is first read,
 * each value when first read.
 */
internal class ReturnedMap<K, V>(
    map: Map<K, V>,
    key: (K) -> List<RuntimeValue>,
    value: (V) -> List<RuntimeValue>
) : AbstractMap<Element, Element>() {

    private val elements = lazy {
        map.entries.associateTo(LinkedHashMap(map.size)) { entry ->
            Element { key(entry.key) } to Element { value(entry.value) }
        }
    }

    override val entries: Set<Map.Entry<Element, Element>>
        get() = elements.value.entries

    /**
     * The entries, once read.
     */
    val read: Map<Element, Element>?
        get() = if (elements.isInitialized()) elements.value else null

    override fun get(key: Element): Element? = elements.value[key]

    override fun containsKey(key: Element): Boolean = key in elements.value
}
