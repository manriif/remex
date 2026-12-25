/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package remex.server.interpreter

import remex.adapter.LeafReader
import remex.adapter.LeafWriter
import remex.internal.codec.ValueBuffer
import remex.internal.session.Layout
import remex.internal.session.LayoutTable
import remex.server.resource.SessionResources
import remex.transport.Reader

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
internal class EntryElements(private val map: Map<Element, Element>) :
    AbstractCollection<Element>() {

    override val size: Int
        get() = map.size

    override fun iterator(): Iterator<Element> = object : Iterator<Element> {

        private val entries = map.entries.iterator()

        override fun hasNext(): Boolean = entries.hasNext()

        override fun next(): Element = entries.next().let { [key, value] -> entryOf(key, value) }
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

        override fun next(): Element = entries.next().let { [key, value] -> entryOf(key, value) }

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
 * How the items of a collection that a function returned become leaves: the values that a program
 * reads, made when it first reads an item, or what the client receives, written straight from the
 * item when no program read it.
 */
internal class ReturnedItems<T>(
    private val write: (value: T, results: LeafWriter) -> Unit,
    val invocation: Invocation
) {

    // Writes the leaves of each item in turn, and how many the last one had, which the next one
    // most likely has too.
    private var writer: StackLeafWriter? = null
    private var count = 4

    /**
     * The leaves of an item, as the values that a program reads. The invocation owns them.
     */
    fun leaves(item: T): List<RuntimeValue> {
        val leaves = ArrayList<RuntimeValue>(count)

        val writer = writer?.also { it.stack = leaves }
            ?: StackLeafWriter(leaves, invocation).also { writer = it }

        write(item, writer)
        count = leaves.size

        return leaves
    }

    /**
     * Writes an item for the client, its leaves laid out by [layouts].
     */
    fun pass(item: T, writer: PassingLeafWriter, layouts: List<Layout>) {
        writer.begin(layouts)
        write(item, writer)
        writer.end()
    }
}

/**
 * The elements of a list a function returned, each converted to leaves when first read.
 * The list is kept as it is, so it is never copied. Its size is the one it had when returned.
 */
internal class ReturnedElements<T>(
    private val list: List<T>,
    private val items: ReturnedItems<T>
) : AbstractList<Element>() {

    private val elements = arrayOfNulls<Element>(list.size)

    override val size: Int
        get() = elements.size

    /**
     * The invocation whose function returned the list.
     */
    val invocation: Invocation
        get() = items.invocation

    /**
     * The elements read so far, null for the others.
     */
    val read: List<Element?>
        get() = elements.asList()

    override fun get(index: Int): Element =
        elements[index] ?: Element { items.leaves(list[index]) }.also { elements[index] = it }

    /**
     * Writes the elements for the client: one that a program read by its leaves, with [read], any
     * other straight from the value that the function returned.
     */
    inline fun pass(writer: PassingLeafWriter, layouts: List<Layout>, read: (Element) -> Unit) {
        for (index in elements.indices) {
            val element = elements[index]

            if (element == null) {
                items.pass(list[index], writer, layouts)
            } else {
                read(element)
            }
        }
    }
}

/**
 * The elements of a set a function returned. A set finds an element by its hash, which needs its
 * leaves, so every element is converted once the set is first read.
 */
internal class ReturnedSet<T>(
    private val set: Set<T>,
    private val items: ReturnedItems<T>
) : AbstractSet<Element>() {

    private val elements = lazy(LazyThreadSafetyMode.NONE) {
        set.mapTo(LinkedHashSet(set.size)) { item -> Element { items.leaves(item) } }
    }

    override val size: Int
        get() = elements.value.size

    /**
     * The invocation whose function returned the set.
     */
    val invocation: Invocation
        get() = items.invocation

    /**
     * The elements, once read.
     */
    val read: Set<Element>?
        get() = if (elements.isInitialized()) elements.value else null

    /**
     * How many elements the set that the function returned holds, which costs no read.
     */
    val returned: Int
        get() = set.size

    override fun iterator(): Iterator<Element> = elements.value.iterator()

    override fun contains(element: Element): Boolean = element in elements.value

    /**
     * Writes the elements of a set that no program read, straight from the values that the
     * function returned.
     */
    fun pass(writer: PassingLeafWriter, layouts: List<Layout>) =
        set.forEach { items.pass(it, writer, layouts) }
}

/**
 * The entries of a map a function returned. Every key is converted once the map is first read,
 * each value when first read.
 */
internal class ReturnedMap<K, V>(
    private val map: Map<K, V>,
    private val keyItems: ReturnedItems<K>,
    private val valueItems: ReturnedItems<V>
) : AbstractMap<Element, Element>() {

    private val elements = lazy(LazyThreadSafetyMode.NONE) {
        map.entries.associateTo(LinkedHashMap(map.size)) { entry ->
            Element { keyItems.leaves(entry.key) } to Element { valueItems.leaves(entry.value) }
        }
    }

    override val entries: Set<Map.Entry<Element, Element>>
        get() = elements.value.entries

    /**
     * The invocation whose function returned the map.
     */
    val invocation: Invocation
        get() = keyItems.invocation

    /**
     * The entries, once read.
     */
    val read: Map<Element, Element>?
        get() = if (elements.isInitialized()) elements.value else null

    /**
     * How many entries the map that the function returned holds, which costs no read.
     */
    val returned: Int
        get() = map.size

    override fun get(key: Element): Element? = elements.value[key]

    override fun containsKey(key: Element): Boolean = key in elements.value

    /**
     * Writes the entries of a map that no program read, straight from the values that the
     * function returned, each a key then a value.
     */
    fun pass(writer: PassingLeafWriter, keyLayouts: List<Layout>, valueLayouts: List<Layout>) =
        map.forEach { [key, value] ->
            keyItems.pass(key, writer, keyLayouts)
            valueItems.pass(value, writer, valueLayouts)
        }
}

///////////////////////////////////////////////////////////////////////////
// Received collections
///////////////////////////////////////////////////////////////////////////

/**
 * What the client sent for a collection or a map, kept as it came until a program reads it. A
 * function that takes it reads it straight from what came, with no value in between. Any other
 * read decodes it, once, into the collection that a program may change.
 *
 * A resource that it holds is resolved when it is read, so one closed since fails the read.
 *
 * @property count how many elements or entries came
 */
internal class Received(
    val count: Int,
    buffer: ValueBuffer,
    private val table: LayoutTable,
    private val resources: SessionResources
) {

    private var buffer: ValueBuffer? = buffer

    /**
     * Reads what came for a function, from its start. Null once a program read it, which may
     * have changed it.
     */
    fun reader(tables: SessionTables): ReceivedLeafReader? =
        buffer?.let { ReceivedLeafReader(it.reader(), table, tables, resources) }

    /**
     * Decodes what came for a program, with [decode], which is called once.
     */
    inline fun <T> decoded(decode: (decoder: LayoutDecoder, reader: Reader) -> T): T {
        val decoder = LayoutDecoder(table, resources)
        val value = decode(decoder, checkNotNull(buffer) { "It was decoded" }.reader())

        decoder.take()?.check()
        buffer = null

        return value
    }
}

/**
 * The elements of a list that the client sent, see [Received].
 */
internal class ReceivedElements(
    private val received: Received,
    private val element: Short
) : AbstractMutableList<Element>() {

    private var decoded: ArrayList<Element>? = null

    override val size: Int
        get() = decoded?.size ?: received.count

    /**
     * The elements, once a program read them.
     */
    val read: List<Element>?
        get() = decoded

    private fun elements(): ArrayList<Element> = decoded ?: decode().also { decoded = it }

    private fun decode(): ArrayList<Element> = received.decoded { decoder, reader ->
        val elements = ArrayList<Element>(received.count)

        repeat(received.count) { elements += Element(decoder.decodeElement(reader, element)) }
        elements
    }

    /**
     * Reads the elements for a function, each with [element], or gives null, see
     * [Received.reader].
     */
    fun <T> read(tables: SessionTables, element: (LeafReader) -> T): List<T>? {
        val reader = received.reader(tables) ?: return null
        return List(received.count) { element(reader.begin(this.element)) }
    }

    override fun get(index: Int): Element = elements()[index]

    override fun set(index: Int, element: Element): Element = elements().set(index, element)

    override fun add(index: Int, element: Element) = elements().add(index, element)

    override fun removeAt(index: Int): Element = elements().removeAt(index)
}

/**
 * The elements of a set that the client sent, see [Received]. A set finds an element by its
 * hash, which needs its leaves, so any read of a program decodes it, its size included.
 */
internal class ReceivedSet(
    private val received: Received,
    private val element: Short
) : AbstractMutableSet<Element>() {

    private var decoded: LinkedHashSet<Element>? = null

    override val size: Int
        get() = elements().size

    /**
     * How many elements came, which costs no read.
     */
    val count: Int
        get() = received.count

    /**
     * The elements, once a program read them.
     */
    val read: Set<Element>?
        get() = decoded

    private fun elements(): LinkedHashSet<Element> = decoded ?: decode().also { decoded = it }

    private fun decode(): LinkedHashSet<Element> = received.decoded { decoder, reader ->
        val elements = LinkedHashSet<Element>(received.count)

        repeat(received.count) { elements += Element(decoder.decodeElement(reader, element)) }
        elements
    }

    /**
     * Reads the elements for a function, each with [element], or gives null, see
     * [Received.reader].
     */
    fun <T> read(tables: SessionTables, element: (LeafReader) -> T): Set<T>? {
        val reader = received.reader(tables) ?: return null
        val elements = LinkedHashSet<T>(received.count)

        repeat(received.count) { elements += element(reader.begin(this.element)) }
        return elements
    }

    override fun iterator(): MutableIterator<Element> = elements().iterator()

    override fun contains(element: Element): Boolean = element in elements()

    override fun add(element: Element): Boolean = elements().add(element)
}

/**
 * The entries of a map that the client sent, each a key then a value, see [Received]. Like a
 * set, any read of a program decodes it.
 */
internal class ReceivedMap(
    private val received: Received,
    private val key: Short,
    private val value: Short
) : AbstractMutableMap<Element, Element>() {

    private var decoded: LinkedHashMap<Element, Element>? = null

    override val entries: MutableSet<MutableMap.MutableEntry<Element, Element>>
        get() = elements().entries

    /**
     * How many entries came, which costs no read.
     */
    val count: Int
        get() = received.count

    /**
     * The entries, once a program read them.
     */
    val read: Map<Element, Element>?
        get() = decoded

    private fun elements(): LinkedHashMap<Element, Element> =
        decoded ?: decode().also { decoded = it }

    private fun decode(): LinkedHashMap<Element, Element> = received.decoded { decoder, reader ->
        val entries = LinkedHashMap<Element, Element>(received.count)

        repeat(received.count) {
            val entryKey = Element(decoder.decodeElement(reader, key))
            entries[entryKey] = Element(decoder.decodeElement(reader, value))
        }

        entries
    }

    /**
     * Reads the entries for a function, each with [key] then [value], or gives null, see
     * [Received.reader].
     */
    fun <K, V> read(
        tables: SessionTables,
        key: (LeafReader) -> K,
        value: (LeafReader) -> V
    ): Map<K, V>? {
        val reader = received.reader(tables) ?: return null
        val entries = LinkedHashMap<K, V>(received.count)

        repeat(received.count) {
            val entryKey = key(reader.begin(this.key))
            entries[entryKey] = value(reader.begin(this.value))
        }

        return entries
    }

    override fun get(key: Element): Element? = elements()[key]

    override fun containsKey(key: Element): Boolean = elements().containsKey(key)

    override fun put(key: Element, value: Element): Element? = elements().put(key, value)
}
