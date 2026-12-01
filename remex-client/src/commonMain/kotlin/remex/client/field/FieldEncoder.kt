package remex.client.field

import remex.adapter.ImportAdapter
import remex.client.compiler.reference.operand.caseEncoders
import remex.adapter.SealedType
import remex.client.compiler.reference.GENERIC_CASE
import remex.client.resource.idIn
import remex.client.session.ClientSession
import remex.internal.codec.encode
import remex.internal.codec.encodeCollection
import remex.internal.session.Layout
import remex.internal.session.Leaf
import remex.internal.session.leaf
import remex.internal.value.ResourceId
import remex.internal.value.ValueType
import remex.handle.ResourceHandle
import remex.transport.Writer

/**
 * The leaf of one field of an input, a value, a resource, a collection or a sealed value, for the
 * session that sends it, and its layout, which the program gives the server.
 */
internal sealed interface FieldEncoder<Input> {

    fun leaf(input: Input, session: ClientSession): Leaf?

    /**
     * The leaf as its layout writes it, without building it. The layout comes from this encoder,
     * so it needs no table: its elements are the leaves of their encoders.
     */
    fun write(writer: Writer, input: Input, session: ClientSession)

    fun layout(layouts: LayoutBuilder): Layout
}

internal class ValueEncoder<Input, T>(
    private val getter: FieldGetter<Input, T>,
    private val type: ValueType<T>
) : FieldEncoder<Input> {

    override fun leaf(input: Input, session: ClientSession): Leaf? = type.leaf(getter.get(input))

    // A nullable value type writes its presence first, like a nullable layout.
    override fun write(writer: Writer, input: Input, session: ClientSession) =
        type.encode(writer, getter.get(input))

    override fun layout(layouts: LayoutBuilder): Layout =
        when (val builtin = type.nonNullable) {
            is ValueType.Builtin<*> -> Layout.Value(builtin, type is ValueType.OfNullable<*>)
            else -> error("A $type field is not a value")
        }
}

/**
 * A handle travels as its id, only through the session that received it.
 * A nullable one is null for a nullable handle, or below an absent model.
 */
internal class ResourceEncoder<Input>(
    private val getter: FieldGetter<Input, ResourceHandle<*>?>,
    private val nullable: Boolean
) : FieldEncoder<Input> {

    private val type = resourceType(nullable)

    override fun leaf(input: Input, session: ClientSession): Leaf? = type.leaf(id(input, session))

    override fun write(writer: Writer, input: Input, session: ClientSession) =
        type.encode(writer, id(input, session))

    override fun layout(layouts: LayoutBuilder): Layout = Layout.Resource(nullable)

    private fun id(input: Input, session: ClientSession): ResourceId? =
        getter.get(input)?.idIn(session)
}

/**
 * A list, a set or an array travels whole: the leaves of each element, in the order of its layout.
 * Its kind tells the server which collection to make.
 * A nullable one is null for a nullable collection, or below an absent model.
 */
internal class CollectionEncoder<Input, T>(
    private val getter: FieldGetter<Input, List<T>?>,
    private val kind: ValueType.Elements,
    private val adapter: Any,
    private val nullable: Boolean,
    encoders: () -> List<FieldEncoder<T>>
) : FieldEncoder<Input> {

    private val type = nullableType(kind, nullable)

    // Found once needed, so the elements of a model holding a list of itself end where it does.
    private val encoders by lazy(encoders)

    // A collection held by an element is one of its leaves.
    override fun leaf(input: Input, session: ClientSession): Leaf? =
        type.leaf(elements(input, session))

    override fun write(writer: Writer, input: Input, session: ClientSession) =
        writer.present(getter.get(input), nullable) { elements ->
            encodeCollection(elements) { element -> encoders.write(this, element, session) }
        }

    override fun layout(layouts: LayoutBuilder): Layout =
        Layout.Elements(kind, layouts.imported(adapter) { encoders }, nullable)

    private fun elements(input: Input, session: ClientSession): List<List<Leaf?>>? =
        getter.get(input)?.map { element -> encoders.leaves(element, session) }
}

/**
 * A map travels whole: the leaves of the key, then of the value, of each entry.
 */
