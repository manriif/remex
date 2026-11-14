package shuttle.reference

import shuttle.adapter.EnumMapper
import shuttle.adapter.Mapper
import shuttle.adapter.SealedObjectMapper

// A value as an invocable holds it. The client gives programs its API.
public interface Reference

// A nullable value of any kind: a builtin, a model, a composite or a resource.
// A non-null value is an optional of itself, so it fills a nullable field as it is.
public interface OptionalReference<out T> : Reference

///////////////////////////////////////////////////////////////////////////
// Builtin
///////////////////////////////////////////////////////////////////////////

public interface BuiltinReference<B : BuiltinReference<B>> : OptionalReference<B>

// A builtin with an order, like Kotlin's Comparable: every one but a ByteArray.
public interface ComparableReference<C : ComparableReference<C>> : BuiltinReference<C>

public interface NumberReference<N : NumberReference<N>> : ComparableReference<N>

public interface BooleanReference : ComparableReference<BooleanReference>
public interface ByteReference : NumberReference<ByteReference>
public interface ShortReference : NumberReference<ShortReference>
public interface IntReference : NumberReference<IntReference>
public interface LongReference : NumberReference<LongReference>
public interface FloatReference : NumberReference<FloatReference>
public interface DoubleReference : NumberReference<DoubleReference>
public interface CharReference : ComparableReference<CharReference>
public interface StringReference : ComparableReference<StringReference>
public interface ByteArrayReference : BuiltinReference<ByteArrayReference>

///////////////////////////////////////////////////////////////////////////
// Flow
///////////////////////////////////////////////////////////////////////////

// Each is its own optional, so it fills a nullable field as it is.
public interface FlowReference<out E> : OptionalReference<FlowReference<E>>
public interface FlowCollectorReference<in E> : OptionalReference<FlowCollectorReference<E>>

///////////////////////////////////////////////////////////////////////////
// Collection
///////////////////////////////////////////////////////////////////////////

// A collection travels whole, so programs read any element at any time. Like Kotlin's
// Collection, it is the parent of lists and sets, not of arrays.
public interface CollectionReference<out E> : Reference

public interface ListReference<out E> : CollectionReference<E>, OptionalReference<ListReference<E>>

public interface SetReference<out E> : CollectionReference<E>, OptionalReference<SetReference<E>>

// A map travels whole, as its entries, each a key then a value. Like Kotlin's Map, it is not
// a collection.
public interface MapReference<K, out V> : OptionalReference<MapReference<K, V>>

// An array is mutable, like in Kotlin.
public interface ArrayReference<E> : OptionalReference<ArrayReference<E>>

///////////////////////////////////////////////////////////////////////////
// Pair and Triple
///////////////////////////////////////////////////////////////////////////

// Like Kotlin's Pair and Triple, the leaves of each part in order. Each is its own optional, like
// a twin, so a nullable one travels behind a presence leaf.
public interface PairReference<out A, out B> : OptionalReference<PairReference<A, B>>

public interface TripleReference<out A, out B, out C> :
    OptionalReference<TripleReference<A, B, C>>

///////////////////////////////////////////////////////////////////////////
// Resource
///////////////////////////////////////////////////////////////////////////

public interface ResourceReference<out T> : OptionalReference<ResourceReference<T>>

///////////////////////////////////////////////////////////////////////////
// Handle
///////////////////////////////////////////////////////////////////////////

// An object the server owns, which never leaves it.
public interface HandleReference<out T> : OptionalReference<HandleReference<T>>

///////////////////////////////////////////////////////////////////////////
// Sealed
///////////////////////////////////////////////////////////////////////////

// A value of a sealed hierarchy, of any of its cases. Covariant like the hierarchy, so a case
// fills a field of any sealed class above it. A nullable one holds null, like SqlValue?, so null
// fills only a nullable one.
public interface SealedReference<out M> : Reference

///////////////////////////////////////////////////////////////////////////
// Composite
///////////////////////////////////////////////////////////////////////////

// A composite in its transfer form. The mapper of its hierarchy is part of its type, so a
// reference to a subtype is one to its supertype, like a Kotlin value.
public interface CompositeReference<out T, M : Mapper<*, *>> :
    OptionalReference<CompositeReference<T, M>>

// An enum no composite maps, which crosses as the position of its entry.
public typealias EnumReference<E> = CompositeReference<E, EnumMapper<E>>

// An object of a sealed hierarchy whose cases are all objects, held as its position.
public typealias SealedObjectReference<T> = CompositeReference<T, SealedObjectMapper<T & Any>>
