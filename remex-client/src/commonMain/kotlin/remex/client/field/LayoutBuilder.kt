package remex.client.field

import remex.adapter.ExportDescriptor
import remex.adapter.SealedType
import remex.client.stream.Stream
import remex.client.toShortChecking
import remex.internal.session.ElementLayout
import remex.internal.session.Layout
import remex.internal.session.LayoutTable
import kotlin.jvm.JvmName

/**
 * Lays out the elements a program crosses with as its compilation meets them, into one table. An
 * element laid out once is found again by its adapter or its sealed class, so a model holding
 * itself points to its own element. Another adapter of a class being laid out, like the adapter of
 * a generic model holding itself, which is built anew for each use, gives the typed element.
 */
internal class LayoutBuilder {

    private val elements = mutableListOf<ElementLayout?>()
    private var typed: Short? = null

    // Imports and exports apart, since the import and the export of a model may differ.
    private val streams = mutableMapOf<Identity, Short>()
    private val imports = mutableMapOf<Identity, Short>()
    private val exports = mutableMapOf<Identity, Short>()
    private val importedCases = mutableMapOf<Identity, List<Short>>()
    private val exportedCases = mutableMapOf<Identity, List<Short>>()

    // The adapters being laid out, the outermost first.
    private val path = mutableListOf<Any>()

    fun table(): LayoutTable = LayoutTable(elements.map { checkNotNull(it) })

    /**
     * A new element of the leaves.
     */
    fun element(leaves: List<Layout>): Short = add(ElementLayout.Untyped(leaves, emptyList()))

    // Same, of the leaves of the encoders.
    @Suppress("INAPPLICABLE_JVM_NAME")
    @JvmName("encoded")
    fun element(encoders: List<FieldEncoder<*>>): Short = element(encoders.map { it.layout(this) })

    /**
     * The element of a flow of the client, then those of its nested flows.
     */
    fun stream(stream: Stream<*, *>): Short = laidOut(stream.adapter, streams) {
        ElementLayout.Untyped(
            leaves = stream.encoders.map { it.layout(this) },
            streams = stream.streams.map { stream(it) }
        )
    }

    /**
     * The element of what the adapter imports, of the leaves of the encoders.
     */
    fun imported(adapter: Any, encoders: () -> List<FieldEncoder<*>>): Short =
        laidOut(adapter, imports) {
            ElementLayout.Untyped(encoders().map { it.layout(this) }, emptyList())
        }

    /**
     * The element of what the adapter exports.
     */
    fun exported(adapter: ExportDescriptor<*>): Short = laidOut(adapter, exports) {
        ElementLayout.Untyped(leaves(adapter), emptyList())
    }

    /**
     * The leaves of what the adapter exports, in its order.
     */
    fun <T> leaves(adapter: ExportDescriptor<T>): List<Layout> = buildList {
        val _ = adapter.run { LayoutExporter<T>(this@LayoutBuilder, this@buildList).describe() }
    }

    ///////////////////////////////////////////////////////////////////////////
    // Sealed
    ///////////////////////////////////////////////////////////////////////////

    /**
     * A sealed value sent, each case by the encoders of its place among the cases.
     */
    fun imported(
        type: SealedType<*>,
        nullable: Boolean,
        encoders: (Int) -> List<FieldEncoder<*>>
    ): Layout.Sealed = sealed(type, nullable, importedCases) { index ->
        ElementLayout.Untyped(encoders(index).map { it.layout(this) }, emptyList())
    }

    /**
     * A sealed value received. A case the client never receives has no export, so its leaves
     * carry their types, before the client refuses it.
     */
    fun exported(type: SealedType<*>, nullable: Boolean): Layout.Sealed =
        sealed(type, nullable, exportedCases) { index ->
            when (val adapter = type.cases[index].adapter) {
                is ExportDescriptor<*> -> ElementLayout.Untyped(leaves(adapter), emptyList())
                else -> ElementLayout.Typed
            }
        }

    // The elements of the cases are reserved first, so a case holding the sealed class finds them.
    private fun sealed(
        type: SealedType<*>,
        nullable: Boolean,
        memo: MutableMap<Identity, List<Short>>,
        case: (Int) -> ElementLayout
    ): Layout.Sealed {
        val first = type.cases.firstOrNull()?.index ?: 0

        val cases = memo[Identity(type)] ?: type.cases.map { reserve() }.also { cases ->
            memo[Identity(type)] = cases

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
        memo: MutableMap<Identity, Short>,
        layout: () -> ElementLayout
    ): Short {
        memo[Identity(key)]?.let { return it }

        if (path.any { it::class == key::class && it !== key }) {
            return typed()
        }

        val element = reserve()
        memo[Identity(key)] = element
        path += key
        elements[element.toInt()] = layout()
        path.removeAt(path.lastIndex)

        return element
    }

    private fun typed(): Short = typed ?: add(ElementLayout.Typed).also { typed = it }

    private fun add(layout: ElementLayout): Short = reserve().also { elements[it.toInt()] = layout }

    private fun reserve(): Short {
        val element = elements.size.toShortChecking { "Reached the maximum number of layouts" }
        elements += null
        return element
    }

    // A key equal only to itself, whatever its class defines.
    private class Identity(private val key: Any) {

        override fun equals(other: Any?): Boolean = other is Identity && other.key === key

        override fun hashCode(): Int = key.hashCode()
    }
}
