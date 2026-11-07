package shuttle.primitive

import shuttle.adapter.Mapper

public interface Primitive

///////////////////////////////////////////////////////////////////////////
// Builtin
///////////////////////////////////////////////////////////////////////////

public interface BuiltinPrimitive : Primitive

// A nullable value of any kind: a builtin, a model, a composite or a resource.
public interface OptionalPrimitive<out T> : Primitive

public interface BooleanPrimitive : BuiltinPrimitive
public interface BytePrimitive : BuiltinPrimitive
public interface ShortPrimitive : BuiltinPrimitive
public interface IntPrimitive : BuiltinPrimitive
public interface LongPrimitive : BuiltinPrimitive
public interface FloatPrimitive : BuiltinPrimitive
public interface DoublePrimitive : BuiltinPrimitive
public interface CharPrimitive : BuiltinPrimitive
public interface StringPrimitive : BuiltinPrimitive
public interface ByteArrayPrimitive : BuiltinPrimitive

///////////////////////////////////////////////////////////////////////////
// Flow
///////////////////////////////////////////////////////////////////////////

public interface FlowPrimitive<out P> : Primitive
public interface FlowCollectorPrimitive<in P> : Primitive

///////////////////////////////////////////////////////////////////////////
// Resource
///////////////////////////////////////////////////////////////////////////

public interface ResourcePrimitive<T> : Primitive

///////////////////////////////////////////////////////////////////////////
// Composite
///////////////////////////////////////////////////////////////////////////

// A composite in its transfer form. Its mapper is part of its type.
public interface CompositePrimitive<T, M : Mapper<T, *>> : Primitive
