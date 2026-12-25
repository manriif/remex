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
package remex.compiler.fir.service

import org.jetbrains.kotlin.KtSourceElement
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.name.StandardClassIds
import org.jetbrains.kotlin.types.Variance
import remex.compiler.KotlinPair
import remex.compiler.KotlinTriple
import remex.compiler.Kotlinx
import remex.compiler.Remex
import remex.compiler.fir.adapter.ModelTwin
import remex.compiler.fir.adapter.TwinField

/**
 * An inline function of the service body, which the client service writes with the program DSL.
 * Its receiver and its parameters are its values, its trailing function-typed parameters its
 * lambdas. A part is null when one of its types has no reference in programs. An ignorable one
 * returns a value its callers may leave unused, like Kotlin's @IgnorableReturnValue.
 */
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

/**
 * A value of an inline function. A defaulted one the program leaves out is null, and the client
 * service writes its default. A vararg one is an array, which the program gives the elements of,
 * of the vararg type.
 */
internal class InlineValue(
    val name: Name,
    val type: InlineType,
    val defaulted: Boolean,
    val vararg: InlineType?
)

/**
 * A lambda of an inline function, its values unnamed like in its function type. A crossinline one
 * cannot return from the program. A nullable one may be left out. A vararg one is several lambdas,
 * passed as their array, each crossinline since the client service keeps them.
 */
internal class ServiceLambda(
    val name: Name,
    val values: List<InlineType>?,
    val output: InlineType?,
    val crossinline: Boolean,
    val nullable: Boolean,
    val vararg: Boolean
)

/**
 * A type parameter of an inline function, bounded by references.
 */
internal class InlineTypeParameter(val name: Name, val bounds: List<InlineType>)

/**
 * A type of an inline function or of its lambdas: the reference programs hold.
 */
internal sealed interface InlineType {

    val nullable: Boolean

    /**
     * A type parameter of the function.
     */
    data class Parameter(val name: Name, override val nullable: Boolean) : InlineType

    /**
     * A model, by its Kotlin [type]. Programs hold it like a field of that type.
     */
    data class Model(val type: ConeClassLikeType) : InlineType {

        // The reference of a nullable model already tells so.
        override val nullable: Boolean
            get() = false

        /**
         * The twin of the model, an optional of it for a nullable model, or a sealed reference.
         * It is read where the function is declared or written, not with the description: a
         * twin field reads the composites of every service, which read their descriptions.
         */
        fun reference(session: FirSession): ConeKotlinType =
            (ModelTwin.field(type, session) as? TwinField.Mapped)?.type
                ?: error("$type has no reference")
    }

    /**
     * A builtin, a composite, a resource or a handle.
     */
    data class Value(val type: ServiceType, override val nullable: Boolean) : InlineType

    /**
     * A comparable value, like a Comparable<R> bound: a TypedReference<Comparable<*>>, which a
     * comparable builtin or a composite of a comparable type is.
     */
    data class Comparable(override val nullable: Boolean) : InlineType

    /**
     * A Kotlin collection, map, entry, pair, triple, flow, comparator or string builder, by the
     * reference programs hold for it.
     */
    data class Container(
        val reference: ClassId,
        val arguments: List<InlineArgument>,
        override val nullable: Boolean
    ) : InlineType

    data object Unit : InlineType {

        override val nullable: Boolean
            get() = false
    }

    /**
     * Whether it is a comparator, which a function calls like a lambda.
     */
    val isComparator: Boolean
        get() = this is Container && reference == Remex.Client.Dsl.Reference.comparator
}

/**
 * A type argument of a container, with its variance, like the in of MutableCollection<in T>, or a
 * star projection, like the one of Comparable<*>.
 */
internal sealed interface InlineArgument {

    class Typed(val type: InlineType, val variance: Variance) : InlineArgument

    data object Star : InlineArgument
}

///////////////////////////////////////////////////////////////////////////
// Containers
///////////////////////////////////////////////////////////////////////////

/**
 * The references of the Kotlin types an inline function may take or return as containers.
 */
internal val InlineContainers: Map<ClassId, ClassId> = mapOf(
    StandardClassIds.Iterable to Remex.Reference.collection,
    StandardClassIds.Collection to Remex.Reference.collection,
    StandardClassIds.MutableIterable to Remex.Client.Dsl.Reference.mutableCollection,
    StandardClassIds.MutableCollection to Remex.Client.Dsl.Reference.mutableCollection,
    StandardClassIds.List to Remex.Reference.list,
    StandardClassIds.MutableList to Remex.Client.Dsl.Reference.mutableList,
    StandardClassIds.Set to Remex.Reference.set,
    StandardClassIds.MutableSet to Remex.Client.Dsl.Reference.mutableSet,
    StandardClassIds.Map to Remex.Reference.map,
    StandardClassIds.MutableMap to Remex.Client.Dsl.Reference.mutableMap,
    StandardClassIds.MapEntry to StandardClassIds.MapEntry,
    StandardClassIds.MutableMapEntry to Remex.Client.Dsl.Reference.mutableEntry,
    StandardClassIds.Array to Remex.Reference.array,
    KotlinPair to Remex.Reference.pair,
    KotlinTriple to Remex.Reference.triple,
    Kotlinx.Coroutines.Flow.flow to Remex.Reference.flow,
    Kotlinx.Coroutines.Flow.flowCollector to Remex.Reference.flowCollector,
    ClassId(StandardClassIds.BASE_KOTLIN_PACKAGE, Name.identifier("Comparator")) to
            Remex.Client.Dsl.Reference.comparator,
    ClassId(FqName("java.util"), Name.identifier("Comparator")) to
            Remex.Client.Dsl.Reference.comparator,
    ClassId(FqName("kotlin.text"), Name.identifier("StringBuilder")) to
            Remex.Client.Dsl.Reference.stringBuilder,
    ClassId(FqName("java.lang"), Name.identifier("StringBuilder")) to
            Remex.Client.Dsl.Reference.stringBuilder
)

/**
 * Every element transformed, or null as soon as one gives null.
 */
internal inline fun <T, R> List<T>.mapAll(transform: (T) -> R?): List<R>? =
    map { transform(it) ?: return null }
