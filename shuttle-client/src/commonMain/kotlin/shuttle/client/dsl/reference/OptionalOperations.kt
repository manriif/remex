@file:Suppress("FunctionName", "DeprecatedCallableAddReplaceWith")

package shuttle.client.dsl.reference

import shuttle.adapter.Mapper
import shuttle.adapter.Twin
import shuttle.client.compiler.reference.optional
import shuttle.client.dsl.BlockDsl
import shuttle.client.dsl.literal.LiteralScope
import shuttle.reference.BooleanReference
import shuttle.reference.BuiltinReference
import shuttle.reference.CompositeReference
import shuttle.reference.FlowCollectorReference
import shuttle.reference.FlowReference
import shuttle.reference.OptionalReference
import shuttle.reference.HandleReference
import shuttle.reference.ResourceReference
import shuttle.reference.StringReference
import shuttle.client.compiler.reference.NON_NULL_MESSAGE

// A nullable value of any kind. A non-null value is an optional of itself.
// What takes another value has an overload per kind, so two kinds never compare or mix.
// The other value may be bare or Null. Bare OrElse gives the value itself, Null never fits it.
// A non-null value has the operations of an optional only where they make sense.
public interface OptionalOperations {

    public fun <T> OptionalReference<T>.IsNull(): BooleanReference = optional.IsNull()

    public fun <T> OptionalReference<T>.IsNotNull(): BooleanReference = optional.IsNotNull()

    // Like Kotlin's toString: the value, a model like a data class, "null" when absent.
    public fun <T> OptionalReference<T>.ToString(): StringReference = optional.ToString()

    // The other value may be bare, an optional or Null, of the same kind.
    public infix fun <T : OptionalReference<T>> OptionalReference<T>.Equals(
        other: OptionalReference<T>
    ): BooleanReference = optional.Equals(other)

    public infix fun <T : OptionalReference<T>> OptionalReference<T>.NotEquals(
        other: OptionalReference<T>
    ): BooleanReference = optional.NotEquals(other)

    // Another optional, or Null, gives an optional.
    public infix fun <T : OptionalReference<T>> OptionalReference<T>.OrElse(
        fallback: OptionalReference<T>
    ): OptionalReference<T> = optional.OrElse(fallback)

    public fun <T> OptionalReference<T>.OrThrow(): T = optional.OrThrow()

    public fun <T, M> OptionalReference<T>.Let(
        transform: @BlockDsl LiteralScope.(T) -> M
    ): OptionalReference<M> = optional.Let(transform)

    ///////////////////////////////////////////////////////////////////////////
    // Builtin
    ///////////////////////////////////////////////////////////////////////////

    public infix fun <B : BuiltinReference<B>> OptionalReference<B>.OrElse(fallback: B): B =
        optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <B : BuiltinReference<B>> B.IsNull(): BooleanReference = optional.IsNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <B : BuiltinReference<B>> B.IsNotNull(): BooleanReference = optional.IsNotNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <B : BuiltinReference<B>> B.OrElse(fallback: B): B = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <B : BuiltinReference<B>> B.OrElse(
        fallback: OptionalReference<B>
    ): OptionalReference<B> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <B : BuiltinReference<B>> B.OrThrow(): B = optional.OrThrow()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <B : BuiltinReference<B>, M> B.Let(
        transform: @BlockDsl LiteralScope.(B) -> M
    ): OptionalReference<M> = optional.Let(transform)

    ///////////////////////////////////////////////////////////////////////////
    // Twin
    ///////////////////////////////////////////////////////////////////////////

    public infix fun <T : Twin<T>> OptionalReference<T>.OrElse(fallback: T): T =
        optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T : Twin<T>> T.IsNull(): BooleanReference = optional.IsNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T : Twin<T>> T.IsNotNull(): BooleanReference = optional.IsNotNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T : Twin<T>> T.OrElse(fallback: T): T = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T : Twin<T>> T.OrElse(
        fallback: OptionalReference<T>
    ): OptionalReference<T> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T : Twin<T>> T.OrThrow(): T = optional.OrThrow()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T : Twin<T>, M> T.Let(
        transform: @BlockDsl LiteralScope.(T) -> M
    ): OptionalReference<M> = optional.Let(transform)

    ///////////////////////////////////////////////////////////////////////////
    // Composite
    ///////////////////////////////////////////////////////////////////////////

