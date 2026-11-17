package shuttle.reference

import shuttle.adapter.EnumMapper
import shuttle.adapter.Mapper
import shuttle.adapter.SealedObjectMapper
import shuttle.annotation.ShuttleGeneratedApi

// A value as an invocable holds it. The client gives programs its API.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface Reference

// A value of the Kotlin type T, like an IntReference holds an Int. A key of an order is a
// TypedReference<Comparable<*>>, so a comparable builtin and a composite of a comparable type
// order alike, and a value Kotlin does not order is no key.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface TypedReference<out T> : Reference

// A nullable value of any kind: a builtin, a model, a composite or a resource.
// A non-null value is an optional of itself, so it fills a nullable field as it is.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface OptionalReference<out T> : Reference

///////////////////////////////////////////////////////////////////////////
// Builtin
///////////////////////////////////////////////////////////////////////////

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface BuiltinReference<B : BuiltinReference<B>> : OptionalReference<B>

// A builtin with an order, like Kotlin's Comparable: every one but a ByteArray.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface ComparableReference<C : ComparableReference<C>> : BuiltinReference<C>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface NumberReference<N : NumberReference<N>> : ComparableReference<N>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface BooleanReference : ComparableReference<BooleanReference>, TypedReference<Boolean>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface ByteReference : NumberReference<ByteReference>, TypedReference<Byte>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface ShortReference : NumberReference<ShortReference>, TypedReference<Short>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface IntReference : NumberReference<IntReference>, TypedReference<Int>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface LongReference : NumberReference<LongReference>, TypedReference<Long>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface FloatReference : NumberReference<FloatReference>, TypedReference<Float>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface DoubleReference : NumberReference<DoubleReference>, TypedReference<Double>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface CharReference : ComparableReference<CharReference>, TypedReference<Char>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface StringReference : ComparableReference<StringReference>, TypedReference<String>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface ByteArrayReference : BuiltinReference<ByteArrayReference>

///////////////////////////////////////////////////////////////////////////
// Flow
///////////////////////////////////////////////////////////////////////////

// Each is its own optional, so it fills a nullable field as it is.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface FlowReference<out E> : OptionalReference<FlowReference<E>>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface FlowCollectorReference<in E> : OptionalReference<FlowCollectorReference<E>>

// A callback of the client the input holds, like suspend (String) -> Boolean, which programs pass
// on to the functions taking it.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface ClientCallbackReference<out F> : OptionalReference<ClientCallbackReference<F>>

///////////////////////////////////////////////////////////////////////////
// Collection
///////////////////////////////////////////////////////////////////////////

// A collection travels whole, so programs read any element at any time. Like Kotlin's
// Collection, it is the parent of lists and sets, not of arrays.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface CollectionReference<out E> : Reference

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface ListReference<out E> : CollectionReference<E>, OptionalReference<ListReference<E>>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface SetReference<out E> : CollectionReference<E>, OptionalReference<SetReference<E>>

// A map travels whole, as its entries, each a key then a value. Like Kotlin's Map, it is not
// a collection.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface MapReference<K, out V> : OptionalReference<MapReference<K, V>>

// An array is mutable, like in Kotlin.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface ArrayReference<E> : OptionalReference<ArrayReference<E>>

///////////////////////////////////////////////////////////////////////////
// Pair and Triple
///////////////////////////////////////////////////////////////////////////

// Like Kotlin's Pair and Triple, the leaves of each part in order. Each is its own optional, like
// a twin, so a nullable one travels behind a presence leaf.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface PairReference<out A, out B> : OptionalReference<PairReference<A, B>>

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface TripleReference<out A, out B, out C> :
    OptionalReference<TripleReference<A, B, C>>

///////////////////////////////////////////////////////////////////////////
// Resource
///////////////////////////////////////////////////////////////////////////

@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface ResourceReference<out T> : OptionalReference<ResourceReference<T>>

///////////////////////////////////////////////////////////////////////////
// Handle
///////////////////////////////////////////////////////////////////////////

// An object the server owns, which never leaves it.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface HandleReference<out T> : OptionalReference<HandleReference<T>>

///////////////////////////////////////////////////////////////////////////
// Sealed
///////////////////////////////////////////////////////////////////////////

// A value of a sealed hierarchy, of any of its cases. Covariant like the hierarchy, so a case
// fills a field of any sealed class above it. A nullable one holds null, like SqlValue?, so null
// fills only a nullable one.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface SealedReference<out M> : Reference

///////////////////////////////////////////////////////////////////////////
// Composite
///////////////////////////////////////////////////////////////////////////

// A composite in its transfer form. The mapper of its hierarchy is part of its type, so a
// reference to a subtype is one to its supertype, like a Kotlin value.
@SubclassOptInRequired(ShuttleGeneratedApi::class)
public interface CompositeReference<out T, M : Mapper<*, *>> :
    OptionalReference<CompositeReference<T, M>>,
    TypedReference<T>

// An enum no composite maps, which crosses as the position of its entry.
public typealias EnumReference<E> = CompositeReference<E, EnumMapper<E>>

// An object of a sealed hierarchy whose cases are all objects, held as its position.
public typealias SealedObjectReference<T> = CompositeReference<T, SealedObjectMapper<T & Any>>