internal class MapEncoder<Input, K, V>(
    private val getter: FieldGetter<Input, Map<K, V>?>,
    private val nullable: Boolean,
    private val keyAdapter: Any,
    private val valueAdapter: Any,
    keys: () -> List<FieldEncoder<K>>,
    values: () -> List<FieldEncoder<V>>
) : FieldEncoder<Input> {

    private val type = nullableType(ValueType.OfMap, nullable)

    // Found once needed, like those of a collection.
    private val keys by lazy(keys)
    private val values by lazy(values)

    override fun leaf(input: Input, session: ClientSession): Leaf? =
        type.leaf(entries(input, session))

    override fun write(writer: Writer, input: Input, session: ClientSession) =
        writer.present(getter.get(input), nullable) { map ->
            encodeCollection(map.entries) { (key, value) ->
                keys.write(this, key, session)
                values.write(this, value, session)
            }
        }

    override fun layout(layouts: LayoutBuilder): Layout = Layout.Map(
        key = layouts.imported(keyAdapter) { keys },
        value = layouts.imported(valueAdapter) { values },
        nullable = nullable
    )

    private fun entries(
        input: Input,
        session: ClientSession
    ): List<Pair<List<Leaf?>, List<Leaf?>>>? = getter.get(input)?.map { (key, value) ->
        keys.leaves(key, session) to values.leaves(value, session)
    }
}

/**
 * A sealed value travels as its case, then the leaves of that case only. The encoders of a case
 * are found once, when a value of it is first sent or the program is laid out.
 */
internal class SealedEncoder<Input, T>(
    private val getter: FieldGetter<Input, T?>,
    private val sealedType: SealedType<*>,
    private val nullable: Boolean
) : FieldEncoder<Input> {

    private val type = nullableType(ValueType.OfSealed, nullable)
    private val cases = sealedType.cases.map { case -> case to lazy { caseEncoders(case.adapter) } }

    override fun leaf(input: Input, session: ClientSession): Leaf? =
        type.leaf(sealed(input, session))

    // A single case writes no case.
    override fun write(writer: Writer, input: Input, session: ClientSession) =
        writer.present(getter.get(input), nullable) { value ->
            val (case, encoders) = caseOf(value)

            if (cases.size > 1) {
                writeShort(case.index)
            }

            encoders.value.write(this, value, session)
        }

    override fun layout(layouts: LayoutBuilder): Layout =
        layouts.imported(sealedType, nullable) { index -> cases[index].second.value }

    private fun sealed(input: Input, session: ClientSession): Leaf.OfSealed? {
        val value = getter.get(input) ?: return null
        val (case, encoders) = caseOf(value)

        return Leaf.OfSealed(case.index, encoders.value.leaves(value, session))
    }

    private fun caseOf(value: T & Any) =
        cases.firstOrNull { (case, _) -> case.type.isInstance(value) }
            ?: error("${value::class.simpleName} is not a case of its sealed class")
}

/**
 * A value of a type parameter of a function: one sealed leaf of the generic case holding the
 * leaves of its adapter, even for a null value of a nullable type argument.
 */
internal class GenericEncoder<Input, T>(
    private val getter: FieldGetter<Input, T>,
    adapter: ImportAdapter<*, *>,
    private val nullable: Boolean
) : FieldEncoder<Input> {

    private val type = nullableType(ValueType.OfSealed, nullable)
    private val encoders by lazy { caseEncoders(adapter) }

    override fun leaf(input: Input, session: ClientSession): Leaf? =
        type.leaf(group(input, session))

    // The one group is always present, and its single case writes no case.
    override fun write(writer: Writer, input: Input, session: ClientSession) {
        if (nullable) {
            writer.writeBoolean(true)
        }

        encoders.write(writer, getter.get(input), session)
    }

    override fun layout(layouts: LayoutBuilder): Layout =
        Layout.Sealed(GENERIC_CASE, listOf(layouts.element(encoders)), nullable)

    private fun group(input: Input, session: ClientSession): Leaf.OfSealed =
        Leaf.OfSealed(GENERIC_CASE, encoders.leaves(getter.get(input), session))
}

private fun <T> List<FieldEncoder<T>>.leaves(value: T, session: ClientSession): List<Leaf?> =
    map { it.leaf(value, session) }

/**
 * The leaves of an element, in the order of its encoders.
 */
internal fun <T> List<FieldEncoder<T>>.write(writer: Writer, value: T, session: ClientSession) =
    forEach { it.write(writer, value, session) }

// A value after its presence, when it may be absent.
private inline fun <T : Any> Writer.present(
    value: T?,
    nullable: Boolean,
    write: Writer.(value: T) -> Unit
) {
    if (nullable) {
        writeBoolean(value != null)
    }

    if (value != null) {
        write(value)
    } else {
        check(nullable) { "A leaf that is not nullable is null" }
    }
}

@Suppress("UNCHECKED_CAST")
private fun <T : Any> nullableType(
    type: ValueType.NonNullable<T>,
    nullable: Boolean
): ValueType<T?> = if (nullable) ValueType.nullable(type) else type as ValueType<T?>

/**
 * The type of a resource leaf, which a nullable one widens.
 */
@Suppress("UNCHECKED_CAST")
internal fun resourceType(nullable: Boolean): ValueType<ResourceId?> = if (nullable) {
    ValueType.nullable(ValueType.OfResource)
} else {
    ValueType.OfResource as ValueType<ResourceId?>
}
