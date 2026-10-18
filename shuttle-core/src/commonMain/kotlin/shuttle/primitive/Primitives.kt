package shuttle.primitive

public interface Primitive

///////////////////////////////////////////////////////////////////////////
// Builtin
///////////////////////////////////////////////////////////////////////////

public interface BuiltinPrimitive : Primitive

public interface OptionalPrimitive<out T : BuiltinPrimitive> : Primitive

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