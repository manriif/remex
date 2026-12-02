package remex.client.adapter

import kotlin.reflect.KProperty1
import remex.adapter.Converter
import remex.adapter.Exporter
import remex.adapter.ImportAdapter
import remex.adapter.SealedType
import remex.adapter.self
import remex.reference.OptionalReference
import remex.reference.PairReference
import remex.reference.SealedReference
import remex.reference.TripleReference

/**
 * The adapter of a `Pair` in a program input, from the adapters of its parts. The generated
 * adapters use it like the companion of a model.
 */
public class ReferencePairAdapter<A, AI, B, BI>(
    private val first: ReferenceImportAdapter<A, AI>,
    private val second: ReferenceImportAdapter<B, BI>
) : ReferenceImportAdapter<Pair<A, B>, PairReference<AI, BI>> {

    override fun ReferenceImporter<Pair<A, B>>.create(): PairReference<AI, BI> =
        importPair(self(), first, second)
}

/**
 * The adapter of a `Triple` in a program input, from the adapters of its parts. The generated
 * adapters use it like the companion of a model.
 */
public class ReferenceTripleAdapter<A, AI, B, BI, C, CI>(
    private val first: ReferenceImportAdapter<A, AI>,
    private val second: ReferenceImportAdapter<B, BI>,
    private val third: ReferenceImportAdapter<C, CI>
) : ReferenceImportAdapter<Triple<A, B, C>, TripleReference<AI, BI, CI>> {

    override fun ReferenceImporter<Triple<A, B, C>>.create(): TripleReference<AI, BI, CI> =
        importTriple(self(), first, second, third)
}

/**
 * The adapter of a nullable element in a program input, like an element of a `List<Note?>`, from
 * the adapter of what it holds. The generated adapters use it.
 */
public class ReferenceOptionalAdapter<T, I>(private val adapter: ReferenceImportAdapter<T, I>) :
    ReferenceImportAdapter<T?, OptionalReference<I>> {

    override fun ReferenceImporter<T?>.create(): OptionalReference<I> =
        importOptionalModel(self(), adapter)
}

/**
 * The adapter of a nullable sealed element of a program value, like an element of a `List<Shape?>`,
 * from its sealed class. It reads inputs and writes outputs. The generated adapters use it.
 */
public class ReferenceNullableSealedAdapter<M : Any>(private val type: SealedType<M>) :
    ReferenceInOutAdapter<M?, SealedReference<M?>> {

    override fun ReferenceImporter<M?>.create(): SealedReference<M?> =
        importOptionalSealed(self(), type)

    override fun Exporter<SealedReference<M?>>.describe(): SealedReference<M?> =
        exportOptionalSealed(self(), type)

    override fun Converter.convert(export: SealedReference<M?>): M? =
        export.optionalSealedValue(type)
}

/**
 * The adapter of a composite or a resource handle held by an element of a program input, from the
 * adapter that service functions use. The generated adapters use it.
 */
public class ReferenceFunctionAdapter<T, I>(private val adapter: ImportAdapter<T, I>) :
    ReferenceImportAdapter<T, I> {

    override fun ReferenceImporter<T>.create(): I {
        val importer = this
        return adapter.run { importer.create() }
    }
}

/**
 * The value itself, for a type parameter that has no property reference of its own.
 */
@Suppress("UNCHECKED_CAST")
internal fun <T> self(): KProperty1<T, T> = Any?::self as KProperty1<T, T>
