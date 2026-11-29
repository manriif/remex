package remex.adapter

import kotlin.reflect.KClass
import remex.annotation.RemexGeneratedApi
import remex.reference.SealedReference

/**
 * A class of a sealed hierarchy, which programs test values against. A sealed class covers the
 * cases below it, and a case covers only itself.
 *
 * Remex implements it on the companion of each class, or on the object of a case.
 *
 * @param M the type of the class
 */
public interface SealedType<out M> {

    /**
     * The cases that this class covers, in the order of their indexes, which follow each other.
     */
    @RemexGeneratedApi
    public val cases: List<SealedCase>
}

/**
 * A case of a sealed hierarchy, a concrete class or an object, which programs narrow a value to
 * and read as its twin.
 *
 * @param M the type of the case
 * @param T the type of its twin
 */
public interface SealedCaseType<out M, out T> : SealedType<M>

/**
 * A case of a sealed hierarchy, as its generated code describes it.
 *
 * @property index the index of the case among the cases of its hierarchy, numbered depth-first
 * with siblings by name
 * @property type the class of the case
 * @property adapter the adapter of the case, the companion of its class or the object itself
 */
@RemexGeneratedApi
public class SealedCase(
    public val index: Short,
    public val type: KClass<*>,
    public val adapter: Any
)

///////////////////////////////////////////////////////////////////////////
// Generated adapters
///////////////////////////////////////////////////////////////////////////

// The adapter functions of a sealed class, which its companion calls with itself as the type.

@RemexGeneratedApi
public fun <M> Exporter<SealedReference<M>>.describeSealed(
    type: SealedType<M>
): SealedReference<M> = exportSealed(self(), type)

@RemexGeneratedApi
public fun <M> Converter.convertSealed(export: SealedReference<M>, type: SealedType<M>): M =
    export.sealedValue(type)

@RemexGeneratedApi
public fun <M : Any> Importer<M>.createSealed(type: SealedType<M>): SealedReference<M> =
    importSealed(self(), type)

@RemexGeneratedApi
public fun <M> DescriptorScope<SealedReference<M>>.describeSealedProperty(): Unit =
    property(self())

/**
 * Adapts a nullable sealed element, like one of a `List<SqlValue?>`.
 *
 * It is one leaf, `null` for an absent value, like a nullable sealed field. Remex uses it like the
 * companion of the class.
 */
@RemexGeneratedApi
public class NullableSealedAdapter<M : Any>(private val type: SealedType<M>) :
    InOutAdapter<M?, SealedReference<M?>> {

    override fun Importer<M?>.create(): SealedReference<M?> = importOptionalSealed(self(), type)

    override fun DescriptorScope<SealedReference<M?>>.describe(): Unit = property(self())

    override fun Exporter<SealedReference<M?>>.describe(): SealedReference<M?> =
        exportOptionalSealed(self(), type)

    override fun Converter.convert(export: SealedReference<M?>): M? =
        export.optionalSealedValue(type)
}
