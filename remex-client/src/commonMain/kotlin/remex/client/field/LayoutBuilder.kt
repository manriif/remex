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
package remex.client.field

import remex.adapter.Adapter
import remex.adapter.SealedAdapter
import remex.client.compiler.reference.ReferenceBuilder
import remex.client.stream.Stream
import remex.client.toShortChecking
import remex.internal.session.ElementLayout
import remex.internal.session.Layout
import remex.internal.session.LayoutTable

/**
 * Lays out the elements a program crosses with as its compilation meets them, into one table. An
 * element laid out once is found again by its adapter or its sealed class, so a model holding
 * itself points to its own element. Two adapters of the same type are equal, so the adapter of a
 * generic model holding itself, built anew for each use, finds its element too.
 */
internal class LayoutBuilder {

    private val elements = mutableListOf<ElementLayout?>()

    // Imports and exports apart, since the import and the export of a model may differ.
    private val streams = mutableMapOf<Any, Short>()
    private val imports = mutableMapOf<Any, Short>()
    private val exports = mutableMapOf<Any, Short>()
    private val importedCases = mutableMapOf<Any, List<Short>>()
    private val exportedCases = mutableMapOf<Any, List<Short>>()

    // The adapters being laid out, the outermost first.
    private val path = mutableListOf<Any>()

    fun table(): LayoutTable = LayoutTable(elements.map { checkNotNull(it) })

    /**
     * A new element of the leaves.
     */
    fun element(leaves: List<Layout>): Short = add(ElementLayout(leaves, emptyList()))

    /**
     * A new element of the leaves of the fields.
     */
    fun elementOf(fields: List<FieldLayout>): Short = element(fields.map { it.layout(this) })

    /**
     * The element of a flow of the client, then those of its nested flows.
     */
    fun stream(stream: Stream): Short = laidOut(stream.adapter, streams) {
        ElementLayout(
            leaves = stream.leaves.map { it.layout(this) },
            streams = stream.streams.map { stream(it) }
        )
    }

    /**
     * The element of what the adapter imports, of the leaves of its fields.
     */
    fun imported(adapter: Adapter<*, *>, fields: () -> List<FieldLayout>): Short =
        laidOut(adapter, imports) {
            ElementLayout(fields().map { it.layout(this) }, emptyList())
        }

    /**
     * The element of what the adapter gives as an output.
     */
    fun exported(adapter: Adapter<*, *>): Short = laidOut(adapter, exports) {
        ElementLayout(leaves(adapter), emptyList())
    }

    /**
     * The leaves of what the adapter gives as an output, in its order.
     */
    fun leaves(adapter: Adapter<*, *>): List<Layout> = buildList {
        val source = OutputLayoutSource(this@LayoutBuilder, this)
        val _ = ReferenceBuilder(source).build<Any?>(adapter)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed
    ///////////////////////////////////////////////////////////////////////////

    /**
     * A sealed value sent, each case by the fields of its place among the cases.
     */
    fun imported(
        type: SealedAdapter<*>,
        nullable: Boolean,
        fields: (Int) -> List<FieldLayout>
    ): Layout.Sealed = sealed(type, nullable, importedCases) { index ->
        ElementLayout(fields(index).map { it.layout(this) }, emptyList())
    }

    /**
     * A sealed value received. A case the client never receives has no export, so its leaves
     * carry their types, before the client refuses it.
     */
    fun exported(type: SealedAdapter<*>, nullable: Boolean): Layout.Sealed =
        sealed(type, nullable, exportedCases) { index ->
            ElementLayout(leaves(type.cases[index].adapter), emptyList())
        }

    // The elements of the cases are reserved first, so a case holding the sealed class finds them.
    private fun sealed(
        type: SealedAdapter<*>,
        nullable: Boolean,
        memo: MutableMap<Any, List<Short>>,
        case: (Int) -> ElementLayout
    ): Layout.Sealed {
        val first = type.cases.firstOrNull()?.index ?: 0

        val cases = memo[type] ?: type.cases.map { reserve() }.also { cases ->
            memo[type] = cases

            cases.forEachIndexed { index, element ->
                elements[element.toInt()] = case(index)
            }
        }

        return Layout.Sealed(first, cases, nullable)
    }

    ///////////////////////////////////////////////////////////////////////////
    // Table
    ///////////////////////////////////////////////////////////////////////////

    // The element of the key, found again, or laid out once its place is reserved.
    private fun laidOut(
        key: Any,
        memo: MutableMap<Any, Short>,
        layout: () -> ElementLayout
    ): Short {
        memo[key]?.let { return it }

        // The compiler refuses a model that never ends, so only a forged adapter gets here.
        check(path.size < NESTING_LIMIT) { "${path.first()} holds itself without end" }

        val element = reserve()
        memo[key] = element
        path += key
        elements[element.toInt()] = layout()
        path.removeAt(path.lastIndex)

        return element
    }

    private fun add(layout: ElementLayout): Short = reserve().also { elements[it.toInt()] = layout }

    private fun reserve(): Short {
        val element = elements.size.toShortChecking { "Reached the maximum number of layouts" }
        elements += null
        return element
    }

    private companion object {

        /**
         * How many elements are laid out one inside another, like lists of lists.
         */
        const val NESTING_LIMIT = 256
    }
}
