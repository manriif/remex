package shuttle.compiler.fir.service

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.Variance
import shuttle.compiler.Kotlinx
import shuttle.compiler.Shuttle
import shuttle.compiler.fir.adapter.KotlinPair
import shuttle.compiler.fir.adapter.KotlinTriple

// An inline function of the service body, which the client service writes with the program DSL.
// Its receiver and its parameters are its values, its trailing function-typed parameters its
// lambdas. A part is null when one of its types has no reference in programs. An ignorable one
// returns a value its callers may leave unused, like Kotlin's @IgnorableReturnValue.
internal class ServiceInline(
    val name: Name,
    val typeParameters: List<InlineTypeParameter>?,
    val values: List<InlineValue>?,
    val output: InlineType?,
    val lambdas: List<ServiceLambda>,
    val extension: Boolean,
    val member: Name,
    val ignorable: Boolean,
    val infix: Boolean,
    val key: String,
    val source: KtSourceElement?
) {

    val supported: Boolean
        get() = typeParameters != null && values != null && output != null &&
                lambdas.all { it.values != null && it.output != null }
}

// A value of an inline function. A defaulted one the program leaves out is null, and the client
// service writes its default. A vararg one is an array, which the program gives the elements of,
// of the vararg type.
internal class InlineValue(
    val name: Name,
    val type: InlineType,
    val defaulted: Boolean,
    val vararg: InlineType?
)

// A lambda of an inline function, its values unnamed like in its function type. A crossinline one
// cannot return from the program. A nullable one may be left out. A vararg one is several lambdas,
// passed as their array, each crossinline since the client service keeps them.
internal class ServiceLambda(
    val name: Name,
    val values: List<InlineType>?,
    val output: InlineType?,
    val crossinline: Boolean,
    val nullable: Boolean,
    val vararg: Boolean
)

// A type parameter of an inline function, bounded by references.
internal class InlineTypeParameter(val name: Name, val bounds: List<InlineType>)

// A type of an inline function or of its lambdas: the reference programs hold.
internal sealed interface InlineType {

    val nullable: Boolean

    // A type parameter of the function.
    data class Parameter(val name: Name, override val nullable: Boolean) : InlineType

    // A builtin, a composite, a resource or a handle.
    data class Value(val type: ServiceType, override val nullable: Boolean) : InlineType

    // A comparable value, like a Comparable<R> bound: a TypedReference<Comparable<*>>, which a
    // comparable builtin or a composite of a comparable type is.
    data class Comparable(override val nullable: Boolean) : InlineType

    // A Kotlin collection, map, entry, pair, triple, flow, comparator or string builder, by the
    // reference programs hold for it.
    data class Container(
        val reference: ClassId,
        val arguments: List<InlineArgument>,
        override val nullable: Boolean
    ) : InlineType

    data object Unit : InlineType {

        override val nullable: Boolean
            get() = false
    }
}

// A type argument of a container, with its variance, like the in of MutableCollection<in T>, or a
// star projection, like the one of Comparable<*>.
internal sealed interface InlineArgument {

    class Typed(val type: InlineType, val variance: Variance) : InlineArgument

    data object Star : InlineArgument
}

///////////////////////////////////////////////////////////////////////////
// Containers
///////////////////////////////////////////////////////////////////////////

// The references of the Kotlin types an inline function may take or return as containers.
internal val InlineContainers: Map<ClassId, ClassId> = mapOf(
    StandardClassIds.Iterable to Shuttle.Reference.collection,
    StandardClassIds.Collection to Shuttle.Reference.collection,
    StandardClassIds.MutableIterable to Shuttle.Client.Dsl.Reference.mutableCollection,
    StandardClassIds.MutableCollection to Shuttle.Client.Dsl.Reference.mutableCollection,
    StandardClassIds.List to Shuttle.Reference.list,
    StandardClassIds.MutableList to Shuttle.Client.Dsl.Reference.mutableList,
    StandardClassIds.Set to Shuttle.Reference.set,
    StandardClassIds.MutableSet to Shuttle.Client.Dsl.Reference.mutableSet,
    StandardClassIds.Map to Shuttle.Reference.map,
    StandardClassIds.MutableMap to Shuttle.Client.Dsl.Reference.mutableMap,
    StandardClassIds.MapEntry to StandardClassIds.MapEntry,
    StandardClassIds.MutableMapEntry to Shuttle.Client.Dsl.Reference.mutableEntry,
    StandardClassIds.Array to Shuttle.Reference.array,
    KotlinPair to Shuttle.Reference.pair,
    KotlinTriple to Shuttle.Reference.triple,
    Kotlinx.Coroutines.Flow.flow to Shuttle.Reference.flow,
    Kotlinx.Coroutines.Flow.flowCollector to Shuttle.Reference.flowCollector,
    ClassId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier("Comparator")) to
            Shuttle.Client.Dsl.Reference.comparator,
    ClassId(FqName("java.util"), Name.identifier("Comparator")) to
            Shuttle.Client.Dsl.Reference.comparator,
    ClassId(FqName("kotlin.text"), Name.identifier("StringBuilder")) to
            Shuttle.Client.Dsl.Reference.stringBuilder,
    ClassId(FqName("java.lang"), Name.identifier("StringBuilder")) to
            Shuttle.Client.Dsl.Reference.stringBuilder
)

// Every element transformed, or null as soon as one gives null.
internal inline fun <T, R> List<T>.mapAll(transform: (T) -> R?): List<R>? =
    map { transform(it) ?: return null }