    public infix fun <T, M : Mapper<*, *>> OptionalReference<CompositeReference<T, M>>.OrElse(
        fallback: CompositeReference<T, M>
    ): CompositeReference<T, M> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, M : Mapper<*, *>> CompositeReference<T, M>.IsNull(): BooleanReference =
        optional.IsNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, M : Mapper<*, *>> CompositeReference<T, M>.IsNotNull(): BooleanReference =
        optional.IsNotNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T, M : Mapper<*, *>> CompositeReference<T, M>.OrElse(
        fallback: CompositeReference<T, M>
    ): CompositeReference<T, M> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T, M : Mapper<*, *>> CompositeReference<T, M>.OrElse(
        fallback: OptionalReference<CompositeReference<T, M>>
    ): OptionalReference<CompositeReference<T, M>> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, M : Mapper<*, *>> CompositeReference<T, M>.OrThrow(): CompositeReference<T, M> =
        optional.OrThrow()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, M : Mapper<*, *>, R> CompositeReference<T, M>.Let(
        transform: @BlockDsl LiteralScope.(CompositeReference<T, M>) -> R
    ): OptionalReference<R> = optional.Let(transform)

    ///////////////////////////////////////////////////////////////////////////
    // Resource
    ///////////////////////////////////////////////////////////////////////////

    public infix fun <T> OptionalReference<ResourceReference<T>>.OrElse(
        fallback: ResourceReference<T>
    ): ResourceReference<T> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> ResourceReference<T>.IsNull(): BooleanReference = optional.IsNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> ResourceReference<T>.IsNotNull(): BooleanReference = optional.IsNotNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T> ResourceReference<T>.OrElse(
        fallback: ResourceReference<T>
    ): ResourceReference<T> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T> ResourceReference<T>.OrElse(
        fallback: OptionalReference<ResourceReference<T>>
    ): OptionalReference<ResourceReference<T>> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> ResourceReference<T>.OrThrow(): ResourceReference<T> = optional.OrThrow()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, R> ResourceReference<T>.Let(
        transform: @BlockDsl LiteralScope.(ResourceReference<T>) -> R
    ): OptionalReference<R> = optional.Let(transform)

    ///////////////////////////////////////////////////////////////////////////
    // Handle
    ///////////////////////////////////////////////////////////////////////////

    public infix fun <T> OptionalReference<HandleReference<T>>.OrElse(
        fallback: HandleReference<T>
    ): HandleReference<T> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> HandleReference<T>.IsNull(): BooleanReference = optional.IsNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> HandleReference<T>.IsNotNull(): BooleanReference = optional.IsNotNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T> HandleReference<T>.OrElse(
        fallback: HandleReference<T>
    ): HandleReference<T> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <T> HandleReference<T>.OrElse(
        fallback: OptionalReference<HandleReference<T>>
    ): OptionalReference<HandleReference<T>> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T> HandleReference<T>.OrThrow(): HandleReference<T> = optional.OrThrow()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <T, R> HandleReference<T>.Let(
        transform: @BlockDsl LiteralScope.(HandleReference<T>) -> R
    ): OptionalReference<R> = optional.Let(transform)


    ///////////////////////////////////////////////////////////////////////////
    // Flow
    ///////////////////////////////////////////////////////////////////////////

    public infix fun <E> OptionalReference<FlowReference<E>>.OrElse(
        fallback: FlowReference<E>
    ): FlowReference<E> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowReference<E>.IsNull(): BooleanReference = optional.IsNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowReference<E>.IsNotNull(): BooleanReference = optional.IsNotNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <E> FlowReference<E>.OrElse(
        fallback: FlowReference<E>
    ): FlowReference<E> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <E> FlowReference<E>.OrElse(
        fallback: OptionalReference<FlowReference<E>>
    ): OptionalReference<FlowReference<E>> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowReference<E>.OrThrow(): FlowReference<E> = optional.OrThrow()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E, R> FlowReference<E>.Let(
        transform: @BlockDsl LiteralScope.(FlowReference<E>) -> R
    ): OptionalReference<R> = optional.Let(transform)

    ///////////////////////////////////////////////////////////////////////////
    // Flow collector
    ///////////////////////////////////////////////////////////////////////////

    public infix fun <E> OptionalReference<FlowCollectorReference<E>>.OrElse(
        fallback: FlowCollectorReference<E>
    ): FlowCollectorReference<E> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowCollectorReference<E>.IsNull(): BooleanReference = optional.IsNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowCollectorReference<E>.IsNotNull(): BooleanReference = optional.IsNotNull()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <E> FlowCollectorReference<E>.OrElse(
        fallback: FlowCollectorReference<E>
    ): FlowCollectorReference<E> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public infix fun <E> FlowCollectorReference<E>.OrElse(
        fallback: OptionalReference<FlowCollectorReference<E>>
    ): OptionalReference<FlowCollectorReference<E>> = optional.OrElse(fallback)

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E> FlowCollectorReference<E>.OrThrow(): FlowCollectorReference<E> =
        optional.OrThrow()

    @Deprecated(NON_NULL_MESSAGE, level = ERROR)
    public fun <E, R> FlowCollectorReference<E>.Let(
        transform: @BlockDsl LiteralScope.(FlowCollectorReference<E>) -> R
    ): OptionalReference<R> = optional.Let(transform)
}
