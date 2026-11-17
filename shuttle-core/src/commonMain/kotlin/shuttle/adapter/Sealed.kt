package shuttle.adapter

import kotlin.reflect.KClass
import shuttle.annotation.ShuttleGeneratedApi
import shuttle.reference.SealedReference

// A class of a sealed hierarchy, which programs test values against. A sealed class covers the
// cases below it, a case only itself. Shuttle implements it on the companion of each class, or on
// the object of a case.
public interface SealedType<out M> {

    // In the order of their indexes, which follow each other.
    @ShuttleGeneratedApi
    public val cases: List<SealedCase>
}

// A case, a concrete class or an object, which programs narrow a value to and read as its twin.
public interface SealedCaseType<out M, out T> : SealedType<M>

// A case: its index among the cases of its hierarchy, numbered depth-first with siblings by name,
// its class, and its adapter, the companion of the class or the object itself.
@ShuttleGeneratedApi
public class SealedCase(
    public val index: Short,
    public val type: KClass<*>,
    public val adapter: Any
)

///////////////////////////////////////////////////////////////////////////
// Generated adapters
///////////////////////////////////////////////////////////////////////////

// The adapter functions of a sealed class, which its companion calls with itself as the type.

@ShuttleGeneratedApi
public fun <M> Exporter<SealedReference<M>>.describeSealed(
    type: SealedType<M>
): SealedReference<M> = exportSealed(self(), type)

@ShuttleGeneratedApi
public fun <M> Converter.convertSealed(export: SealedReference<M>, type: SealedType<M>): M =
    export.sealedValue(type)

@ShuttleGeneratedApi
public fun <M : Any> Importer<M>.createSealed(type: SealedType<M>): SealedReference<M> =
    importSealed(self(), type)

@ShuttleGeneratedApi
public fun <M> DescriptorScope<SealedReference<M>>.describeSealedProperty(): Unit =
    property(self())

// The adapter of a nullable sealed element, like one of a List<SqlValue?>: one leaf, null for an
// absent value, like a nullable sealed field. Shuttle uses it like the companion of the class.
@ShuttleGeneratedApi
public class NullableSealedAdapter<M : Any>(private val type: SealedType<M>) :
    TransferAdapter<M?, SealedReference<M?>> {

    override fun Importer<M?>.create(): SealedReference<M?> = importOptionalSealed(self(), type)

    override fun DescriptorScope<SealedReference<M?>>.describe(): Unit = property(self())

    override fun Exporter<SealedReference<M?>>.describe(): SealedReference<M?> =
        exportOptionalSealed(self(), type)

    override fun Converter.convert(export: SealedReference<M?>): M? =
        export.optionalSealedValue(type)
}
